package com.classroom.christmastree.dto;

import java.util.List;

/**
 * Estado completo del árbol. Lo pide cada cliente al conectarse (y al reconectarse)
 * para sincronizarse con lo que ya se ha añadido.
 *
 * @param revision     revisión actual del árbol; aumenta con cada cambio
 * @param adornos      adornos colgados, en orden de llegada
 * @param total        número de adornos
 * @param participantes número de alumnos distintos que han participado
 * @param ultimoAlumno nombre del último alumno que ha añadido un adorno (o null)
 * @param maxAdornos   capacidad máxima del árbol
 * @param conexiones   pantallas conectadas en tiempo real
 * @param escala       escala de todos los adornos (1 = tamaño original; baja cuando el árbol se llena)
 */
public record TreeStateResponse(
        long revision,
        List<OrnamentResponse> adornos,
        int total,
        int participantes,
        String ultimoAlumno,
        int maxAdornos,
        int conexiones,
        double escala) {
}
