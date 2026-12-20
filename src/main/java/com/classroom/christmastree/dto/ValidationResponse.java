package com.classroom.christmastree.dto;

/** Resultado de validar un adorno sin colgarlo. */
public record ValidationResponse(boolean valido, String mensaje) {
}
