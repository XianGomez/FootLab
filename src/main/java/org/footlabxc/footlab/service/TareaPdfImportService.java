package org.footlabxc.footlab.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.ImageType;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.footlabxc.footlab.model.Dificultad;
import org.footlabxc.footlab.model.TareaPdfDraft;
import org.footlabxc.footlab.model.TareaPdfImportResult;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class TareaPdfImportService {

    private static final int PAGINAS_POR_LOTE = 12;
    private static final float RENDER_DPI = 120f;
    private static final int MAX_REINTENTOS_429 = 3;
    private static final long PAUSA_BASE_MS = 4500L;
    private static final long PAUSA_MAX_MS = 135000L;
    private static final Pattern RETRY_DELAY_PATTERN =
            Pattern.compile("retryDelay\"?\\s*[:=]\\s*\"?(\\d+(?:\\.\\d+)?)s?");

    private final ChatClient chatClient;
    private final Map<String, Map<String, byte[]>> cacheImagenes = new ConcurrentHashMap<>();

    public TareaPdfImportService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    public ResultadoAnalisis extraerBorradoresConImagenes(MultipartFile pdf) throws IOException {
        byte[] pdfBytes = pdf.getBytes();
        String nombreArchivo = (pdf.getOriginalFilename() != null && !pdf.getOriginalFilename().isBlank())
                ? pdf.getOriginalFilename()
                : "tarea.pdf";

        ByteArrayResource resource = new ByteArrayResource(pdfBytes) {
            @Override
            public String getFilename() {
                return nombreArchivo;
            }
        };

        PagePdfDocumentReader reader = new PagePdfDocumentReader(resource);
        List<Document> paginasTexto = reader.get();

        String importId = UUID.randomUUID().toString();
        Map<String, byte[]> imagenesGuardadas = new HashMap<>();
        List<TareaPdfDraft> resultadoFinal = new ArrayList<>();
        Set<String> clavesVistas = new HashSet<>();
        List<String> lotesPendientes = new ArrayList<>();

        try (PDDocument documento = Loader.loadPDF(pdfBytes)) {
            PDFRenderer renderer = new PDFRenderer(documento);
            int totalPaginas = documento.getNumberOfPages();

            for (int inicio = 0; inicio < totalPaginas; inicio += PAGINAS_POR_LOTE) {
                int fin = Math.min(inicio + PAGINAS_POR_LOTE, totalPaginas);
                StringBuilder textoLote = new StringBuilder();
                Map<Integer, BufferedImage> paginasLote = new HashMap<>();
                List<ByteArrayResource> imagenesLote = new ArrayList<>();

                for (int idx = inicio; idx < fin; idx++) {
                    int numPagina = idx + 1;

                    String textoPagina = "";
                    if (idx < paginasTexto.size() && paginasTexto.get(idx).getText() != null) {
                        textoPagina = paginasTexto.get(idx).getText().trim();
                    }
                    textoLote.append("--- Página ").append(numPagina).append(" ---\n")
                            .append(textoPagina)
                            .append("\n\n");

                    BufferedImage paginaCompleta = renderer.renderImageWithDPI(idx, RENDER_DPI, ImageType.RGB);
                    paginasLote.put(numPagina, paginaCompleta);
                    imagenesGuardadas.put(String.valueOf(numPagina), convertirAPng(paginaCompleta));

                    imagenesLote.add(new ByteArrayResource(imagenesGuardadas.get(String.valueOf(numPagina))) {
                        @Override
                        public String getFilename() {
                            return "pagina-" + numPagina + ".png";
                        }
                    });
                }

                String promptUsuario = "Fragmento páginas " + (inicio + 1) + " a " + fin + " de " + totalPaginas
                        + ".\nTexto extraído:\n" + textoLote;

                TareaPdfImportResult respuesta = null;
                boolean cuotaAgotadaEnLote = false;

                for (int intento = 0; intento <= MAX_REINTENTOS_429; intento++) {
                    try {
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
                                    for (int i = 0; i < imagenesLote.size(); i++) {
                                        userSpec.media(MimeTypeUtils.IMAGE_PNG, imagenesLote.get(i));
                                    }
                                })
                                .call()
                                .entity(TareaPdfImportResult.class);
                        break;
                    } catch (Exception ex) {
                        if (!esErrorCuota429(ex)) {
                            throw ex;
                        }
                        if (intento == MAX_REINTENTOS_429) {
                            cuotaAgotadaEnLote = true;
                            break;
                        }
                        long esperaMs = calcularEsperaMs(ex, intento);
                        try {
                            Thread.sleep(esperaMs);
                        } catch (InterruptedException ie) {
                            Thread.currentThread().interrupt();
                            throw ex;
                        }
                    }
                }

                if (cuotaAgotadaEnLote) {
                    lotesPendientes.add((inicio + 1) + "-" + fin);
                    continue;
                }
                if (respuesta == null || respuesta.tareas() == null) {
                    continue;
                }

                for (int j = 0; j < respuesta.tareas().size(); j++) {
                    TareaPdfDraft raw = respuesta.tareas().get(j);
                    TareaPdfDraft normalizada = normalizar(raw, inicio + 1, fin);
                    if (normalizada.titulo().isBlank() && normalizada.descripcion().isBlank()) {
                        continue;
                    }

                    String clave = (normalizada.titulo() + "|" + normalizada.jugadores() + "|" + normalizada.dificultad())
                            .toLowerCase(Locale.ROOT);
                    if (!clavesVistas.contains(clave)) {
                        clavesVistas.add(clave);
                        int indice = resultadoFinal.size();
                        resultadoFinal.add(normalizada);

                        BufferedImage paginaRef = paginasLote.get(normalizada.paginaOrigen());
                        if (paginaRef != null) {
                            byte[] recorte = recortarCaja(paginaRef, normalizada);
                            imagenesGuardadas.put(normalizada.paginaOrigen() + "-" + indice, recorte);
                        }
                    }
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

    public byte[] obtenerImagenPagina(String importId, int numeroPagina) {
        if (importId == null) return null;
        Map<String, byte[]> mapa = cacheImagenes.get(importId);
        if (mapa == null) return null;
        return mapa.get(String.valueOf(numeroPagina));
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

    public record ResultadoAnalisis(String importId, List<TareaPdfDraft> borradores, String aviso) {
    }
}