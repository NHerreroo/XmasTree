package com.classroom.christmastree.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.regex.Pattern;

public class ImageUrlValidator implements ConstraintValidator<ImageUrl, String> {

    /** Sin espacios, comillas ni < > (no se puede "salir" del atributo donde se usa). */
    private static final Pattern SAFE_CHARS = Pattern.compile("^[^\\s\"'<>\\\\`]+$");

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        if (!SAFE_CHARS.matcher(value).matches()) {
            return false;
        }
        try {
            URI uri = new URI(value);
            return "https".equalsIgnoreCase(uri.getScheme()) && uri.getHost() != null && !uri.getHost().isBlank();
        } catch (URISyntaxException e) {
            return false;
        }
    }
}
