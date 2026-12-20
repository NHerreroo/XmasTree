package com.classroom.christmastree.dto;

import com.classroom.christmastree.model.OrnamentOptions;
import com.classroom.christmastree.model.OrnamentType;
import com.classroom.christmastree.model.TreeGeometry;

import java.util.Arrays;
import java.util.List;

/**
 * Configuración que recibe el navegador al cargar la página (reglas de validación y
 * geometría del árbol), para que frontend y backend usen exactamente los mismos valores.
 */
public record ClientConfig(
        List<TypeInfo> tipos,
        int tamanoMin,
        int tamanoMax,
        int nombreMax,
        int mensajeMax,
        int alumnoMax,
        int fotoMax,
        int pegatinasMax,
        int rotacionMin,
        int rotacionMax,
        List<String> patrones,
        List<String> formas,
        List<String> animaciones,
        List<String> posiciones,
        TreeGeometry geometria) {

    public record TypeInfo(String codigo, String etiqueta, String emoji) {
    }

    public static ClientConfig create() {
        List<TypeInfo> tipos = Arrays.stream(OrnamentType.values())
                .map(t -> new TypeInfo(t.code(), t.label(), t.emoji()))
                .toList();
        return new ClientConfig(tipos,
                OrnamentRequest.TAMANO_MIN, OrnamentRequest.TAMANO_MAX,
                OrnamentRequest.NOMBRE_MAX, OrnamentRequest.MENSAJE_MAX,
                SubmissionRequest.ALUMNO_MAX,
                OrnamentRequest.FOTO_MAX, OrnamentRequest.PEGATINAS_MAX,
                OrnamentRequest.ROTACION_MIN, OrnamentRequest.ROTACION_MAX,
                OrnamentOptions.codes(OrnamentOptions.Patron.class),
                OrnamentOptions.codes(OrnamentOptions.Forma.class),
                OrnamentOptions.codes(OrnamentOptions.Animacion.class),
                OrnamentOptions.codes(OrnamentOptions.Posicion.class),
                TreeGeometry.DEFAULT);
    }
}
