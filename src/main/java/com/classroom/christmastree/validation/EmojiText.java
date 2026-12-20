package com.classroom.christmastree.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Un emoji (puede ser compuesto, como 👨‍🎄 o una bandera). null es válido. */
@Documented
@Constraint(validatedBy = EmojiTextValidator.class)
@Target({ElementType.FIELD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT, ElementType.TYPE_USE})
@Retention(RetentionPolicy.RUNTIME)
public @interface EmojiText {

    String field();

    String message() default "El campo '{field}' debe contener un solo emoji, por ejemplo \"🎅\".";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
