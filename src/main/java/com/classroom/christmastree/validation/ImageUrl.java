package com.classroom.christmastree.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Enlace https a una imagen. null es válido. */
@Documented
@Constraint(validatedBy = ImageUrlValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ImageUrl {

    String message() default "El campo 'foto' debe ser un enlace que empiece por https://, por ejemplo \"https://upload.wikimedia.org/...jpg\".";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
