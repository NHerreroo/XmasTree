package com.classroom.christmastree.controller;

import com.classroom.christmastree.config.JoinUrlResolver;
import com.classroom.christmastree.dto.ClientConfig;
import com.classroom.christmastree.service.OrnamentService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

/** Sirve las dos vistas Thymeleaf: participación de los alumnos y proyección del árbol. */
@Controller
public class WebController {

    private final OrnamentService ornaments;
    private final JoinUrlResolver joinUrlResolver;
    private final String clientConfigJson;

    public WebController(OrnamentService ornaments, JoinUrlResolver joinUrlResolver, ObjectMapper mapper)
            throws JsonProcessingException {
        this.ornaments = ornaments;
        this.joinUrlResolver = joinUrlResolver;
        this.clientConfigJson = mapper.writeValueAsString(ClientConfig.create());
    }

    /** Pantalla de los alumnos. */
    @GetMapping("/")
    public String participate(Model model) {
        addCommon(model);
        return "index";
    }

    /** Pantalla de proyección (profesor). */
    @GetMapping("/tree")
    public String tree(Model model, HttpServletRequest request) {
        addCommon(model);
        model.addAttribute("joinUrl", joinUrlResolver.resolve(request));
        return "tree";
    }

    private void addCommon(Model model) {
        model.addAttribute("config", ClientConfig.create());
        model.addAttribute("configJson", clientConfigJson);
        model.addAttribute("total", ornaments.count());
    }
}
