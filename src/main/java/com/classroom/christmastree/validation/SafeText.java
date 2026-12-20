package com.classroom.christmastree.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Texto seguro: no admite los caracteres {@code < >} (que permitirían escribir etiquetas HTML
 * o {@code <script>}) ni caracteres de control. Un valor null se considera válido
 * (para los campos obligatorios se combina con {@code @NotBlank}).
 */
@Documented
@Constraint(validatedBy = SafeTextValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface SafeText {

    /** Nombre del campo para el mensaje de error. */
    String field();

    String message() default "El campo '{field}' no puede contener HTML, los símbolos < > ni caracteres de control.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
