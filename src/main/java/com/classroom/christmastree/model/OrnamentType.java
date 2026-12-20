package com.classroom.christmastree.model;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import java.util.stream.Collectors;

/** Tipos de adorno permitidos. El código es el valor que escriben los alumnos en el campo "tipo". */
public enum OrnamentType {
    BOLA("bola", "Bola", "🔴"),
    ESTRELLA("estrella", "Estrella", "⭐"),
    REGALO("regalo", "Regalo", "🎁"),
    CAMPANA("campana", "Campana", "🔔"),
    BASTON("baston", "Bastón", "🍭"),
    COPO("copo", "Copo de nieve", "❄️"),
    CORAZON("corazon", "Corazón", "❤️"),
    CALCETIN("calcetin", "Calcetín", "🧦"),
    GORRO("gorro", "Gorro", "🎅"),
    MUNECO("muneco", "Muñeco de nieve", "⛄"),
    MARCO("marco", "Marco de fotos", "🖼️");

    private final String code;
    private final String label;
    private final String emoji;

    OrnamentType(String code, String label, String emoji) {
        this.code = code;
        this.label = label;
        this.emoji = emoji;
    }

    public String code() {
        return code;
    }

    public String label() {
        return label;
    }

    public String emoji() {
        return emoji;
    }

    public static Optional<OrnamentType> fromCode(String value) {
        if (value == null) {
            return Optional.empty();
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return Arrays.stream(values()).filter(t -> t.code.equals(normalized)).findFirst();
    }

    /** Lista legible de códigos permitidos: "bola, estrella, regalo, ...". */
    public static String allowedCodes() {
        return Arrays.stream(values()).map(OrnamentType::code).collect(Collectors.joining(", "));
    }
}
