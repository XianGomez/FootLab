package org.footlabxc.footlab.model;

import jakarta.persistence.*;

import java.util.List;

@Entity
@Table(name="entrenador")
public class Entrenador {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String nombre;
    private String apellidos;
    private String email;
    private String password;

    @OneToMany(mappedBy = "entrenador")
    private List<Grupo> grupos;

    @OneToMany(mappedBy = "entrenador")
    private List<Tarea> tareas;

    public Entrenador() {}

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public String getApellidos() {
        return apellidos;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }

    public List<Grupo> getGrupos() {
        return grupos;
    }

    public List<Tarea> getTareas() {
        return tareas;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public void setApellidos(String apellidos) {
        this.apellidos = apellidos;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public void setGrupos(List<Grupo> grupos) {
        this.grupos = grupos;
    }

    public void setTareas(List<Tarea> tareas) {
        this.tareas = tareas;
    }
}
