package com.classroom.christmastree.dto;

/** Utilidades de normalización de textos introducidos por los alumnos. */
final class Texts {

    private Texts() {
    }

    /** Quita espacios al principio y al final y colapsa espacios repetidos. Mantiene null. */
    static String clean(String value) {
        if (value == null) {
            return null;
        }
        return value.strip().replaceAll(" {2,}", " ");
    }
}
