package com.classroom.christmastree.model;

/** Punto en el sistema de coordenadas del lienzo SVG del árbol. */
public record Point(double x, double y) {

    public double distanceTo(Point other) {
        return Math.hypot(x - other.x, y - other.y);
    }
}
