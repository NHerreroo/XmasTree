package com.classroom.christmastree.service;

import com.classroom.christmastree.config.ClassroomProperties;
import com.classroom.christmastree.exception.ApiException;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TeacherAuthServiceTest {

    private static final class MutableClock extends Clock {
        Instant now = Instant.parse("2026-12-20T10:00:00Z");

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }

    private final MutableClock clock = new MutableClock();
    private final TeacherAuthService auth = new TeacherAuthService(
            new ClassroomProperties("turron", 200, 5, 4096, 3, 60), clock);

    @Test
    void acceptsCorrectPassword() {
        assertThatCode(() -> auth.verify("turron", "1.1.1.1")).doesNotThrowAnyException();
    }

    @Test
    void locksAfterTooManyFailuresAndUnlocksLater() {
        assertThatThrownBy(() -> auth.verify("a", "ip")).hasFieldOrPropertyWithValue("code", "CONTRASENA_INCORRECTA");
        assertThatThrownBy(() -> auth.verify("b", "ip")).isInstanceOf(ApiException.class);
        assertThatThrownBy(() -> auth.verify("c", "ip")).hasFieldOrPropertyWithValue("code", "DEMASIADOS_INTENTOS");
        // Bloqueado incluso con la contraseña correcta
        assertThatThrownBy(() -> auth.verify("turron", "ip")).hasFieldOrPropertyWithValue("code", "DEMASIADOS_INTENTOS");
        // Otro equipo no se ve afectado
        assertThatCode(() -> auth.verify("turron", "otra-ip")).doesNotThrowAnyException();

        clock.now = clock.now.plus(Duration.ofSeconds(61));
        assertThatCode(() -> auth.verify("turron", "ip")).doesNotThrowAnyException();
    }
}
