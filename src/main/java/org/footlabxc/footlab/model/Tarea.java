package org.footlabxc.footlab.model;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "tareas")
public class Tarea {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String titulo;

    @Column(nullable = false)
    private int jugadores;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String objectivos;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String descripcion;

    @Column(name = "imagen", columnDefinition = "LONGBLOB")
    private byte[] imagen;

    private String imagenContentType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Dificultad dificultad;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creador_id")
    private Usuario creador;

    @Column(nullable = false)
    private boolean publicada = false;

    private Long tareaOrigenId;

    public Tarea() {
    }

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }


    public String getTitulo() { return titulo; }

    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getDescripcion() { return descripcion; }

    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public Usuario getCreador() { return creador; }

    public void setCreador(Usuario creador) { this.creador = creador; }

    public Dificultad getDificultad() {
        return dificultad;
    }

    public int getJugadores() {
        return jugadores;
    }

    public String getObjectivos() {
        return objectivos;
    }

    public byte[] getImagen() {
        return imagen;
    }

    public void setImagen(byte[] imagen) {
        this.imagen = imagen;
    }

    public String getImagenContentType() {
        return imagenContentType;
    }

    public void setImagenContentType(String imagenContentType) {
        this.imagenContentType = imagenContentType;
    }

    public void setJugadores(int jugadores) {
        this.jugadores = jugadores;
    }

    public void setDificultad(Dificultad dificultad) {
        this.dificultad = dificultad;
    }

    public void setObjectivos(String objectivos) {
        this.objectivos = objectivos;
    }

    public boolean isPublicada() {
        return publicada;
    }

    public void setPublicada(boolean publicada) {
        this.publicada = publicada;
    }

    public void setTareaOrigenId(Long tareaOrigenId) { this.tareaOrigenId = tareaOrigenId; }

    public boolean isImportada() { return tareaOrigenId != null; }
}