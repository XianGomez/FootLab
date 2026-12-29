package org.footlabxc.footlab.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.footlabxc.footlab.model.Dificultad;
import org.footlabxc.footlab.model.EstadoImportacion;
import org.footlabxc.footlab.model.TareaPdfDraft;
import org.footlabxc.footlab.model.TareaPdfImportResult;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeTypeUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class TareaPdfImportService {

    private static final int PAGINAS_POR_LOTE = 4;
    private static final int INTENTOS = 3;
    private static final long ESPERA_MS = 60_000;

    private static final String INSTRUCCIONES = """
            Eres un asistente para entrenadores de fútbol.
            Extrae todas las tareas de entrenamiento de las páginas, sin fusionar tareas distintas.
            Si no hay tareas, devuelve una lista vacía.
            paginaOrigen es el número de la página donde está la tarea.
            xMin, yMin, xMax, yMax son la caja del diagrama del campo, de 0 a 1000
            (0 = arriba/izquierda). Si no hay diagrama, déjalos en null.
            Dificultad: LUDICO, FACIL, MEDIO, AVANZADO, DIFICIL o MUY_DIFICIL.
            Jugadores: entero entre 1 y 40. Responde en español.
            """;

    private final ChatClient chatClient;

    // Importaciones en memoria: se pierden al reiniciar la aplicación
    private final Map<String, EstadoImportacion> estados = new ConcurrentHashMap<>();
    private final Map<String, List<byte[]>> imagenes = new ConcurrentHashMap<>();

    public TareaPdfImportService(ChatClient.Builder builder) {
        this.chatClient = builder.build();
    }

    /** Lanza el análisis en otro hilo y devuelve el id para consultar el progreso. */
    public String iniciarImportacionAsincrona(MultipartFile pdf, int desde, int hasta, String propietario)
            throws IOException {
        byte[] bytes = pdf.getBytes(); // hay que leerlo antes de que termine la petición
        String importId = UUID.randomUUID().toString();
        EstadoImportacion estado = new EstadoImportacion(importId, propietario);
        estados.put(importId, estado);

        new Thread(() -> analizar(bytes, desde, hasta, estado)).start();
        return importId;
    }

    private void analizar(byte[] bytes, int desde, int hasta, EstadoImportacion estado) {
        try (PDDocument documento = Loader.loadPDF(bytes)) {
            PDFRenderer renderer = new PDFRenderer(documento);
            int primera = Math.max(1, desde);
            int ultima = Math.min(documento.getNumberOfPages(), hasta);
            if (primera > ultima) {
                throw new IllegalArgumentException("El rango de páginas no es válido.");
            }

            List<TareaPdfDraft> tareas = new ArrayList<>();
            List<byte[]> recortes = new ArrayList<>(); // recortes.get(i) es la imagen de tareas.get(i)

            estado.setFase(EstadoImportacion.Fase.ANALIZANDO_VISION);
            estado.setTotalPaginas(ultima - primera + 1);
            estado.setTotalLotes((ultima - primera) / PAGINAS_POR_LOTE + 1);

            int lote = 0;
            for (int inicio = primera; inicio <= ultima; inicio += PAGINAS_POR_LOTE) {
                int fin = Math.min(inicio + PAGINAS_POR_LOTE - 1, ultima);
                estado.setMensaje("Analizando páginas " + inicio + "-" + fin + "...");

                List<TareaPdfDraft> encontradas;
                try {
                    encontradas = preguntarIa(renderer, inicio, fin);
                } catch (Exception ex) {
                    if (tareas.isEmpty()) {
                        throw ex;
                    }
                    // Nos quedamos con lo que ya tenemos
                    estado.setAviso("Importación parcial: falló a partir de la página " + inicio + ".");
                    break;
                }

                for (TareaPdfDraft encontrada : encontradas) {
                    TareaPdfDraft tarea = corregir(encontrada, inicio, fin);
                    tareas.add(tarea);
                    recortes.add(recortarDiagrama(renderer, tarea));
                }

                estado.setLotesCompletados(++lote);
                estado.setPaginasProcesadas(fin - primera + 1);
                estado.setTareasDetectadas(tareas.size());
            }

            if (tareas.isEmpty()) {
                throw new IllegalStateException("La IA no encontró tareas en el PDF.");
            }

            imagenes.put(estado.getImportId(), recortes);
            estado.setBorradores(tareas);
            estado.setFase(EstadoImportacion.Fase.COMPLETADO);
            estado.setMensaje("Análisis completado.");
        } catch (Exception ex) {
            ex.printStackTrace();
            estado.setFase(EstadoImportacion.Fase.ERROR);
            estado.setError(ex.getMessage() != null ? ex.getMessage() : ex.toString());
            estado.setMensaje("Error durante el análisis.");
        }
        estado.setTerminado(true);
    }

    /** Envía las páginas como imágenes. Si falla (por ejemplo, un 429), espera y reintenta. */
    private List<TareaPdfDraft> preguntarIa(PDFRenderer renderer, int inicio, int fin)
            throws IOException, InterruptedException {
        List<ByteArrayResource> paginas = new ArrayList<>();
        for (int p = inicio; p <= fin; p++) {
            BufferedImage imagen = renderer.renderImageWithDPI(p - 1, 110);
            paginas.add(new ByteArrayResource(convertir(imagen, "jpg")));
        }

        for (int intento = 1; ; intento++) {
            try {
                TareaPdfImportResult respuesta = chatClient.prompt()
                        .system(INSTRUCCIONES)
                        .user(u -> {
                            u.text("Las imágenes son las páginas " + inicio + " a " + fin + ", en orden.");
                            paginas.forEach(pagina -> u.media(MimeTypeUtils.IMAGE_JPEG, pagina));
                        })
                        .call()
                        .entity(TareaPdfImportResult.class);

                if (respuesta == null || respuesta.tareas() == null) {
                    return List.of();
                }
                return respuesta.tareas();
            } catch (Exception ex) {
                if (intento == INTENTOS) {
                    throw ex;
                }
                Thread.sleep(ESPERA_MS);
            }
        }
    }

    /** La IA a veces devuelve valores vacíos o fuera de rango. */
    private TareaPdfDraft corregir(TareaPdfDraft t, int inicio, int fin) {
        return new TareaPdfDraft(
                t.titulo() == null ? "" : t.titulo().trim(),
                Math.max(1, Math.min(40, t.jugadores())),
                t.dificultad() == null ? Dificultad.MEDIO : t.dificultad(),
                t.objectivos() == null ? "" : t.objectivos().trim(),
                t.descripcion() == null ? "" : t.descripcion().trim(),
                Math.max(inicio, Math.min(fin, t.paginaOrigen())),
                t.xMin(), t.yMin(), t.xMax(), t.yMax());
    }

    /** Recorta el diagrama; si las coordenadas no sirven, devuelve la página entera. */
    private byte[] recortarDiagrama(PDFRenderer renderer, TareaPdfDraft t) throws IOException {
        BufferedImage pagina = renderer.renderImageWithDPI(t.paginaOrigen() - 1, 150);

        if (t.xMin() != null && t.yMin() != null && t.xMax() != null && t.yMax() != null) {
            int x = Math.max(0, t.xMin() * pagina.getWidth() / 1000);
            int y = Math.max(0, t.yMin() * pagina.getHeight() / 1000);
            int ancho = Math.min(pagina.getWidth(), t.xMax() * pagina.getWidth() / 1000) - x;
            int alto = Math.min(pagina.getHeight(), t.yMax() * pagina.getHeight() / 1000) - y;

            // Una caja diminuta suele ser un error de la IA
            if (ancho > pagina.getWidth() / 10 && alto > pagina.getHeight() / 10) {
                pagina = pagina.getSubimage(x, y, ancho, alto);
            }
        }
        return convertir(pagina, "png");
    }

    private byte[] convertir(BufferedImage imagen, String formato) throws IOException {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        ImageIO.write(imagen, formato, salida);
        return salida.toByteArray();
    }

    public EstadoImportacion obtenerEstado(String importId, String propietario) {
        EstadoImportacion estado = estados.get(importId);
        if (estado == null || !estado.getPropietario().equals(propietario)) {
            return null;
        }
        return estado;
    }

    public ResultadoAnalisis obtenerResultado(String importId, String propietario) {
        EstadoImportacion estado = obtenerEstado(importId, propietario);
        if (estado == null || estado.getBorradores() == null) {
            return null;
        }
        return new ResultadoAnalisis(importId, estado.getBorradores(), estado.getAviso());
    }

    public byte[] obtenerImagenTarea(String importId, int pagina, int indice) {
        List<byte[]> recortes = imagenes.get(importId);
        if (recortes == null || indice < 0 || indice >= recortes.size()) {
            return null;
        }
        return recortes.get(indice);
    }

    public void limpiarImportacion(String importId) {
        estados.remove(importId);
        imagenes.remove(importId);
    }

    public record ResultadoAnalisis(String importId, List<TareaPdfDraft> borradores, String aviso) {
    }
}