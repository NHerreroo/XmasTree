package com.classroom.christmastree.dto;

import com.classroom.christmastree.validation.SafeText;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Petición para colgar un adorno: nombre del alumno + adorno.
 *
 * @param alumno  nombre del alumno (obligatorio)
 * @param adorno  el JSON del adorno escrito por el alumno
 * @param envioId identificador opcional del envío generado por el navegador. Si llega dos veces
 *                el mismo (doble clic, reintento por red lenta...) el adorno no se duplica.
 */
public record SubmissionRequest(

        @NotBlank(message = "El nombre del alumno es obligatorio.")
        @Size(max = SubmissionRequest.ALUMNO_MAX, message = "El nombre del alumno no puede superar los {max} caracteres.")
        @SafeText(field = "alumno")
        String alumno,

        @NotNull(message = "Falta el adorno: envía su JSON en la propiedad 'adorno'.")
        @Valid
        OrnamentRequest adorno,

        @Pattern(regexp = "^[A-Za-z0-9-]{8,64}$", message = "El identificador de envío no es válido.")
        String envioId) {

    public static final int ALUMNO_MAX = 30;

    public SubmissionRequest {
        alumno = Texts.clean(alumno);
    }
}
