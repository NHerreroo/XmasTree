package com.classroom.christmastree.dto;

import com.classroom.christmastree.model.OrnamentOptions;
import com.classroom.christmastree.validation.EmojiText;
import com.classroom.christmastree.validation.ImageUrl;
import com.classroom.christmastree.validation.OneOf;
import com.classroom.christmastree.validation.SafeText;
import com.classroom.christmastree.validation.ValidOrnamentType;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.util.List;
import java.util.Locale;

/**
 * El adorno tal y como lo escriben los alumnos en JSON. Obligatorios: nombre, tipo, color y tamano.
 * <pre>
 * {
 *   "nombre": "Mi bola navideña",
 *   "tipo": "bola",
 *   "color": "#ff0000",
 *   "tamano": 40,
 *   "mensaje": "Bon Nadal!",
 *   "colorSecundario": "#ffffff",
 *   "patron": "rayas",
 *   "emoji": "🎅",
 *   "animacion": "girar"
 * }
 * </pre>
 * Cualquier otra propiedad se rechaza (ver {@code spring.jackson.deserialization.fail-on-unknown-properties}).
 */
public record OrnamentRequest(

        // ------------------------------------------------------------ obligatorios
        @NotBlank(message = "El campo 'nombre' es obligatorio.")
        @Size(max = OrnamentRequest.NOMBRE_MAX, message = "El campo 'nombre' no puede superar los {max} caracteres.")
        @SafeText(field = "nombre")
        String nombre,

        @NotBlank(message = "El campo 'tipo' es obligatorio.")
        @ValidOrnamentType
        String tipo,

        @NotBlank(message = "El campo 'color' es obligatorio.")
        @Pattern(regexp = HEX, message = "El campo 'color' debe ser un color hexadecimal válido, por ejemplo \"#ff0000\".")
        String color,

        @NotNull(message = "El campo 'tamano' es obligatorio.")
        @Min(value = OrnamentRequest.TAMANO_MIN, message = "El campo 'tamano' debe ser como mínimo {value}.")
        @Max(value = OrnamentRequest.TAMANO_MAX, message = "El campo 'tamano' debe ser como máximo {value}.")
        Integer tamano,

        // ------------------------------------------------------------ opcionales
        @Size(max = OrnamentRequest.MENSAJE_MAX, message = "El campo 'mensaje' no puede superar los {max} caracteres.")
        @SafeText(field = "mensaje")
        String mensaje,

        @Pattern(regexp = HEX, message = "El campo 'colorSecundario' debe ser un color hexadecimal válido, por ejemplo \"#ffffff\".")
        String colorSecundario,

        @Pattern(regexp = HEX, message = "El campo 'colorBorde' debe ser un color hexadecimal válido, por ejemplo \"#000000\".")
        String colorBorde,

        @OneOf(value = OrnamentOptions.Patron.class, field = "patron")
        String patron,

        @OneOf(value = OrnamentOptions.Forma.class, field = "forma")
        String forma,

        @Size(max = OrnamentRequest.FOTO_MAX, message = "El enlace de 'foto' no puede superar los {max} caracteres.")
        @ImageUrl
        String foto,

        @EmojiText(field = "emoji")
        String emoji,

        @Pattern(regexp = "^[\\p{L}\\p{N}ºª!?¡¿.#+\\-]{1,3}$",
                message = "El campo 'letras' admite de 1 a 3 letras, números o signos (sin espacios), por ejemplo \"2ºB\".")
        String letras,

        @Size(max = OrnamentRequest.PEGATINAS_MAX, message = "El campo 'pegatinas' admite como máximo {max} emojis.")
        List<@NotNull(message = "Las pegatinas no pueden ser null.") @EmojiText(field = "pegatinas") String> pegatinas,

        Boolean brillo,

        @OneOf(value = OrnamentOptions.Animacion.class, field = "animacion")
        String animacion,

        @Min(value = OrnamentRequest.ROTACION_MIN, message = "El campo 'rotacion' debe ser como mínimo {value}.")
        @Max(value = OrnamentRequest.ROTACION_MAX, message = "El campo 'rotacion' debe ser como máximo {value}.")
        Integer rotacion,

        @DecimalMin(value = "0.3", message = "El campo 'opacidad' debe ser como mínimo 0.3.")
        @DecimalMax(value = "1.0", message = "El campo 'opacidad' debe ser como máximo 1.0.")
        Double opacidad,

        @OneOf(value = OrnamentOptions.Posicion.class, field = "posicion")
        String posicion) {

    static final String HEX = "^#([0-9a-fA-F]{6}|[0-9a-fA-F]{3})$";

    public static final int NOMBRE_MAX = 30;
    public static final int MENSAJE_MAX = 40;
    public static final int TAMANO_MIN = 20;
    public static final int TAMANO_MAX = 70;
    public static final int FOTO_MAX = 500;
    public static final int PEGATINAS_MAX = 3;
    public static final int ROTACION_MIN = -45;
    public static final int ROTACION_MAX = 45;

    /** Normaliza espacios y mayúsculas antes de validar. Los textos vacíos se tratan como "no indicado". */
    public OrnamentRequest {
        nombre = Texts.clean(nombre);
        tipo = lower(tipo);
        color = strip(color);
        mensaje = emptyToNull(Texts.clean(mensaje));
        colorSecundario = strip(colorSecundario);
        colorBorde = strip(colorBorde);
        patron = lower(patron);
        forma = lower(forma);
        foto = strip(foto);
        emoji = strip(emoji);
        letras = strip(letras);
        pegatinas = pegatinas == null ? null
                : pegatinas.stream().map(p -> p == null ? null : p.strip()).toList();
        animacion = lower(animacion);
        posicion = lower(posicion);
    }

    /** La forma solo tiene sentido en los marcos de fotos. */
    @JsonIgnore
    @AssertTrue(message = "El campo 'forma' solo se puede usar con \"tipo\": \"marco\".")
    public boolean isFormaSoloEnMarco() {
        return forma == null || "marco".equals(tipo);
    }

    private static String strip(String value) {
        return emptyToNull(value == null ? null : value.strip());
    }

    private static String lower(String value) {
        String v = strip(value);
        return v == null ? null : v.toLowerCase(Locale.ROOT);
    }

    private static String emptyToNull(String value) {
        return value == null || value.isEmpty() ? null : value;
    }
}
