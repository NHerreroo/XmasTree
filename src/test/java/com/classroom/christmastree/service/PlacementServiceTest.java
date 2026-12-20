package com.classroom.christmastree.service;

import com.classroom.christmastree.model.Ornament;
import com.classroom.christmastree.model.OrnamentStyle;
import com.classroom.christmastree.model.OrnamentType;
import com.classroom.christmastree.model.Point;
import com.classroom.christmastree.model.TreeGeometry;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;

class PlacementServiceTest {

    private final TreeGeometry geometry = TreeGeometry.DEFAULT;
    private final PlacementService placement = new PlacementService(geometry, new Random(42));

    @Test
    void ornamentsStayInsideTheTreeAndDoNotOverlapWhileThereIsRoom() {
        List<Ornament> placed = new ArrayList<>();
        for (int i = 0; i < 30; i++) {
            int size = 40;
            Point p = placement.findSpot(placed, size);
            assertThat(insideTree(p, size / 2.0)).as("adorno %d dentro del árbol: %s", i, p).isTrue();
            for (Ornament other : placed) {
                assertThat(p.distanceTo(other.posicion()))
                        .as("adorno %d no se solapa", i)
                        .isGreaterThanOrEqualTo(size);
            }
            placed.add(ornament(p, size));
        }
    }

    @Test
    void stillFindsASpotWhenTheTreeIsFull() {
        List<Ornament> placed = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            Point p = placement.findSpot(placed, 70);
            assertThat(insideTree(p, 35)).isTrue();
            placed.add(ornament(p, 70));
        }
    }

    @Test
    void respectsThePreferredZone() {
        List<Ornament> placed = new ArrayList<>();
        for (int i = 0; i < 5; i++) {
            Point top = placement.findSpot(placed, 26, "arriba");
            assertThat(top.y()).as("arriba").isLessThanOrEqualTo(292);
            placed.add(ornament(top, 26));
            Point bottom = placement.findSpot(placed, 40, "abajo");
            assertThat(bottom.y()).as("abajo").isGreaterThanOrEqualTo(466);
            placed.add(ornament(bottom, 40));
        }
    }

    private boolean insideTree(Point p, double radius) {
        if (p.y() - radius < geometry.minY()) {
            return false;
        }
        return geometry.tiers().stream().anyMatch(t ->
                p.y() <= t.baseY() && Math.abs(p.x() - geometry.centerX()) + radius <= t.halfWidthAt(p.y()));
    }

    private static Ornament ornament(Point p, int size) {
        OrnamentStyle style = new OrnamentStyle(null, null, "liso", null, null, null, null, List.of(), false, "ninguna", 1, "auto");
        return new Ornament("id", "n", OrnamentType.BOLA, "#ff0000", null, size, "a", p, 0, 1, 1, Instant.now(), style);
    }
}
