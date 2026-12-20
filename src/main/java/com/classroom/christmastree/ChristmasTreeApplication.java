package com.classroom.christmastree;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Christmas Tree Classroom: árbol de Navidad colaborativo para el aula.
 * Los alumnos envían adornos en JSON y aparecen en tiempo real en la pantalla proyectada.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class ChristmasTreeApplication {

    public static void main(String[] args) {
        SpringApplication.run(ChristmasTreeApplication.class, args);
    }
}
