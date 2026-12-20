package com.classroom.christmastree.exception;

import org.springframework.http.HttpStatus;

/**
 * Error de negocio con su código HTTP y un código estable que entiende el frontend.
 * Lo traduce a JSON {@link GlobalExceptionHandler}.
 */
public class ApiException extends RuntimeException {

    private final HttpStatus status;
    private final String code;

    public ApiException(HttpStatus status, String code, String message) {
        super(message);
        this.status = status;
        this.code = code;
    }

    public HttpStatus status() {
        return status;
    }

    public String code() {
        return code;
    }

    public static ApiException duplicateOrnament() {
        return new ApiException(HttpStatus.CONFLICT, "ADORNO_REPETIDO",
                "Ya habías colgado un adorno idéntico. Cambia algo (color, tamaño, mensaje...) para crear uno nuevo.");
    }

    public static ApiException treeFull(int max) {
        return new ApiException(HttpStatus.CONFLICT, "ARBOL_LLENO",
                "¡El árbol está lleno! Ya tiene " + max + " adornos.");
    }

    public static ApiException studentLimit(int max) {
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, "LIMITE_POR_ALUMNO",
                "Ya has colgado " + max + " adornos. ¡Deja sitio para tus compañeros!");
    }

    public static ApiException wrongPassword() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "CONTRASENA_INCORRECTA",
                "Contraseña del profesor incorrecta.");
    }

    public static ApiException tooManyAttempts(long secondsLeft) {
        return new ApiException(HttpStatus.TOO_MANY_REQUESTS, "DEMASIADOS_INTENTOS",
                "Demasiados intentos fallidos. Espera " + secondsLeft + " segundos.");
    }
}
