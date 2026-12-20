package com.classroom.christmastree.model;

import java.util.List;

/**
 * Personalización opcional de un adorno (todo lo que no es nombre, tipo, color, tamaño ni mensaje).
 * Los valores ausentes ya vienen resueltos a su valor por defecto o a null.
 */
public record OrnamentStyle(
        String colorSecundario,
        String colorBorde,
        String patron,
        String forma,
        String foto,
        String emoji,
        String letras,
        List<String> pegatinas,
        boolean brillo,
        String animacion,
        double opacidad,
        String posicion) {
}
