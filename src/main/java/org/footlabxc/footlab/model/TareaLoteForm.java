package org.footlabxc.footlab.model;

import java.util.ArrayList;
import java.util.List;

public class TareaLoteForm {

    private String importId;
    private List<Item> items = new ArrayList<>();

    public String getImportId() {
        return importId;
    }

    public void setImportId(String importId) {
        this.importId = importId;
    }

    public List<Item> getItems() {
        return items;
    }

    public void setItems(List<Item> items) {
        this.items = items;
    }

    public static class Item {
        private boolean seleccionar = true;
        private int paginaOrigen = 1;
        private String titulo;
        private int jugadores = 10;
        private Dificultad dificultad = Dificultad.MEDIO;
        private String objectivos;
        private String descripcion;

        public boolean isSeleccionar() {
            return seleccionar;
        }

        public void setSeleccionar(boolean seleccionar) {
            this.seleccionar = seleccionar;
        }

        public int getPaginaOrigen() {
            return paginaOrigen;
        }

        public void setPaginaOrigen(int paginaOrigen) {
            this.paginaOrigen = paginaOrigen;
        }

        public String getTitulo() {
            return titulo;
        }

        public void setTitulo(String titulo) {
            this.titulo = titulo;
        }

        public int getJugadores() {
            return jugadores;
        }

        public void setJugadores(int jugadores) {
            this.jugadores = jugadores;
        }

        public Dificultad getDificultad() {
            return dificultad;
        }

        public void setDificultad(Dificultad dificultad) {
            this.dificultad = dificultad;
        }

        public String getObjectivos() {
            return objectivos;
        }

        public void setObjectivos(String objectivos) {
            this.objectivos = objectivos;
        }

        public String getDescripcion() {
            return descripcion;
        }

        public void setDescripcion(String descripcion) {
            this.descripcion = descripcion;
        }
    }
}