package org.footlabxc.footlab.model;

import com.fasterxml.jackson.annotation.JsonCreator;

import java.text.Normalizer;
import java.util.Locale;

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

    /** Lectura tolerante de la respuesta de la IA: "Alto", "Difícil", "muy alta"... */
    @JsonCreator
    public static Dificultad desdeTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            return MEDIO;
        }
        String clave = Normalizer.normalize(texto, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")          // quita tildes
                .trim()
                .toUpperCase(Locale.ROOT)
                .replaceAll("[\\s\\-]+", "_");

        return switch (clave) {
            case "LUDICO", "LUDICA", "JUEGO" -> LUDICO;
            case "FACIL", "BAJO", "BAJA", "BASICO", "BASICA", "INICIAL", "PRINCIPIANTE" -> FACIL;
            case "MEDIO", "MEDIA", "INTERMEDIO", "INTERMEDIA", "MODERADO", "MODERADA" -> MEDIO;
            case "AVANZADO", "AVANZADA", "MEDIO_ALTO", "MEDIA_ALTA" -> AVANZADO;
            case "DIFICIL", "ALTO", "ALTA" -> DIFICIL;
            case "MUY_DIFICIL", "MUY_ALTO", "MUY_ALTA", "EXPERTO" -> MUY_DIFICIL;
            default -> MEDIO; // un valor desconocido no debe tumbar toda la importación
        };
    }
}