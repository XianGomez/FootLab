package org.footlabxc.footlab.model;

public enum Dificultad {
    LUDICO(0),
    FACIL(2),
    MEDIO(4),
    AVANZADO(6),
    DIFICIL(8),
    MUY_DIFICIL(10);

    private int dificultad;

    Dificultad(int dificultadNum) {
        this.dificultad = dificultadNum;
    }

    public int getDificultad() {
        return dificultad;
    }
}
