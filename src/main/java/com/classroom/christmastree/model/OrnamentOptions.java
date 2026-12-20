package com.classroom.christmastree.model;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Valores permitidos para los campos opcionales de "elegir una opción".
 * El código que escriben los alumnos es el nombre en minúsculas (por ejemplo "rayas").
 */
public final class OrnamentOptions {

    private OrnamentOptions() {
    }

    /** Relleno del adorno con el color principal y el secundario. */
    public enum Patron { LISO, RAYAS, PUNTOS, CUADROS, ZIGZAG }

    /** Forma del marco de fotos (tipo "marco"). */
    public enum Forma { REDONDA, CUADRADA, CORAZON, ESTRELLA, HEXAGONO }

    /** Movimiento del adorno en el árbol. */
    public enum Animacion { NINGUNA, BALANCEAR, GIRAR, PARPADEAR, LATIR, SALTAR }

    /** Zona del árbol donde se prefiere colgar el adorno. */
    public enum Posicion { AUTO, ARRIBA, CENTRO, ABAJO }

    /** Códigos de un enum: ["liso", "rayas", ...]. */
    public static List<String> codes(Class<? extends Enum<?>> type) {
        return Arrays.stream(type.getEnumConstants()).map(e -> e.name().toLowerCase(Locale.ROOT)).toList();
    }
}
