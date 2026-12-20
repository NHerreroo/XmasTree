package com.classroom.christmastree.controller;

import com.classroom.christmastree.dto.MessageResponse;
import com.classroom.christmastree.service.OrnamentService;
import com.classroom.christmastree.service.TeacherAuthService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Operaciones del profesor, protegidas con la contraseña enviada en la cabecera
 * {@value #PASSWORD_HEADER}.
 */
@RestController
@RequestMapping(path = "/api/admin", produces = MediaType.APPLICATION_JSON_VALUE)
public class AdminController {

    public static final String PASSWORD_HEADER = "X-Teacher-Password";

    private final TeacherAuthService auth;
    private final OrnamentService ornaments;

    public AdminController(TeacherAuthService auth, OrnamentService ornaments) {
        this.auth = auth;
        this.ornaments = ornaments;
    }

    /** Comprueba la contraseña (para desbloquear el panel del profesor). */
    @PostMapping("/login")
    public MessageResponse login(@RequestHeader(PASSWORD_HEADER) String password, HttpServletRequest request) {
        auth.verify(password, request.getRemoteAddr());
        return new MessageResponse("Panel del profesor desbloqueado.");
    }

    /** Vacía el árbol. */
    @PostMapping("/reset")
    public MessageResponse reset(@RequestHeader(PASSWORD_HEADER) String password, HttpServletRequest request) {
        auth.verify(password, request.getRemoteAddr());
        int removed = ornaments.reset();
        return new MessageResponse("Árbol vaciado: se han retirado " + removed + " adornos.");
    }
}
