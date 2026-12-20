package com.classroom.christmastree.model;

import java.util.List;

/**
 * Geometría del árbol, compartida entre el servidor (que coloca los adornos)
 * y el navegador (que dibuja el árbol). Es la única fuente de verdad: el frontend
 * la recibe en la configuración de la página, así ambos coinciden siempre.
 *
 * @param width   ancho del lienzo SVG
 * @param height  alto del lienzo SVG
 * @param centerX eje central del árbol
 * @param minY    altura mínima para colgar adornos (por debajo de la estrella)
 * @param tiers   pisos del árbol, de arriba abajo
 */
public record TreeGeometry(double width, double height, double centerX, double minY, List<Tier> tiers) {

    /** Un piso del árbol: triángulo con vértice superior y base. */
    public record Tier(double apexY, double baseY, double halfWidth) {

        /** Semiancho del piso a la altura y (0 si y está fuera del piso). */
        public double halfWidthAt(double y) {
            if (y < apexY || y > baseY) {
                return 0;
            }
            return halfWidth * (y - apexY) / (baseY - apexY);
        }

        public double area() {
            return halfWidth * (baseY - apexY);
        }
    }

    public static final TreeGeometry DEFAULT = new TreeGeometry(
            600, 760, 300, 118,
            List.of(
                    new Tier(70, 270, 125),
                    new Tier(170, 450, 195),
                    new Tier(310, 640, 265)));
}
