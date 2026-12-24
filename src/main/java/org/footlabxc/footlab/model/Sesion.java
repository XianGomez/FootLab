package org.footlabxc.footlab.model;

import jakarta.persistence.*;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "sesiones")
public class Sesion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dia_entrenamiento_id", nullable = false)
    private DiaEntrenamiento diaEntrenamiento;

    @Column(nullable = false)
    private String titulo;

    private LocalTime horaInicio;
    private String notas;

    @ManyToMany
    @JoinTable(
            name = "sesion_tareas",
            joinColumns = @JoinColumn(name = "sesion_id"),
            inverseJoinColumns = @JoinColumn(name = "tarea_id")
    )
    private List<Tarea> tareas = new ArrayList<>();

    public Sesion() {
    }

    public void addTarea(Tarea tarea) {
        if (!tareas.contains(tarea)) {
            tareas.add(tarea);
        }
    }

    public void removeTarea(Long tareaId) {
        for (int i = 0; i < tareas.size(); i++) {
            if (tareas.get(i).getId().equals(tareaId)) {
                tareas.remove(i);
                break;
            }
        }
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public DiaEntrenamiento getDiaEntrenamiento() { return diaEntrenamiento; }
    public void setDiaEntrenamiento(DiaEntrenamiento diaEntrenamiento) { this.diaEntrenamiento = diaEntrenamiento; }

    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }

    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }

    public String getNotas() { return notas; }
    public void setNotas(String notas) { this.notas = notas; }

    public List<Tarea> getTareas() { return tareas; }
    public void setTareas(List<Tarea> tareas) { this.tareas = tareas; }
}