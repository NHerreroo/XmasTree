package com.classroom.christmastree.controller;

import com.classroom.christmastree.service.OrnamentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "classroom.teacher-password=secreto-de-prueba",
        "classroom.max-ornaments-per-student=3"
})
@AutoConfigureMockMvc
class OrnamentApiTest {

    private static final String VALID_ORNAMENT = """
            {
              "nombre": "Mi bola navideña",
              "tipo": "bola",
              "color": "#ff0000",
              "mensaje": "Bon Nadal!",
              "tamano": 40
            }""";

    @Autowired
    MockMvc mvc;

    @Autowired
    OrnamentService service;

    @BeforeEach
    void emptyTree() {
        service.reset();
    }

    private ResultActions submit(String student, String ornamentJson) throws Exception {
        return submit(student, ornamentJson, null);
    }

    private ResultActions submit(String student, String ornamentJson, String envioId) throws Exception {
        String body = "{\"alumno\":\"" + student + "\","
                + (envioId != null ? "\"envioId\":\"" + envioId + "\"," : "")
                + "\"adorno\":" + ornamentJson + "}";
        return mvc.perform(post("/api/ornaments").contentType(MediaType.APPLICATION_JSON).content(body));
    }

    // ------------------------------------------------------------------ casos correctos

    @Test
    void addsValidOrnamentAndReturnsItWithPosition() throws Exception {
        submit("Laura", VALID_ORNAMENT)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.adorno.nombre").value("Mi bola navideña"))
                .andExpect(jsonPath("$.adorno.alumno").value("Laura"))
                .andExpect(jsonPath("$.adorno.tipo").value("bola"))
                .andExpect(jsonPath("$.adorno.x").isNumber())
                .andExpect(jsonPath("$.adorno.y").isNumber())
                .andExpect(jsonPath("$.repetido").value(false))
                .andExpect(jsonPath("$.total").value(1));

        mvc.perform(get("/api/ornaments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.participantes").value(1))
                .andExpect(jsonPath("$.ultimoAlumno").value("Laura"))
                .andExpect(jsonPath("$.adornos", hasSize(1)));
    }

    @Test
    void normalizesShortHexColorAndTypeCase() throws Exception {
        submit("Pau", """
                {"nombre":"Estrella","tipo":"Estrella","color":"#FC0","tamano":30}""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.adorno.color").value("#ffcc00"))
                .andExpect(jsonPath("$.adorno.tipo").value("estrella"))
                .andExpect(jsonPath("$.adorno.mensaje").doesNotExist());
    }

    @Test
    void sameSubmissionIdDoesNotDuplicate() throws Exception {
        submit("Laura", VALID_ORNAMENT, "envio-12345678").andExpect(status().isCreated());
        submit("Laura", VALID_ORNAMENT, "envio-12345678")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.repetido").value(true))
                .andExpect(jsonPath("$.total").value(1));
    }

    @Test
    void identicalOrnamentFromSameStudentIsRejected() throws Exception {
        submit("Laura", VALID_ORNAMENT).andExpect(status().isCreated());
        submit("laura", VALID_ORNAMENT)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo").value("ADORNO_REPETIDO"));
        // Otro alumno sí puede enviar el mismo adorno
        submit("Marc", VALID_ORNAMENT).andExpect(status().isCreated());
    }

    @Test
    void limitsOrnamentsPerStudent() throws Exception {
        for (int size = 30; size < 33; size++) {
            submit("Laura", "{\"nombre\":\"Bola\",\"tipo\":\"bola\",\"color\":\"#ff0000\",\"tamano\":" + size + "}")
                    .andExpect(status().isCreated());
        }
        submit("Laura", "{\"nombre\":\"Bola\",\"tipo\":\"bola\",\"color\":\"#ff0000\",\"tamano\":50}")
                .andExpect(status().isTooManyRequests())
                .andExpect(jsonPath("$.codigo").value("LIMITE_POR_ALUMNO"));
    }

    // ------------------------------------------------------------------ validación

    @Test
    void reportsEveryInvalidField() throws Exception {
        submit("", """
                {"nombre":"","tipo":"reno","color":"rojo","mensaje":"%s","tamano":150}""".formatted("x".repeat(41)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("VALIDACION"))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("alumno")))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("nombre")))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("tipo")))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("color")))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("mensaje")))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("tamano")))
                .andExpect(jsonPath("$.errores[?(@.campo=='tipo')].mensaje",
                        hasItem(containsString("bola, estrella, regalo, campana, baston, copo, corazon"))));
    }

    @Test
    void sizeBelowMinimumIsRejected() throws Exception {
        submit("Laura", "{\"nombre\":\"Bola\",\"tipo\":\"bola\",\"color\":\"#ff0000\",\"tamano\":19}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("tamano"));
    }

    @Test
    void rejectsHtmlAndScripts() throws Exception {
        submit("Laura", """
                {"nombre":"<script>alert(1)</script>","tipo":"bola","color":"#ff0000","mensaje":"<b>hola</b>","tamano":40}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[*].campo", hasItem("nombre")))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("mensaje")));
        submit("<img src=x onerror=alert(1)>", VALID_ORNAMENT)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("alumno"));
    }

