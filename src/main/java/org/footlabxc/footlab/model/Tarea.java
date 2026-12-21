package org.footlabxc.footlab.model;

import jakarta.persistence.*;

@Entity
@Table(name = "tareas")
public class Tarea {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String titulo;

    private String fase;
    private Integer duracionMin;

    @Column(columnDefinition = "TEXT")
    private String descripcion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "creador_id")
    private Usuario creador;

    public Tarea() {
    }

    public Long getId() { return id; }

    public void setId(Long id) { this.id = id; }


    public String getTitulo() { return titulo; }

    public void setTitulo(String titulo) { this.titulo = titulo; }

    public String getFase() { return fase; }

    public void setFase(String fase) { this.fase = fase; }

    public Integer getDuracionMin() { return duracionMin; }

    public void setDuracionMin(Integer duracionMin) { this.duracionMin = duracionMin; }

    public String getDescripcion() { return descripcion; }

    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public Usuario getCreador() { return creador; }

    public void setCreador(Usuario creador) { this.creador = creador; }
}