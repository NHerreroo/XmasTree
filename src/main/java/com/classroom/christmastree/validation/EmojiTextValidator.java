package com.classroom.christmastree.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.regex.Pattern;

public class EmojiTextValidator implements ConstraintValidator<EmojiText, String> {

    /** Solo pictogramas, modificadores de tono, banderas y unión (ZWJ / variación). */
    private static final Pattern ONLY_EMOJI = Pattern.compile(
            "^(?:\\p{IsExtended_Pictographic}|\\p{IsEmoji_Modifier}|[\\x{1F1E6}-\\x{1F1FF}]|\\x{200D}|\\x{FE0F}|\\x{20E3})+$");
    /** Máximo en unidades UTF-16: deja pasar emojis compuestos pero no frases de emojis. */
    private static final int MAX_LENGTH = 16;

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        if (value == null) {
            return true;
        }
        return !value.isEmpty() && value.length() <= MAX_LENGTH && ONLY_EMOJI.matcher(value).matches();
    }
}
