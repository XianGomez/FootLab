package org.footlabxc.footlab.model;

public record TareaPdfDraft(
        String titulo,
        int jugadores,
        Dificultad dificultad,
        String objectivos,
        String descripcion,
        int paginaOrigen,
        Integer xMin,
        Integer yMin,
        Integer xMax,
        Integer yMax
) {
}