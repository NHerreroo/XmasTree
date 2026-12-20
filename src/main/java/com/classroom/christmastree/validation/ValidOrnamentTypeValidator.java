package com.classroom.christmastree.validation;

import com.classroom.christmastree.model.OrnamentType;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class ValidOrnamentTypeValidator implements ConstraintValidator<ValidOrnamentType, String> {

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null || value.isBlank()) {
            return true; // de los vacíos se encarga @NotBlank
        }
        if (OrnamentType.fromCode(value).isPresent()) {
            return true;
        }
        context.disableDefaultConstraintViolation();
        context.buildConstraintViolationWithTemplate(
                        "El tipo '" + escapeTemplate(abbreviate(value)) + "' no existe. Tipos permitidos: "
                                + OrnamentType.allowedCodes() + ".")
                .addConstraintViolation();
        return false;
    }

    private static String abbreviate(String value) {
        String v = value.strip();
        return v.length() > 20 ? v.substring(0, 20) + "…" : v;
    }

    /** Evita que el valor del usuario se interprete como expresión de mensaje de Bean Validation. */
    private static String escapeTemplate(String value) {
        return value.replace("\\", "\\\\").replace("{", "\\{").replace("}", "\\}").replace("$", "\\$");
    }
}
