package org.footlabxc.footlab.model;

import jakarta.persistence.*;
import org.springframework.cglib.core.Local;
import org.springframework.stereotype.Controller;

import java.time.LocalDateTime;

@Entity
@Table(name="registro_borg")
public class RegistroBorg {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne
    @JoinColumn(name="usuario_id")
    private Usuario usuario;

    @Column(name="carga", nullable = false)
    private int carga;

    @Column
    private LocalDateTime fechaHora;

    @Column(nullable = false)
    private boolean disponible;

    public RegistroBorg() {}

    public RegistroBorg(Usuario usuario, int carga, boolean disponible) {
        if (carga < 0 || carga > 10) {
            throw new IllegalArgumentException("El valor tiene que estar entre 0 y 10");
        }        this.fechaHora = LocalDateTime.now();
        this.usuario = usuario;
        this.carga = carga;
        this.fechaHora = LocalDateTime.now();
        this.disponible = disponible;
    }

    public LocalDateTime getFechaHora() {
        return fechaHora;
    }

    public Long getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public int getCarga() {
        return carga;
    }

    public boolean isDisponible() {
        return disponible;
    }

    public void setFechaHora(LocalDateTime fechaHora) {
        this.fechaHora = fechaHora;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setCarga(int carga) {
        this.carga = carga;
    }

    public void setDisponible(boolean disponible) {
        this.disponible = disponible;
    }
}
