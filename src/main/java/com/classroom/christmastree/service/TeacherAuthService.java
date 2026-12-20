package com.classroom.christmastree.service;

import com.classroom.christmastree.config.ClassroomProperties;
import com.classroom.christmastree.exception.ApiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Autenticación sencilla del profesor para las operaciones de administración.
 * <ul>
 *   <li>La contraseña viene de la configuración (variable de entorno TEACHER_PASSWORD).
 *       Si no se define, se genera una aleatoria en cada arranque y se muestra en la consola:
 *       nunca está escrita en el código.</li>
 *   <li>Se compara en tiempo constante (sobre su hash SHA-256).</li>
 *   <li>Tras varios intentos fallidos desde el mismo equipo, se bloquea temporalmente.</li>
 * </ul>
 */
@Service
public class TeacherAuthService {

    private static final Logger log = LoggerFactory.getLogger(TeacherAuthService.class);
    private static final String[] WORDS = {"abeto", "reno", "turron", "nieve", "estrella", "campana", "polvoron", "trineo"};

    private record Attempts(int failures, Instant lockedUntil) {
    }

    private final byte[] passwordHash;
    private final int maxAttempts;
    private final Duration lockout;
    private final Clock clock;
    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

    @Autowired
    public TeacherAuthService(ClassroomProperties properties) {
        this(properties, Clock.systemUTC());
    }

    TeacherAuthService(ClassroomProperties properties, Clock clock) {
        String password = properties.teacherPassword();
        if (password == null || password.isBlank()) {
            password = generatePassword();
            log.warn("""

                    ==================================================================
                      No se ha definido TEACHER_PASSWORD.
                      Contraseña del profesor para esta sesión:   {}
                      (Defínela con la variable de entorno TEACHER_PASSWORD para fijarla.)
                    ==================================================================""", password);
        } else {
            log.info("Contraseña del profesor cargada desde la configuración.");
        }
        this.passwordHash = sha256(password.strip());
        this.maxAttempts = properties.maxLoginAttempts();
        this.lockout = Duration.ofSeconds(properties.lockoutSeconds());
        this.clock = clock;
    }

    /**
     * Comprueba la contraseña del profesor.
     *
     * @param candidate contraseña recibida
     * @param clientKey identificador del equipo que lo intenta (su IP)
     * @throws ApiException 401 si es incorrecta, 429 si el equipo está bloqueado
     */
    public void verify(String candidate, String clientKey) {
        Instant now = clock.instant();
        Attempts current = attempts.get(clientKey);
        if (current != null && current.lockedUntil() != null && now.isBefore(current.lockedUntil())) {
            long seconds = Math.max(1, Duration.between(now, current.lockedUntil()).toSeconds());
            throw ApiException.tooManyAttempts(seconds);
        }

        boolean ok = candidate != null && MessageDigest.isEqual(passwordHash, sha256(candidate.strip()));
        if (ok) {
            attempts.remove(clientKey);
            return;
        }

        Attempts updated = attempts.compute(clientKey, (key, previous) -> {
            int failures = (previous == null || previous.lockedUntil() != null) ? 1 : previous.failures() + 1;
            return failures >= maxAttempts ? new Attempts(failures, now.plus(lockout)) : new Attempts(failures, null);
        });
        log.warn("Intento fallido de contraseña del profesor desde {} ({} fallos)", clientKey, updated.failures());
        if (updated.lockedUntil() != null) {
            throw ApiException.tooManyAttempts(lockout.toSeconds());
        }
        throw ApiException.wrongPassword();
    }

    private static String generatePassword() {
        SecureRandom random = new SecureRandom();
        return WORDS[random.nextInt(WORDS.length)] + "-" + (1000 + random.nextInt(9000));
    }

    private static byte[] sha256(String value) {
        try {
            return MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 no disponible", e);
        }
    }
}
