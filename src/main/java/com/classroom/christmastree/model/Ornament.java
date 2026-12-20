package com.classroom.christmastree.model;

import java.time.Instant;

/**
 * Adorno colgado en el árbol. Es inmutable: una vez añadido no cambia.
 *
 * @param id        identificador único
 * @param nombre    nombre del adorno
 * @param tipo      tipo de adorno
 * @param color     color principal normalizado (#rrggbb, minúsculas)
 * @param mensaje   mensaje opcional (puede ser null)
 * @param tamano    tamaño en unidades del lienzo del árbol (20-70)
 * @param alumno    nombre del alumno que lo ha creado
 * @param posicion  posición asignada por el servidor en el lienzo del árbol
 * @param rotacion  rotación en grados
 * @param numero    número de adorno dentro del árbol (1, 2, 3...)
 * @param revision  revisión del árbol en la que se añadió (sirve para sincronizar clientes)
 * @param creadoEn  instante de creación
 * @param estilo    personalización opcional (foto, emoji, patrón, animación...)
 */
public record Ornament(
        String id,
        String nombre,
        OrnamentType tipo,
        String color,
        String mensaje,
        int tamano,
        String alumno,
        Point posicion,
        double rotacion,
        int numero,
        long revision,
        Instant creadoEn,
        OrnamentStyle estilo) {
}
