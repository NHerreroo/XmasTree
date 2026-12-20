package com.classroom.christmastree.controller;

import com.classroom.christmastree.dto.OrnamentRequest;
import com.classroom.christmastree.dto.SubmissionRequest;
import com.classroom.christmastree.dto.SubmissionResponse;
import com.classroom.christmastree.dto.TreeStateResponse;
import com.classroom.christmastree.dto.ValidationResponse;
import com.classroom.christmastree.service.OrnamentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * API de adornos.
 * <ul>
 *   <li>{@code GET  /api/ornaments}          estado completo del árbol</li>
 *   <li>{@code POST /api/ornaments}          colgar un adorno: {"alumno": "...", "adorno": {...}}</li>
 *   <li>{@code POST /api/ornaments/validate} validar solo el JSON del adorno, sin colgarlo</li>
 * </ul>
 */
@RestController
@RequestMapping(path = "/api/ornaments", produces = MediaType.APPLICATION_JSON_VALUE)
public class OrnamentController {

    private final OrnamentService service;

    public OrnamentController(OrnamentService service) {
        this.service = service;
    }

    @GetMapping
    public TreeStateResponse state() {
        return service.state();
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<SubmissionResponse> add(@Valid @RequestBody SubmissionRequest request) {
        OrnamentService.SubmissionResult result = service.add(request);
        String message = result.created()
                ? "¡Tu adorno «" + result.ornament().nombre() + "» ya está en el árbol!"
                : "Este envío ya se había recibido: tu adorno «" + result.ornament().nombre() + "» ya estaba en el árbol.";
        SubmissionResponse body = new SubmissionResponse(message, result.ornament(), !result.created(), result.total());
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK).body(body);
    }

    /** Valida el JSON del adorno tal cual lo ha escrito el alumno (sin envoltorio), sin colgarlo. */
    @PostMapping(path = "/validate", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ValidationResponse validate(@Valid @RequestBody OrnamentRequest ornament) {
        return new ValidationResponse(true, "¡El JSON es correcto! Tu adorno «" + ornament.nombre() + "» está listo para colgar.");
    }
}
