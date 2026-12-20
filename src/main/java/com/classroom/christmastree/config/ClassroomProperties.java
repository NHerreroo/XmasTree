package com.classroom.christmastree.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

/**
 * Configuración del aula (prefijo {@code classroom} en application.properties).
 *
 * @param teacherPassword         contraseña del profesor. Se lee de la variable de entorno
 *                                TEACHER_PASSWORD; si está vacía se genera una aleatoria al arrancar
 *                                y se muestra en la consola.
 * @param maxOrnaments            adornos máximos en el árbol
 * @param maxOrnamentsPerStudent  adornos máximos por alumno
 * @param maxRequestBytes         tamaño máximo del cuerpo de una petición a la API
 * @param maxLoginAttempts        intentos fallidos de contraseña antes de bloquear temporalmente
 * @param lockoutSeconds          duración del bloqueo tras demasiados intentos fallidos
 */
@Validated
@ConfigurationProperties(prefix = "classroom")
public record ClassroomProperties(
        String teacherPassword,
        @DefaultValue("5000") @Min(1) int maxOrnaments,
        @DefaultValue("5") @Min(1) int maxOrnamentsPerStudent,
        @DefaultValue("8192") @Min(512) int maxRequestBytes,
        @DefaultValue("5") @Min(1) int maxLoginAttempts,
        @DefaultValue("60") @Min(1) int lockoutSeconds) {
}
