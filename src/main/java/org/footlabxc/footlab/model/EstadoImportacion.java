package org.footlabxc.footlab.model;

import java.util.List;

public class EstadoImportacion {

    public enum Fase {
        LEYENDO_PDF,
        FILTRANDO_PAGINAS,
        ANALIZANDO_VISION,
        RECORTANDO_DIAGRAMAS,
        COMPLETADO,
        ERROR
    }

    private final String importId;
    private final String propietario;
    private final long creadoEnMs;

    private volatile Fase fase = Fase.LEYENDO_PDF;
    private volatile String mensaje = "Preparando importación...";
    private volatile int totalPaginas;
    private volatile int paginasProcesadas;
    private volatile int lotesCompletados;
    private volatile int totalLotes;
    private volatile int tareasDetectadas;
    private volatile boolean terminado;
    private volatile String error;
    private volatile String aviso;
    private volatile List<TareaPdfDraft> borradores;

    public EstadoImportacion(String importId, String propietario) {
        this.importId = importId;
        this.propietario = propietario;
        this.creadoEnMs = System.currentTimeMillis();
    }

    public int getPorcentaje() {
        if (terminado && error == null) {
            return 100;
        }
        // Tramos consecutivos para que la barra nunca retroceda
        return switch (fase) {
            case LEYENDO_PDF -> 5;
            case FILTRANDO_PAGINAS -> 5 + (totalPaginas > 0 ? (paginasProcesadas * 15) / totalPaginas : 0);
            case ANALIZANDO_VISION -> 20 + (totalLotes > 0 ? (lotesCompletados * 70) / totalLotes : 0);
            case RECORTANDO_DIAGRAMAS -> 92;
            case COMPLETADO -> 100;
            case ERROR -> totalLotes > 0 ? 20 + (lotesCompletados * 70) / totalLotes : 5;
        };
    }

    public ProgresoDto toDto() {
        return new ProgresoDto(
                importId,
                fase.name(),
                mensaje,
                getPorcentaje(),
                totalPaginas,
                paginasProcesadas,
                lotesCompletados,
                totalLotes,
                tareasDetectadas,
                terminado,
                error,
                aviso
        );
    }

    public String getImportId() { return importId; }
    public String getPropietario() { return propietario; }
    public long getCreadoEnMs() { return creadoEnMs; }
    public Fase getFase() { return fase; }
    public void setFase(Fase fase) { this.fase = fase; }
    public String getMensaje() { return mensaje; }
    public void setMensaje(String mensaje) { this.mensaje = mensaje; }
    public int getTotalPaginas() { return totalPaginas; }
    public void setTotalPaginas(int totalPaginas) { this.totalPaginas = totalPaginas; }
    public int getPaginasProcesadas() { return paginasProcesadas; }
    public void setPaginasProcesadas(int paginasProcesadas) { this.paginasProcesadas = paginasProcesadas; }
    public int getLotesCompletados() { return lotesCompletados; }
    public void setLotesCompletados(int lotesCompletados) { this.lotesCompletados = lotesCompletados; }
    public int getTotalLotes() { return totalLotes; }
    public void setTotalLotes(int totalLotes) { this.totalLotes = totalLotes; }
    public int getTareasDetectadas() { return tareasDetectadas; }
    public void setTareasDetectadas(int tareasDetectadas) { this.tareasDetectadas = tareasDetectadas; }
    public boolean isTerminado() { return terminado; }
    public void setTerminado(boolean terminado) { this.terminado = terminado; }
    public String getError() { return error; }
    public void setError(String error) { this.error = error; }
    public String getAviso() { return aviso; }
    public void setAviso(String aviso) { this.aviso = aviso; }
    public List<TareaPdfDraft> getBorradores() { return borradores; }
    public void setBorradores(List<TareaPdfDraft> borradores) { this.borradores = borradores; }

    public record ProgresoDto(
            String importId,
            String fase,
            String mensaje,
            int porcentaje,
            int totalPaginas,
            int paginasProcesadas,
            int lotesCompletados,
            int totalLotes,
            int tareasDetectadas,
            boolean terminado,
            String error,
            String aviso
    ) {}
}