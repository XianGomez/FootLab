package org.footlabxc.footlab.model;

import jakarta.persistence.*;

import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name="clubes")
public class Club {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nombre;

    @ElementCollection(targetClass = Categoria.class)
    @CollectionTable(name = "club_categorias", joinColumns = @JoinColumn(name = "club_id"))
    @Enumerated(EnumType.STRING)
    @Column(name = "categoria", nullable = false)
    private List<Categoria> categorias = new ArrayList<>();

    @OneToMany(mappedBy = "club")
    private List<Usuario> jugadores = new ArrayList<>();

    public Club() {}

    public Club(String nombre, List<Categoria> categorias, List<Usuario> jugadores) {
        this.nombre = nombre;
        this.categorias = categorias;
        this.jugadores = jugadores;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public List<Categoria> getCategorias() {
        return categorias;
    }

    public List<Usuario> getJugadores() {
        return jugadores;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setCategorias(List<Categoria> categorias) {
        this.categorias = categorias;
    }

    public void setJugadores(List<Usuario> jugadores) {
        this.jugadores = jugadores;
    }
}
