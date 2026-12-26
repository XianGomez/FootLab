package org.footlabxc.footlab.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.footlabxc.footlab.model.Dificultad;
import org.footlabxc.footlab.model.EstadoImportacion;
import org.footlabxc.footlab.model.TareaPdfDraft;
import org.footlabxc.footlab.model.TareaPdfImportResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TareaPdfImportService {

    private static final Logger log = LoggerFactory.getLogger(TareaPdfImportService.class);

    private static final int PAGINAS_POR_LOTE_TEXTO = 8;
    private static final int PAGINAS_POR_LOTE_VISION = 4;
    private static final int MAX_CONCURRENCIA_IA = 2;
    private static final float RENDER_DPI_IA = 80f;
    private static final float RENDER_DPI_RECORTE = 150f;
    private static final float JPEG_QUALITY_IA = 0.78f;
    private static final int MAX_REINTENTOS_429 = 3;
    private static final long PAUSA_BASE_MS = 4500L;
    private static final long PAUSA_MAX_MS = 135000L;
    private static final long TTL_CHECKPOINT_MS = 30 * 60 * 1000L;
    private static final long TTL_ESTADO_MS = 2 * 60 * 60 * 1000L;
    private static final Pattern RETRY_DELAY_PATTERN =
            Pattern.compile("retryDelay\"?\\s*[:=]\\s*\"?(\\d+(?:\\.\\d+)?)s?");

    private final ChatClient chatClient;
    private final Map<String, Map<String, byte[]>> cacheImagenes = new ConcurrentHashMap<>();
    private final Map<String, CheckpointPdf> cacheCheckpoints = new ConcurrentHashMap<>();
    private final Map<String, EstadoImportacion> estadosImportacion = new ConcurrentHashMap<>();
    private final ExecutorService executorImportaciones = Executors.newCachedThreadPool();
    private final AtomicLong cooldownHastaMs = new AtomicLong(0L);
    private final Semaphore semaforoIa = new Semaphore(MAX_CONCURRENCIA_IA);

    public TareaPdfImportService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    public String iniciarImportacionAsincrona(
            MultipartFile pdf, int desdePagina, int hastaPagina, String propietario) throws IOException {
        limpiarEstadosExpirados();

        byte[] pdfBytes = pdf.getBytes();
        String nombreArchivo = (pdf.getOriginalFilename() != null && !pdf.getOriginalFilename().isBlank())
                ? pdf.getOriginalFilename()
                : "tarea.pdf";

        String importId = UUID.randomUUID().toString();
        EstadoImportacion estado = new EstadoImportacion(importId, propietario);
        estado.setFase(EstadoImportacion.Fase.LEYENDO_PDF);
        estado.setMensaje("Leyendo documento PDF...");
        estadosImportacion.put(importId, estado);

        executorImportaciones.submit(() -> {
            long inicioMs = System.currentTimeMillis();
            log.info("[Import {}] Iniciando análisis asíncrono de '{}' (rango {}-{}, usuario={})",
                    importId, nombreArchivo, desdePagina, hastaPagina, propietario);
            try {
                ResultadoAnalisis resultado = ejecutarAnalisis(
                        importId, pdfBytes, nombreArchivo, desdePagina, hastaPagina, estado);
                estado.setBorradores(resultado.borradores());
                estado.setAviso(resultado.aviso());
                estado.setTareasDetectadas(resultado.borradores().size());
                estado.setFase(EstadoImportacion.Fase.COMPLETADO);
                estado.setMensaje("Análisis completado: " + resultado.borradores().size() + " tareas detectadas.");
                estado.setTerminado(true);
                log.info("[Import {}] Finalizado en {} ms ({} tareas, aviso={})",
                        importId, System.currentTimeMillis() - inicioMs, resultado.borradores().size(), resultado.aviso());
            } catch (Exception ex) {
                estado.setFase(EstadoImportacion.Fase.ERROR);
                estado.setError(ex.getMessage() != null ? ex.getMessage() : "Error analizando el PDF.");
                estado.setMensaje("Error durante el análisis.");
                estado.setTerminado(true);
                log.error("[Import {}] Error tras {} ms: {}", importId, System.currentTimeMillis() - inicioMs, ex.getMessage(), ex);
            }
        });

        return importId;
    }

    public EstadoImportacion obtenerEstado(String importId, String propietario) {
        if (importId == null) {
            return null;
        }
        limpiarEstadosExpirados();
        EstadoImportacion estado = estadosImportacion.get(importId);
        if (estado == null) {
            return null;
        }
        if (propietario != null && estado.getPropietario() != null
                && !estado.getPropietario().equals(propietario)) {
            return null;
        }
        return estado;
    }

    public ResultadoAnalisis obtenerResultado(String importId, String propietario) {
        EstadoImportacion estado = obtenerEstado(importId, propietario);
        if (estado == null || !estado.isTerminado() || estado.getError() != null) {
            return null;
        }
        List<TareaPdfDraft> borradores = estado.getBorradores() != null ? estado.getBorradores() : List.of();
        return new ResultadoAnalisis(importId, borradores, estado.getAviso());
    }

    public ResultadoAnalisis extraerBorradoresConImagenes(MultipartFile pdf) throws IOException {
        return extraerBorradoresConImagenes(pdf, 1, Integer.MAX_VALUE);
    }

    public ResultadoAnalisis extraerBorradoresConImagenes(MultipartFile pdf, int desdePagina, int hastaPagina)
            throws IOException {
        byte[] pdfBytes = pdf.getBytes();
        String nombreArchivo = (pdf.getOriginalFilename() != null && !pdf.getOriginalFilename().isBlank())
                ? pdf.getOriginalFilename()
                : "tarea.pdf";
        String importId = UUID.randomUUID().toString();
        EstadoImportacion estado = new EstadoImportacion(importId, "sync");
        return ejecutarAnalisis(importId, pdfBytes, nombreArchivo, desdePagina, hastaPagina, estado);
    }

    private ResultadoAnalisis ejecutarAnalisis(
            String importId,
            byte[] pdfBytes,
            String nombreArchivo,
            int desdePagina,
            int hastaPagina,
            EstadoImportacion estado) throws IOException {
        limpiarCheckpointsExpirados();

        String hashPdf = calcularSha256(pdfBytes);
        ByteArrayResource resource = new ByteArrayResource(pdfBytes) {
            @Override
            public String getFilename() {
                return nombreArchivo;
            }
        };

        PagePdfDocumentReader reader = new PagePdfDocumentReader(resource);
        List<Document> paginasTexto = reader.get();

        CheckpointPdf checkpoint = cacheCheckpoints.computeIfAbsent(hashPdf, k -> new CheckpointPdf());
        Map<String, byte[]> imagenesGuardadas = new HashMap<>();
        List<String> lotesPendientes = new ArrayList<>();
        List<LoteVisionResultado> resultadosVision = new ArrayList<>();

        try (PDDocument documento = Loader.loadPDF(pdfBytes)) {
            int totalPaginas = documento.getNumberOfPages();
            int inicioGlobal = Math.max(1, desdePagina);
            int finGlobal = Math.min(totalPaginas, hastaPagina);
            if (inicioGlobal > finGlobal) {
                throw new IllegalArgumentException("Rango de páginas no válido: " + desdePagina + "-" + hastaPagina);
            }

            estado.setTotalPaginas(finGlobal - inicioGlobal + 1);
            estado.setFase(EstadoImportacion.Fase.FILTRANDO_PAGINAS);
            estado.setMensaje("Filtrando páginas con tareas (texto)...");

            long tFiltro = System.currentTimeMillis();
            List<Integer> paginasCandidatas = detectarPaginasCandidatas(
                    importId, paginasTexto, inicioGlobal, finGlobal, totalPaginas, estado);

            // PDF escaneado o sin texto útil: se analizan todas las páginas del rango con visión
            if (paginasCandidatas.isEmpty()) {
                for (int p = inicioGlobal; p <= finGlobal; p++) {
                    paginasCandidatas.add(p);
                }
            }
            log.info("[Import {}] Pre-selección completada en {} ms: {} páginas candidatas",
                    importId, System.currentTimeMillis() - tFiltro, paginasCandidatas.size());

            List<List<Integer>> lotesVision = new ArrayList<>();
            for (int i = 0; i < paginasCandidatas.size(); i += PAGINAS_POR_LOTE_VISION) {
                lotesVision.add(new ArrayList<>(paginasCandidatas.subList(
                        i, Math.min(i + PAGINAS_POR_LOTE_VISION, paginasCandidatas.size()))));
            }

            estado.setFase(EstadoImportacion.Fase.ANALIZANDO_VISION);
            estado.setTotalLotes(lotesVision.size());
            AtomicInteger lotesHechos = new AtomicInteger(0);
            AtomicInteger tareasAcumuladas = new AtomicInteger(0);

            List<List<Integer>> lotesPorEjecutar = new ArrayList<>();
            for (List<Integer> lote : lotesVision) {
                String claveLote = lote.get(0) + "-" + lote.get(lote.size() - 1);
                if (checkpoint.lotesCompletados.containsKey(claveLote)) {
                    List<TareaPdfDraft> prev = checkpoint.lotesCompletados.get(claveLote);
                    resultadosVision.add(new LoteVisionResultado(
                            lote.get(0), lote.get(lote.size() - 1), prev, false));
                    int hechos = lotesHechos.incrementAndGet();
                    int totalTareas = tareasAcumuladas.addAndGet(prev != null ? prev.size() : 0);
                    estado.setLotesCompletados(hechos);
                    estado.setTareasDetectadas(totalTareas);
                    estado.setMensaje("Reutilizando caché para páginas " + claveLote + " (" + hechos + "/" + lotesVision.size() + ")...");
                } else {
                    lotesPorEjecutar.add(lote);
                }
            }

            if (!lotesPorEjecutar.isEmpty()) {
                ExecutorService pool = Executors.newFixedThreadPool(
                        Math.min(MAX_CONCURRENCIA_IA, lotesPorEjecutar.size()));
                try {
                    List<Future<LoteVisionResultado>> futuros = new ArrayList<>();
                    for (List<Integer> lote : lotesPorEjecutar) {
                        Callable<LoteVisionResultado> tarea = () -> procesarLoteVision(
                                importId, pdfBytes, paginasTexto, lote, totalPaginas, semaforoIa, estado, lotesVision.size());
                        futuros.add(pool.submit(tarea));
                    }

                    for (Future<LoteVisionResultado> futuro : futuros) {
                        LoteVisionResultado res = futuro.get();
                        int hechos = lotesHechos.incrementAndGet();
                        estado.setLotesCompletados(hechos);

                        if (res.cuotaAgotada()) {
                            lotesPendientes.add(res.inicio() + "-" + res.fin());
                            estado.setMensaje("Cuota agotada en páginas " + res.inicio() + "-" + res.fin()
                                    + " (" + hechos + "/" + lotesVision.size() + ")");
                        } else {
                            String claveLote = res.inicio() + "-" + res.fin();
                            checkpoint.lotesCompletados.put(claveLote, res.borradores());
                            checkpoint.timestampMs = System.currentTimeMillis();
                            resultadosVision.add(res);
                            int totalTareas = tareasAcumuladas.addAndGet(res.borradores().size());
                            estado.setTareasDetectadas(totalTareas);
                            estado.setMensaje("Analizadas páginas " + claveLote + " (" + hechos + "/" + lotesVision.size() + ")");
                        }
                    }
                } catch (Exception ex) {
                    if (ex.getCause() instanceof RuntimeException re) {
                        throw re;
                    }
                    throw new IllegalStateException("Error analizando lotes del PDF: " + ex.getMessage(), ex);
                } finally {
                    pool.shutdownNow();
                }
            }

            estado.setFase(EstadoImportacion.Fase.RECORTANDO_DIAGRAMAS);
            estado.setMensaje("Recortando diagramas de las tareas detectadas...");

            resultadosVision.sort(Comparator.comparingInt(LoteVisionResultado::inicio));
            List<TareaPdfDraft> resultadoFinal = new ArrayList<>();
            Set<String> clavesVistas = new HashSet<>();
            PDFRenderer renderer = new PDFRenderer(documento);
            Map<Integer, BufferedImage> cacheRecorte = new HashMap<>();

            for (LoteVisionResultado loteRes : resultadosVision) {
                if (loteRes.borradores() == null) {
                    continue;
                }
                for (TareaPdfDraft raw : loteRes.borradores()) {
                    TareaPdfDraft normalizada = normalizar(raw, loteRes.inicio(), loteRes.fin());
                    if (normalizada.titulo().isBlank() && normalizada.descripcion().isBlank()) {
                        continue;
                    }

                    String clave = (normalizada.titulo() + "|" + normalizada.jugadores() + "|" + normalizada.dificultad())
                            .toLowerCase(Locale.ROOT);
                    if (!clavesVistas.contains(clave)) {
                        clavesVistas.add(clave);
                        int indice = resultadoFinal.size();
                        resultadoFinal.add(normalizada);

                        int numPag = normalizada.paginaOrigen();
                        String claveRecorte = numPag + "-" + indice;
                        BufferedImage paginaRef = cacheRecorte.get(numPag);
                        if (paginaRef == null) {
                            paginaRef = renderer.renderImageWithDPI(numPag - 1, RENDER_DPI_RECORTE, ImageType.RGB);
                            cacheRecorte.put(numPag, paginaRef);
                            imagenesGuardadas.put(String.valueOf(numPag), convertirAPng(paginaRef));
                        }
                        imagenesGuardadas.put(claveRecorte, recortarCaja(paginaRef, normalizada));
                    }
                }
            }

            if (resultadoFinal.isEmpty() && !lotesPendientes.isEmpty()) {
                throw new IllegalStateException(
                        "Se superó la cuota de Gemini (429) antes de extraer tareas. Pendientes: "
                                + String.join(", ", lotesPendientes));
            }
            if (resultadoFinal.isEmpty()) {
                throw new IllegalStateException("La IA no pudo identificar tareas en el PDF.");
            }

            cacheImagenes.put(importId, imagenesGuardadas);
            String aviso = lotesPendientes.isEmpty()
                    ? null
                    : "Importación parcial por cuota (429). Páginas sin analizar: " + String.join(", ", lotesPendientes);

            return new ResultadoAnalisis(importId, resultadoFinal, aviso);
        }
    }

    private List<Integer> detectarPaginasCandidatas(
            String importId,
            List<Document> paginasTexto,
            int inicioGlobal,
            int finGlobal,
            int totalPaginas,
            EstadoImportacion estado) {
        List<Integer> candidatas = new ArrayList<>();
        List<Integer> conTexto = new ArrayList<>();

        for (int p = inicioGlobal; p <= finGlobal; p++) {
            if (!obtenerTextoPagina(paginasTexto, p - 1).isBlank()) {
                conTexto.add(p);
            }
        }
        if (conTexto.isEmpty()) {
            return candidatas;
        }

        Set<Integer> marcadas = new HashSet<>();
        int procesadas = 0;
        for (int i = 0; i < conTexto.size(); i += PAGINAS_POR_LOTE_TEXTO) {
            int finIdx = Math.min(i + PAGINAS_POR_LOTE_TEXTO, conTexto.size());
            List<Integer> bloque = conTexto.subList(i, finIdx);

            StringBuilder sb = new StringBuilder();
            for (int p : bloque) {
                String txt = obtenerTextoPagina(paginasTexto, p - 1);
                String recorte = txt.length() > 700 ? txt.substring(0, 700) : txt;
                sb.append("[P").append(p).append("] ").append(recorte).append("\n\n");
            }

            try {
                esperarCooldownGlobal(estado);
                PaginasCandidatasRespuesta resp = chatClient.prompt()
                        .system("""
                                Identifica qué números de página contienen tareas, ejercicios o drills de fútbol.
                                Ignora portadas, índices, créditos o páginas en blanco.
                                Devuelve solo el JSON con paginas (lista de enteros).
                                """)
                        .user("PDF de " + totalPaginas + " páginas:\n" + sb)
                        .call()
                        .entity(PaginasCandidatasRespuesta.class);

                if (resp != null && resp.paginas() != null && !resp.paginas().isEmpty()) {
                    for (Integer p : resp.paginas()) {
                        if (p != null && p >= inicioGlobal && p <= finGlobal) {
                            marcadas.add(p);
                        }
                    }
                } else {
                    marcadas.addAll(bloque);
                }
            } catch (Exception ex) {
                if (esErrorCuota429(ex)) {
                    actualizarCooldownGlobal(importId, ex, 0, estado);
                }
                marcadas.addAll(bloque);
            }

            procesadas += bloque.size();
            estado.setPaginasProcesadas(procesadas);
        }

        candidatas.addAll(marcadas);
        candidatas.sort(Integer::compareTo);
        return candidatas;
    }

    private LoteVisionResultado procesarLoteVision(
            String importId,
            byte[] pdfBytes,
            List<Document> paginasTexto,
            List<Integer> lotePaginas,
            int totalPaginas,
            Semaphore semaforo,
            EstadoImportacion estado,
            int totalLotes) throws Exception {
        int inicio = lotePaginas.get(0);
        int fin = lotePaginas.get(lotePaginas.size() - 1);
        long tLote = System.currentTimeMillis();

        StringBuilder textoLote = new StringBuilder();
        List<ByteArrayResource> imagenesLote = new ArrayList<>();

        try (PDDocument docLote = Loader.loadPDF(pdfBytes)) {
            PDFRenderer renderer = new PDFRenderer(docLote);
            for (int numPagina : lotePaginas) {
                String textoPagina = obtenerTextoPagina(paginasTexto, numPagina - 1);
                textoLote.append("--- Página ").append(numPagina).append(" ---\n")
                        .append(textoPagina)
                        .append("\n\n");

                BufferedImage paginaIa = renderer.renderImageWithDPI(numPagina - 1, RENDER_DPI_IA, ImageType.RGB);
                byte[] jpegIa = convertirAJpeg(paginaIa, JPEG_QUALITY_IA);
                imagenesLote.add(new ByteArrayResource(jpegIa) {
                    @Override
                    public String getFilename() {
                        return "pagina-" + numPagina + ".jpg";
                    }
                });
            }
        }

        String promptUsuario = "Páginas " + inicio + " a " + fin + " (de " + totalPaginas + ").\nTexto extraído:\n" + textoLote;

        semaforo.acquire();
        try {
            estado.setMensaje("Analizando páginas " + inicio + "-" + fin + " (" + estado.getLotesCompletados() + "/" + totalLotes + ")...");
            TareaPdfImportResult respuesta = null;
            for (int intento = 0; intento <= MAX_REINTENTOS_429; intento++) {
                try {
                    esperarCooldownGlobal(estado);
                    respuesta = chatClient.prompt()
                            .system("""
                                    Eres un asistente para entrenadores de fútbol en FootLab.
                                    Analiza texto e imágenes de cada página y extrae TODAS las tareas diferenciadas.
                                    No fusiones tareas distintas. Si no hay tareas, devuelve lista vacía.
                                    Indica paginaOrigen (número exacto de página).
                                    Para el diagrama/esquema del campo de cada tarea, devuelve xMin, yMin, xMax, yMax
                                    en escala normalizada 0 a 1000 (0 = arriba/izquierda, 1000 = abajo/derecha).
                                    NO incluyas logos de redes sociales, cabeceras ni texto de párrafos en esa caja.
                                    Si no hay diagrama claro, pon esos 4 campos en null.
                                    Dificultad: SOLO LUDICO, FACIL, MEDIO, AVANZADO, DIFICIL, MUY_DIFICIL.
                                    Jugadores: entero entre 1 y 40.
                                    Responde en español.
                                    """)
                            .user(userSpec -> {
                                userSpec.text(promptUsuario);
                                for (ByteArrayResource img : imagenesLote) {
                                    userSpec.media(MimeTypeUtils.IMAGE_JPEG, img);
                                }
                            })
                            .call()
                            .entity(TareaPdfImportResult.class);
                    break;
                } catch (Exception ex) {
                    if (!esErrorCuota429(ex)) {
                        throw ex;
                    }
                    actualizarCooldownGlobal(importId, ex, intento, estado);
                    if (intento == MAX_REINTENTOS_429) {
                        log.warn("[Import {}] Cuota 429 agotada en lote {}-{}", importId, inicio, fin);
                        return new LoteVisionResultado(inicio, fin, List.of(), true);
                    }
                }
            }

            List<TareaPdfDraft> borradores = (respuesta != null && respuesta.tareas() != null)
                    ? respuesta.tareas()
                    : List.of();
            log.info("[Import {}] Lote {}-{} completado en {} ms ({} tareas)",
                    importId, inicio, fin, System.currentTimeMillis() - tLote, borradores.size());
            return new LoteVisionResultado(inicio, fin, borradores, false);
        } finally {
            semaforo.release();
        }
    }

    public byte[] obtenerImagenPagina(String importId, int numeroPagina) {
        if (importId == null) return null;
        Map<String, byte[]> mapa = cacheImagenes.get(importId);
        return mapa != null ? mapa.get(String.valueOf(numeroPagina)) : null;
    }

    public byte[] obtenerImagenTarea(String importId, int numeroPagina, int indiceTarea) {
        if (importId == null) return null;
        Map<String, byte[]> mapa = cacheImagenes.get(importId);
        if (mapa == null) return null;
        byte[] recorte = mapa.get(numeroPagina + "-" + indiceTarea);
        return recorte != null ? recorte : mapa.get(String.valueOf(numeroPagina));
    }

    public void limpiarImportacion(String importId) {
        if (importId != null) {
            cacheImagenes.remove(importId);
            estadosImportacion.remove(importId);
        }
    }

    private String obtenerTextoPagina(List<Document> paginasTexto, int idx) {
        if (idx >= 0 && idx < paginasTexto.size() && paginasTexto.get(idx).getText() != null) {
            return paginasTexto.get(idx).getText().trim();
        }
        return "";
    }

    private void esperarCooldownGlobal(EstadoImportacion estado) throws InterruptedException {
        long objetivo = cooldownHastaMs.get();
        long ahora = System.currentTimeMillis();
        if (objetivo > ahora) {
            long espera = objetivo - ahora;
            if (estado != null) {
                estado.setMensaje("Cuota 429: pausando " + ((espera + 999L) / 1000L) + " s antes de reintentar...");
            }
            Thread.sleep(espera);
        }
    }

    private void actualizarCooldownGlobal(String importId, Throwable ex, int intento, EstadoImportacion estado) {
        long esperaMs = calcularEsperaMs(ex, intento);
        long nuevoObjetivo = System.currentTimeMillis() + esperaMs;
        cooldownHastaMs.accumulateAndGet(nuevoObjetivo, Math::max);
        long seg = (esperaMs + 999L) / 1000L;
        log.warn("[Import {}] Error 429 (intento {}). Cooldown global de {} s", importId, intento + 1, seg);
        if (estado != null) {
            estado.setMensaje("Cuota 429: pausando " + seg + " s antes de reintentar...");
        }
    }

    private void limpiarCheckpointsExpirados() {
        long limite = System.currentTimeMillis() - TTL_CHECKPOINT_MS;
        cacheCheckpoints.entrySet().removeIf(entry -> entry.getValue().timestampMs < limite);
    }

    private void limpiarEstadosExpirados() {
        long limite = System.currentTimeMillis() - TTL_ESTADO_MS;
        estadosImportacion.entrySet().removeIf(entry -> {
            boolean caducado = entry.getValue().isTerminado() && entry.getValue().getCreadoEnMs() < limite;
            if (caducado) {
                cacheImagenes.remove(entry.getKey());
            }
            return caducado;
        });
    }

    private String calcularSha256(byte[] datos) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(md.digest(datos));
        } catch (Exception ex) {
            return String.valueOf(datos.length);
        }
    }

    private byte[] recortarCaja(BufferedImage img, TareaPdfDraft d) throws IOException {
        if (d.xMin() == null || d.yMin() == null || d.xMax() == null || d.yMax() == null) {
            return convertirAPng(img);
        }
        int w = img.getWidth();
        int h = img.getHeight();
        int x0 = clamp((int) ((d.xMin() / 1000.0) * w), 0, w - 1);
        int y0 = clamp((int) ((d.yMin() / 1000.0) * h), 0, h - 1);
        int x1 = clamp((int) ((d.xMax() / 1000.0) * w), x0 + 1, w);
        int y1 = clamp((int) ((d.yMax() / 1000.0) * h), y0 + 1, h);

        int cw = x1 - x0;
        int ch = y1 - y0;
        if (cw < w * 0.12 || ch < h * 0.08) {
            return convertirAPng(img);
        }
        return convertirAPng(img.getSubimage(x0, y0, cw, ch));
    }

    private int clamp(int val, int min, int max) {
        return Math.max(min, Math.min(max, val));
    }

    private boolean esErrorCuota429(Throwable ex) {
        Throwable actual = ex;
        while (actual != null) {
            String msg = actual.getMessage();
            if (msg != null && (msg.contains("429") || msg.contains("RESOURCE_EXHAUSTED"))) {
                return true;
            }
            actual = actual.getCause();
        }
        return false;
    }

    private long calcularEsperaMs(Throwable ex, int intento) {
        Throwable actual = ex;
        while (actual != null) {
            String msg = actual.getMessage();
            if (msg != null) {
                Matcher matcher = RETRY_DELAY_PATTERN.matcher(msg);
                if (matcher.find()) {
                    double segundos = Double.parseDouble(matcher.group(1));
                    long ms = (long) Math.ceil(segundos * 1000.0) + 1500L;
                    return Math.min(PAUSA_MAX_MS, Math.max(PAUSA_BASE_MS, ms));
                }
            }
            actual = actual.getCause();
        }
        return Math.min(PAUSA_MAX_MS, PAUSA_BASE_MS * 10L * (intento + 1L));
    }

    private byte[] convertirAJpeg(BufferedImage imagen, float calidad) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpeg");
        if (!writers.hasNext()) {
            ImageIO.write(imagen, "jpg", baos);
            return baos.toByteArray();
        }
        ImageWriter writer = writers.next();
        try (ImageOutputStream ios = ImageIO.createImageOutputStream(baos)) {
            writer.setOutput(ios);
            ImageWriteParam param = writer.getDefaultWriteParam();
            if (param.canWriteCompressed()) {
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(calidad);
            }
            writer.write(null, new IIOImage(imagen, null, null), param);
        } finally {
            writer.dispose();
        }
        return baos.toByteArray();
    }

    private byte[] convertirAPng(BufferedImage imagen) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(imagen, "png", baos);
        return baos.toByteArray();
    }

    private TareaPdfDraft normalizar(TareaPdfDraft raw, int paginaMin, int paginaMax) {
        if (raw == null) {
            return new TareaPdfDraft("", 10, Dificultad.MEDIO, "", "", paginaMin, null, null, null, null);
        }
        int jugadores = Math.max(1, Math.min(40, raw.jugadores()));
        int pagina = (raw.paginaOrigen() < paginaMin || raw.paginaOrigen() > paginaMax) ? paginaMin : raw.paginaOrigen();
        Dificultad dificultad = raw.dificultad() != null ? raw.dificultad() : Dificultad.MEDIO;
        String titulo = raw.titulo() != null ? raw.titulo().trim() : "";
        String objectivos = raw.objectivos() != null ? raw.objectivos().trim() : "";
        String descripcion = raw.descripcion() != null ? raw.descripcion().trim() : "";

        return new TareaPdfDraft(
                titulo, jugadores, dificultad, objectivos, descripcion, pagina,
                raw.xMin(), raw.yMin(), raw.xMax(), raw.yMax()
        );
    }

    private record PaginasCandidatasRespuesta(List<Integer> paginas) {
    }

    private record LoteVisionResultado(int inicio, int fin, List<TareaPdfDraft> borradores, boolean cuotaAgotada) {
    }

    private static final class CheckpointPdf {
        volatile long timestampMs = System.currentTimeMillis();
        final ConcurrentHashMap<String, List<TareaPdfDraft>> lotesCompletados = new ConcurrentHashMap<>();
    }

    public record ResultadoAnalisis(String importId, List<TareaPdfDraft> borradores, String aviso) {
    }
}