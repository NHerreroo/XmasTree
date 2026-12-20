package com.classroom.christmastree.dto;

/**
 * Respuesta al colgar un adorno.
 *
 * @param mensaje   texto para mostrar al alumno
 * @param adorno    el adorno colgado, con su posición
 * @param repetido  true si era un reenvío del mismo envío y no se ha creado nada nuevo
 * @param total     adornos en el árbol
 */
public record SubmissionResponse(String mensaje, OrnamentResponse adorno, boolean repetido, int total) {
}
