package org.footlabxc.footlab.model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="dias_entrenamiento")
public class DiaEntrenamiento {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name="club_id", nullable = false)
    private Club club;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name="entrenador_id", nullable = false)
    private Usuario entrenador;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(nullable = false)
    private LocalTime horaInicio;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Categoria categoria;

    @OneToMany(mappedBy = "diaEntrenamiento", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Sesion> sesiones = new ArrayList<>();

    public DiaEntrenamiento() {}

    public DiaEntrenamiento(Club club, Usuario entrenador, LocalDate fecha, LocalTime hora, Categoria categoria, List<Sesion> sesiones) {
        this.club = club;
        this.entrenador = entrenador;
        this.fecha = fecha;
        this.horaInicio = hora;
        this.categoria = categoria;
        this.sesiones = sesiones;
    }

    public Long getId() {
        return id;
    }

    public List<Sesion> getSesiones() {
        return sesiones;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public Club getClub() {
        return club;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public Usuario getEntrenador() {
        return entrenador;
    }

    public void setSesiones(List<Sesion> sesiones) {
        this.sesiones = sesiones;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setEntrenador(Usuario entrenador) {
        this.entrenador = entrenador;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public void setClub(Club club) {
        this.club = club;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public void setHoraInicio(LocalTime horaInicio) {
        this.horaInicio = horaInicio;
    }
}