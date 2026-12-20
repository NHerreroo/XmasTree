package com.classroom.christmastree.dto;

/**
 * Evento publicado en el tópico WebSocket {@code /topic/ornaments}.
 *
 * @param evento        tipo de evento
 * @param revision      revisión del árbol tras el evento
 * @param adorno        adorno añadido (solo en ADORNO_ANADIDO)
 * @param total         número de adornos tras el evento
 * @param participantes alumnos distintos que han participado
 * @param ultimoAlumno  último alumno que ha participado
 * @param conexiones    pantallas conectadas
 * @param escala        escala de todos los adornos (baja cuando el árbol se llena)
 */
public record TreeEvent(
        Type evento,
        long revision,
        OrnamentResponse adorno,
        int total,
        int participantes,
        String ultimoAlumno,
        int conexiones,
        double escala) {

    public enum Type {
        /** Se ha colgado un adorno nuevo. */
        ADORNO_ANADIDO,
        /** El profesor ha vaciado el árbol. */
        ARBOL_REINICIADO,
        /** Ha cambiado el número de pantallas conectadas (no modifica el árbol). */
        CONEXIONES
    }
}
