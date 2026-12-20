package com.classroom.christmastree.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class SafeTextValidator implements ConstraintValidator<SafeText, String> {

    /** Prohibidos: < > y caracteres de control (incluidos saltos de línea y tabuladores). */
    private static final Pattern FORBIDDEN = Pattern.compile("[<>\\p{Cntrl}\\u2028\\u2029]");
    private static final Pattern JS_URL = Pattern.compile("(?i)javascript\\s*:");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return !FORBIDDEN.matcher(value).find() && !JS_URL.matcher(value).find();
    }
}
