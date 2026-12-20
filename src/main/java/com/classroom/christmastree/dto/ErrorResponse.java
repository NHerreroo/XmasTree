package com.classroom.christmastree.dto;

import java.time.Instant;
import java.util.List;

/**
 * Formato único de los errores de la API.
 *
 * @param estado  código HTTP
 * @param codigo  código estable del error (JSON_MAL_FORMADO, VALIDACION...)
 * @param mensaje explicación general en lenguaje sencillo
 * @param errores errores concretos por campo (puede estar vacío)
 * @param fecha   instante del error
 */
public record ErrorResponse(int estado, String codigo, String mensaje, List<FieldError> errores, Instant fecha) {

    /** Error de un campo concreto. */
    public record FieldError(String campo, String mensaje) {
    }

    public static ErrorResponse of(int estado, String codigo, String mensaje) {
        return new ErrorResponse(estado, codigo, mensaje, List.of(), Instant.now());
    }

    public static ErrorResponse of(int estado, String codigo, String mensaje, List<FieldError> errores) {
        return new ErrorResponse(estado, codigo, mensaje, List.copyOf(errores), Instant.now());
    }
}