    @Test
    void colorCannotSmuggleCss() throws Exception {
        submit("Laura", "{\"nombre\":\"Bola\",\"tipo\":\"bola\",\"color\":\"#fff;background:url(x)\",\"tamano\":40}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("color"));
    }

    @Test
    void rejectsMalformedJsonWithLocation() throws Exception {
        mvc.perform(post("/api/ornaments/validate").contentType(MediaType.APPLICATION_JSON).content("""
                        {
                          "nombre": "Bola",
                          "tipo": "bola",
                          "color": "#ff0000",
                          "tamano": 40,
                        }"""))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("JSON_MAL_FORMADO"))
                .andExpect(jsonPath("$.mensaje").value(containsString("línea 6")));
    }

    @Test
    void rejectsSingleQuotes() throws Exception {
        mvc.perform(post("/api/ornaments/validate").contentType(MediaType.APPLICATION_JSON)
                        .content("{'nombre': 'Bola'}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("JSON_MAL_FORMADO"));
    }

    @Test
    void rejectsUnknownProperties() throws Exception {
        submit("Laura", """
                {"nombre":"Bola","tipo":"bola","color":"#ff0000","tamano":40,"purpurina":true}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("PROPIEDAD_NO_PERMITIDA"))
                .andExpect(jsonPath("$.mensaje").value(containsString("purpurina")));
    }

    @Test
    void rejectsDuplicatedProperties() throws Exception {
        mvc.perform(post("/api/ornaments/validate").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"A\",\"nombre\":\"B\",\"tipo\":\"bola\",\"color\":\"#ff0000\",\"tamano\":40}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("JSON_MAL_FORMADO"))
                .andExpect(jsonPath("$.mensaje").value(containsString("repetida")));
    }

    @Test
    void sizeMustBeAnIntegerNotText() throws Exception {
        submit("Laura", "{\"nombre\":\"Bola\",\"tipo\":\"bola\",\"color\":\"#ff0000\",\"tamano\":\"40\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("TIPO_INCORRECTO"))
                .andExpect(jsonPath("$.errores[0].campo").value("tamano"));
        submit("Laura", "{\"nombre\":\"Bola\",\"tipo\":\"bola\",\"color\":\"#ff0000\",\"tamano\":40.5}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo").value("TIPO_INCORRECTO"));
    }

    @Test
    void validateEndpointDoesNotAddOrnaments() throws Exception {
        mvc.perform(post("/api/ornaments/validate").contentType(MediaType.APPLICATION_JSON).content(VALID_ORNAMENT))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valido").value(true));
        mvc.perform(get("/api/ornaments")).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void rejectsTooLargeRequests() throws Exception {
        String huge = "{\"alumno\":\"" + "a".repeat(10_000) + "\"}";
        mvc.perform(post("/api/ornaments").contentType(MediaType.APPLICATION_JSON).content(huge))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.codigo").value("PETICION_DEMASIADO_GRANDE"));
    }

    @Test
    void rejectsWrongContentType() throws Exception {
        mvc.perform(post("/api/ornaments").contentType(MediaType.TEXT_PLAIN).content("hola"))
                .andExpect(status().isUnsupportedMediaType());
    }

    // ------------------------------------------------------------------ campos opcionales

    @Test
    void acceptsAllOptionalFields() throws Exception {
        submit("Laura", """
                {
                  "nombre": "Marco familiar", "tipo": "marco", "color": "#C62828", "tamano": 60,
                  "mensaje": "Mi familia", "colorSecundario": "#FFF", "colorBorde": "#f4c95d",
                  "patron": "Rayas", "forma": "corazon",
                  "foto": "https://upload.wikimedia.org/wikipedia/commons/a/a1/Christmas_tree.jpg",
                  "emoji": "👨‍👩‍👧", "letras": "2ºB", "pegatinas": ["⭐", "🎄", "🇪🇸"],
                  "brillo": true, "animacion": "girar", "rotacion": -15, "opacidad": 0.85, "posicion": "abajo"
                }""")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.adorno.tipo").value("marco"))
                .andExpect(jsonPath("$.adorno.colorSecundario").value("#ffffff"))
                .andExpect(jsonPath("$.adorno.patron").value("rayas"))
                .andExpect(jsonPath("$.adorno.forma").value("corazon"))
                .andExpect(jsonPath("$.adorno.foto").value(containsString("https://upload.wikimedia.org")))
                .andExpect(jsonPath("$.adorno.emoji").value("👨‍👩‍👧"))
                .andExpect(jsonPath("$.adorno.pegatinas", hasSize(3)))
                .andExpect(jsonPath("$.adorno.brillo").value(true))
                .andExpect(jsonPath("$.adorno.animacion").value("girar"))
                .andExpect(jsonPath("$.adorno.rotacion").value(-15.0))
                .andExpect(jsonPath("$.adorno.opacidad").value(0.85))
                .andExpect(jsonPath("$.adorno.y").value(org.hamcrest.Matchers.greaterThan(400.0)));
    }

    @Test
    void optionalFieldsHaveDefaults() throws Exception {
        submit("Laura", VALID_ORNAMENT)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.adorno.patron").value("liso"))
                .andExpect(jsonPath("$.adorno.animacion").value("ninguna"))
                .andExpect(jsonPath("$.adorno.brillo").value(false))
                .andExpect(jsonPath("$.adorno.opacidad").value(1.0))
                .andExpect(jsonPath("$.adorno.rotacion").value(0.0))
                .andExpect(jsonPath("$.adorno.pegatinas", hasSize(0)));
    }

    @Test
    void reportsInvalidOptionalFields() throws Exception {
        submit("Laura", """
                {
                  "nombre": "Bola", "tipo": "bola", "color": "#ff0000", "tamano": 40,
                  "colorSecundario": "blanco", "patron": "flores", "forma": "redonda",
                  "foto": "javascript:alert(1)", "emoji": "hola", "letras": "ABCD",
                  "pegatinas": ["⭐", "x", "🎄", "🎅"], "animacion": "volar",
                  "rotacion": 90, "opacidad": 0.1, "posicion": "lejos"
                }""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[*].campo", hasItem("colorSecundario")))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("patron")))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("forma")))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("foto")))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("emoji")))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("letras")))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("pegatinas")))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("pegatinas[1]")))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("animacion")))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("rotacion")))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("opacidad")))
                .andExpect(jsonPath("$.errores[*].campo", hasItem("posicion")))
                .andExpect(jsonPath("$.errores[?(@.campo=='patron')].mensaje",
                        hasItem(containsString("liso, rayas, puntos, cuadros, zigzag"))));
    }

    @Test
    void photoMustBeHttps() throws Exception {
        submit("Laura", """
                {"nombre":"Foto","tipo":"bola","color":"#ff0000","tamano":40,"foto":"http://ejemplo.com/a.jpg"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("foto"));
        submit("Laura", """
                {"nombre":"Foto","tipo":"bola","color":"#ff0000","tamano":40,"foto":"https://x.com/a.jpg\\" onload=\\"alert(1)"}""")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("foto"));
    }

    @Test
    void wrongTypesInNewFieldsAreExplained() throws Exception {
        submit("Laura", "{\"nombre\":\"B\",\"tipo\":\"bola\",\"color\":\"#ff0000\",\"tamano\":40,\"brillo\":\"si\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("brillo"))
                .andExpect(jsonPath("$.mensaje").value(containsString("true o false")));
        submit("Laura", "{\"nombre\":\"B\",\"tipo\":\"bola\",\"color\":\"#ff0000\",\"tamano\":40,\"pegatinas\":\"⭐\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores[0].campo").value("pegatinas"));
    }

    // ------------------------------------------------------------------ administración

    @Test
    void resetRequiresTeacherPassword() throws Exception {
        submit("Laura", VALID_ORNAMENT).andExpect(status().isCreated());

        mvc.perform(post("/api/admin/reset"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("CONTRASENA_REQUERIDA"));
        mvc.perform(post("/api/admin/reset").header("X-Teacher-Password", "incorrecta"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.codigo").value("CONTRASENA_INCORRECTA"));
        mvc.perform(get("/api/ornaments")).andExpect(jsonPath("$.total").value(1));

        mvc.perform(post("/api/admin/reset").header("X-Teacher-Password", "secreto-de-prueba"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.mensaje").value(containsString("1 adornos")));
        mvc.perform(get("/api/ornaments")).andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void resetIsNotAvailableWithGet() throws Exception {
        mvc.perform(get("/api/admin/reset")).andExpect(status().isMethodNotAllowed());
    }

    // ------------------------------------------------------------------ páginas

    @Test
    void pagesRenderWithSecurityHeaders() throws Exception {
        mvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Security-Policy", containsString("script-src 'self'")))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(containsString("¡Decora el árbol de Navidad de la clase!")));
        mvc.perform(get("/tree"))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.content()
                        .string(containsString("Vaciar el árbol")));
    }
}
