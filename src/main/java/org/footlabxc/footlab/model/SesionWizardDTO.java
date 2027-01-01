package org.footlabxc.footlab.model;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

public class SesionWizardDTO {

    private String entrenadorNombre;
    private String auxiliar = "-";
    private String temporada;
    private String club;
    private Categoria categoria;
    private LocalDate fechaCreacion;
    private LocalDate diaEntrenamiento;
    private LocalTime horaInicio = LocalTime.of(18,0);

    private List<Long> jugadoresDisponiblesIds = new ArrayList<>();

    private boolean incluirCalentamiento = true;
    private boolean incluirVueltaCalma = true;

    private List<Long> calentamientoIds = new ArrayList<>();
    private List<Long> partePrincipalIds = new ArrayList<>();
    private List<Long> vueltaCalmaIds = new ArrayList<>();

    private int duracionCalentamientoMin = 15;
    private int duracionPartePrincipalMin = 45;
    private int duracionVueltaCalmaMin = 10;

    public int calcularTiempoTotal() {
        int total = 0;
        if (incluirCalentamiento) {
            total += duracionCalentamientoMin;
        }
        total += duracionPartePrincipalMin;
        if (incluirVueltaCalma) {
            total+= duracionVueltaCalmaMin;
        }
        return total;
    }

    public static String calcularTemporadaDesdeFecha(LocalDate fecha) {
        LocalDate base = fecha != null ? fecha : LocalDate.now();
        int inicio = base.getMonthValue() >= 7 ? base.getYear() : base.getYear() - 1;
        int fin = inicio + 1;
        String yyInicio = String.format("%02d", inicio % 100);
        String yyFin = String.format("%02d", fin % 100);
        return yyInicio + "/" + yyFin;
    }

    public String getEntrenadorNombre() { return entrenadorNombre; }
    public void setEntrenadorNombre(String entrenadorNombre) { this.entrenadorNombre = entrenadorNombre; }

    public String getAuxiliar() { return auxiliar; }
    public void setAuxiliar(String auxiliar) { this.auxiliar = auxiliar; }

    public String getTemporada() { return temporada; }
    public void setTemporada(String temporada) { this.temporada = temporada; }

    public String getClub() { return club; }
    public void setClub(String club) { this.club = club; }

    public Categoria getCategoria() { return categoria; }
    public void setCategoria(Categoria categoria) { this.categoria = categoria; }

    public LocalDate getFechaCreacion() { return fechaCreacion; }
    public void setFechaCreacion(LocalDate fechaCreacion) { this.fechaCreacion = fechaCreacion; }

    public LocalDate getDiaEntrenamiento() { return diaEntrenamiento; }
    public void setDiaEntrenamiento(LocalDate diaEntrenamiento) { this.diaEntrenamiento = diaEntrenamiento; }

    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }

    public List<Long> getJugadoresDisponiblesIds() { return jugadoresDisponiblesIds; }
    public void setJugadoresDisponiblesIds(List<Long> jugadoresDisponiblesIds) { this.jugadoresDisponiblesIds = jugadoresDisponiblesIds; }

    public boolean isIncluirCalentamiento() { return incluirCalentamiento; }
    public void setIncluirCalentamiento(boolean incluirCalentamiento) { this.incluirCalentamiento = incluirCalentamiento; }

    public boolean isIncluirVueltaCalma() { return incluirVueltaCalma; }
    public void setIncluirVueltaCalma(boolean incluirVueltaCalma) { this.incluirVueltaCalma = incluirVueltaCalma; }

    public List<Long> getCalentamientoIds() { return calentamientoIds; }
    public void setCalentamientoIds(List<Long> calentamientoIds) { this.calentamientoIds = calentamientoIds; }

    public List<Long> getPartePrincipalIds() { return partePrincipalIds; }
    public void setPartePrincipalIds(List<Long> partePrincipalIds) { this.partePrincipalIds = partePrincipalIds; }

    public List<Long> getVueltaCalmaIds() { return vueltaCalmaIds; }
    public void setVueltaCalmaIds(List<Long> vueltaCalmaIds) { this.vueltaCalmaIds = vueltaCalmaIds; }

    public int getDuracionCalentamientoMin() { return duracionCalentamientoMin; }
    public void setDuracionCalentamientoMin(int duracionCalentamientoMin) { this.duracionCalentamientoMin = duracionCalentamientoMin; }

    public int getDuracionPrincipalMin() { return duracionPartePrincipalMin; }
    public void setDuracionPrincipalMin(int duracionPrincipalMin) { this.duracionPartePrincipalMin = duracionPrincipalMin; }

    public int getDuracionVueltaCalmaMin() { return duracionVueltaCalmaMin; }
    public void setDuracionVueltaCalmaMin(int duracionVueltaCalmaMin) { this.duracionVueltaCalmaMin = duracionVueltaCalmaMin; }
}



