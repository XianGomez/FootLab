package org.footlabxc.footlab.model;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "registros_jugador")
public class RegistrosJugador {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id", nullable = false)
    private Long id;

    @Column(name = "borg")
    private Integer borg;

    @Column(name = "comentario", length = 1000)
    private String comentario;

    @Column(name = "estado_animico", nullable = false)
    private String estadoAnimico;

    @Column(name = "estado_fisico", nullable = false)
    private String estadoFisico;

    @Column(name = "fecha", nullable = false)
    private Instant fecha;

    @Column(name = "momento", nullable = false)
    private String momento;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "jugador_id", nullable = false)
    private Usuario jugador;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getBorg() {
        return borg;
    }

    public void setBorg(Integer borg) {
        this.borg = borg;
    }

    public String getComentario() {
        return comentario;
    }

    public void setComentario(String comentario) {
        this.comentario = comentario;
    }

    public String getEstadoAnimico() {
        return estadoAnimico;
    }

    public void setEstadoAnimico(String estadoAnimico) {
        this.estadoAnimico = estadoAnimico;
    }

    public String getEstadoFisico() {
        return estadoFisico;
    }

    public void setEstadoFisico(String estadoFisico) {
        this.estadoFisico = estadoFisico;
    }

    public Instant getFecha() {
        return fecha;
    }

    public void setFecha(Instant fecha) {
        this.fecha = fecha;
    }

    public String getMomento() {
        return momento;
    }

    public void setMomento(String momento) {
        this.momento = momento;
    }

    public Usuario getJugador() {
        return jugador;
    }

    public void setJugador(Usuario jugador) {
        this.jugador = jugador;
    }

}