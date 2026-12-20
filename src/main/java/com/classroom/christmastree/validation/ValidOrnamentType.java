package com.classroom.christmastree.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** El valor debe ser uno de los códigos de {@link com.classroom.christmastree.model.OrnamentType}. */
@Documented
@Constraint(validatedBy = ValidOrnamentTypeValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidOrnamentType {

    String message() default "El campo 'tipo' no es válido.";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
