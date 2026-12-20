package com.classroom.christmastree.dto;

import com.classroom.christmastree.model.Ornament;
import com.classroom.christmastree.model.OrnamentStyle;

import java.time.Instant;
import java.util.List;

/** Adorno tal y como se envía a los navegadores. */
public record OrnamentResponse(
        String id,
        String nombre,
        String tipo,
        String color,
        String mensaje,
        int tamano,
        String alumno,
        double x,
        double y,
        double rotacion,
        int numero,
        long revision,
        Instant creadoEn,
        String colorSecundario,
        String colorBorde,
        String patron,
        String forma,
        String foto,
        String emoji,
        String letras,
        List<String> pegatinas,
        boolean brillo,
        String animacion,
        double opacidad) {

    public static OrnamentResponse from(Ornament o) {
        OrnamentStyle s = o.estilo();
        return new OrnamentResponse(
                o.id(), o.nombre(), o.tipo().code(), o.color(), o.mensaje(), o.tamano(), o.alumno(),
                o.posicion().x(), o.posicion().y(), o.rotacion(), o.numero(), o.revision(), o.creadoEn(),
                s.colorSecundario(), s.colorBorde(), s.patron(), s.forma(), s.foto(), s.emoji(), s.letras(),
                s.pegatinas(), s.brillo(), s.animacion(), s.opacidad());
    }
}
