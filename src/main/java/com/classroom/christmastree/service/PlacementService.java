package com.classroom.christmastree.service;

import com.classroom.christmastree.model.Ornament;
import com.classroom.christmastree.model.Point;
import com.classroom.christmastree.model.TreeGeometry;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Random;
import java.util.random.RandomGenerator;

/**
 * Decide dónde se cuelga cada adorno.
 * <p>
 * Algoritmo "best candidate": genera muchas posiciones aleatorias dentro de la silueta del árbol
 * y se queda con la que deja más hueco respecto a los adornos ya colgados (teniendo en cuenta su tamaño).
 * <p>
 * Todos los tamaños se multiplican por la {@code scale} actual del árbol: cuando el árbol se llena,
 * {@link OrnamentService} reduce la escala para que siempre quepan más adornos sin solaparse.
 */
@Service
public class PlacementService {

    private static final int CANDIDATES = 400;
    private static final double EDGE_MARGIN = 4;

    /** Posición propuesta y hueco libre hasta el adorno más cercano (negativo si se solaparía). */
    public record Spot(Point point, double clearance) {
    }

    private final TreeGeometry geometry;
    private final RandomGenerator random;

    public PlacementService() {
        this(TreeGeometry.DEFAULT, new Random());
    }

    PlacementService(TreeGeometry geometry, RandomGenerator random) {
        this.geometry = geometry;
        this.random = random;
    }

    /** Mejor posición para un adorno de tamaño {@code size} (escala 1, cualquier zona). */
    public Point findSpot(List<Ornament> existing, int size) {
        return findSpot(existing, size, "auto");
    }

    /** Mejor posición prefiriendo una zona ("arriba", "centro", "abajo" o "auto"), a escala 1. */
    public Point findSpot(List<Ornament> existing, int size, String zone) {
        return findSpot(existing, size, zone, 1.0, Double.NEGATIVE_INFINITY).point();
    }

    /**
     * Busca sitio con los tamaños multiplicados por {@code scale}.
     * Se usa la zona preferida si allí queda un hueco de al menos {@code minGap}; si no, cualquier parte del árbol.
     * Devuelve siempre la mejor posición encontrada junto con su hueco libre, para que quien llama
     * decida si es suficiente o si hay que reducir la escala.
     */
    public Spot findSpot(List<Ornament> existing, int size, String zone, double scale, double minGap) {
        double[] range = zoneRange(zone);
        Spot inZone = search(existing, size, scale, range[0], range[1]);
        if (inZone != null && inZone.clearance() >= minGap) {
            return inZone;
        }
        Spot anywhere = search(existing, size, scale, Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY);
        Spot best = better(inZone, anywhere);
        return best != null ? best : new Spot(fallback(size * scale / 2), Double.NEGATIVE_INFINITY);
    }

    private static Spot better(Spot a, Spot b) {
        if (a == null) {
            return b;
        }
        if (b == null) {
            return a;
        }
        return b.clearance() > a.clearance() ? b : a;
    }

    private double[] zoneRange(String zone) {
        double top = geometry.minY();
        double bottom = geometry.tiers().getLast().baseY();
        double third = (bottom - top) / 3;
        return switch (zone == null ? "auto" : zone) {
            case "arriba" -> new double[]{top, top + third};
            case "centro" -> new double[]{top + third, top + 2 * third};
            case "abajo" -> new double[]{top + 2 * third, bottom};
            default -> new double[]{Double.NEGATIVE_INFINITY, Double.POSITIVE_INFINITY};
        };
    }

    private Spot search(List<Ornament> existing, int size, double scale, double minY, double maxY) {
        double radius = size * scale / 2.0;
        Spot best = null;
        for (int i = 0; i < CANDIDATES; i++) {
            Point candidate = randomPointInside(radius);
            if (candidate == null || candidate.y() < minY || candidate.y() > maxY) {
                continue;
            }
            double score = clearance(candidate, radius, existing, scale);
            if (best == null || score > best.clearance()) {
                best = new Spot(candidate, score);
            }
        }
        return best;
    }

    /** Espacio libre entre el candidato y el adorno más cercano (negativo si se solapan). */
    private static double clearance(Point candidate, double radius, List<Ornament> existing, double scale) {
        double min = Double.MAX_VALUE;
        for (Ornament o : existing) {
            double gap = candidate.distanceTo(o.posicion()) - radius - o.tamano() * scale / 2.0;
            min = Math.min(min, gap);
        }
        return min;
    }

    /** Punto aleatorio uniforme dentro de un piso del árbol en el que quepa un adorno de ese radio. */
    private Point randomPointInside(double radius) {
        List<TreeGeometry.Tier> tiers = geometry.tiers();
        double totalArea = tiers.stream().mapToDouble(TreeGeometry.Tier::area).sum();
        double pick = random.nextDouble() * totalArea;
        TreeGeometry.Tier tier = tiers.getLast();
        for (TreeGeometry.Tier t : tiers) {
            pick -= t.area();
            if (pick <= 0) {
                tier = t;
                break;
            }
        }
        // sqrt da una distribución uniforme en el área del triángulo
        double t = Math.sqrt(random.nextDouble());
        double y = tier.apexY() + t * (tier.baseY() - tier.apexY());
        if (y < geometry.minY() + radius || y > tier.baseY() - radius - EDGE_MARGIN) {
            return null;
        }
        double usable = tier.halfWidthAt(y) - radius - EDGE_MARGIN;
        if (usable <= 0) {
            return null;
        }
        double x = geometry.centerX() + (random.nextDouble() * 2 - 1) * usable;
        return new Point(round(x), round(y));
    }

    private Point fallback(double radius) {
        TreeGeometry.Tier last = geometry.tiers().getLast();
        return new Point(geometry.centerX(), last.baseY() - radius - EDGE_MARGIN);
    }

    private static double round(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
