package com.classroom.christmastree.service;

import com.classroom.christmastree.config.ClassroomProperties;
import com.classroom.christmastree.dto.OrnamentRequest;
import com.classroom.christmastree.dto.OrnamentResponse;
import com.classroom.christmastree.dto.SubmissionRequest;
import com.classroom.christmastree.dto.TreeStateResponse;
import com.classroom.christmastree.model.TreeGeometry;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

/** Con muchísimos adornos el árbol encoge la escala para que ninguno tape a otro. */
class OrnamentServiceScaleTest {

    private final OrnamentService service = new OrnamentService(
            new PlacementService(TreeGeometry.DEFAULT, new Random(7)),
            mock(TreeEventPublisher.class),
            mock(ConnectionTracker.class),
            new ClassroomProperties("turron", 5000, 5, 8192, 5, 60));

    @Test
    void manyOrnamentsShrinkInsteadOfOverlapping() {
        String[] types = {"bola", "estrella", "regalo", "campana", "copo", "corazon", "marco"};
        for (int i = 0; i < 600; i++) {
            OrnamentRequest ornament = new OrnamentRequest(
                    "Adorno " + i, types[i % types.length], "#c0392b", 30 + (i * 7) % 41,
                    null, null, null, null, null, null, null, null, null, null, null, null, null, null);
            service.add(new SubmissionRequest("Alumno " + i, ornament, null));
        }

        TreeStateResponse state = service.state();
        assertThat(state.total()).isEqualTo(600);
        assertThat(state.escala()).isLessThan(1.0).isGreaterThan(0.08);

        List<OrnamentResponse> all = state.adornos();
        double scale = state.escala();
        for (int i = 0; i < all.size(); i++) {
            for (int j = i + 1; j < all.size(); j++) {
                OrnamentResponse a = all.get(i);
                OrnamentResponse b = all.get(j);
                double distance = Math.hypot(a.x() - b.x(), a.y() - b.y());
                assertThat(distance)
                        .as("adornos %d y %d no se tapan", i, j)
                        .isGreaterThanOrEqualTo((a.tamano() + b.tamano()) / 2.0 * scale);
            }
        }
    }

    @Test
    void resetRestoresTheOriginalSize() {
        for (int i = 0; i < 200; i++) {
            OrnamentRequest ornament = new OrnamentRequest("Bola " + i, "bola", "#2e86de", 70,
                    null, null, null, null, null, null, null, null, null, null, null, null, null, null);
            service.add(new SubmissionRequest("Alumno " + i, ornament, null));
        }
        assertThat(service.scale()).isLessThan(1.0);
        service.reset();
        assertThat(service.scale()).isEqualTo(1.0);
    }
}
