package com.classroom.christmastree.exception;

import com.classroom.christmastree.config.RequestSizeLimitFilter;
import com.classroom.christmastree.dto.ErrorResponse;
import com.fasterxml.jackson.core.JsonLocation;
import com.fasterxml.jackson.core.JsonParseException;
import com.fasterxml.jackson.core.io.JsonEOFException;
import com.fasterxml.jackson.databind.JsonMappingException;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;
import com.fasterxml.jackson.databind.exc.UnrecognizedPropertyException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingRequestHeaderException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Gestión centralizada de errores de la API. Todos los errores se devuelven con el mismo
 * formato ({@link ErrorResponse}) y con mensajes pensados para que un alumno entienda qué ha fallado.
 */
@RestControllerAdvice(basePackages = "com.classroom.christmastree.controller")
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    /** Orden en que se muestran los errores por campo (igual que en el JSON de ejemplo). */
    private static final List<String> FIELD_ORDER = List.of(
            "alumno", "nombre", "tipo", "color", "tamano", "mensaje", "colorSecundario", "colorBorde", "patron",
            "forma", "foto", "emoji", "letras", "pegatinas", "brillo", "animacion", "rotacion", "opacidad",
            "posicion", "envioId");

    private static final Map<String, String> EXPECTED_TYPES = Map.of(
            "Integer", "un número entero (sin comillas), por ejemplo 40",
            "int", "un número entero (sin comillas), por ejemplo 40",
            "Double", "un número (sin comillas; los decimales con punto), por ejemplo 0.8",
            "Boolean", "true o false (sin comillas)",
            "List", "una lista entre corchetes, por ejemplo [\"⭐\", \"🎄\"]",
            "ArrayList", "una lista entre corchetes, por ejemplo [\"⭐\", \"🎄\"]",
            "String", "un texto entre comillas dobles",
            "OrnamentRequest", "un objeto JSON entre llaves { }",
            "SubmissionRequest", "un objeto JSON entre llaves { }");

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApi(ApiException ex) {
        return respond(ex.status(), ex.code(), ex.getMessage(), List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
        List<ErrorResponse.FieldError> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(fe -> new ErrorResponse.FieldError(simpleField(fe.getField()), fe.getDefaultMessage()))
                .distinct()
                .sorted(Comparator.comparing(fe -> order(fe.campo())))
                .toList();
        String summary = errors.size() == 1
                ? "El adorno tiene 1 error. Corrígelo y vuelve a intentarlo."
                : "El adorno tiene " + errors.size() + " errores. Corrígelos y vuelve a intentarlo.";
        return respond(HttpStatus.BAD_REQUEST, "VALIDACION", summary, errors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(HttpMessageNotReadableException ex) {
        Throwable cause = ex.getMostSpecificCause();

        if (findCause(ex, RequestSizeLimitFilter.PayloadTooLargeException.class) != null) {
            return respond(HttpStatus.PAYLOAD_TOO_LARGE, "PETICION_DEMASIADO_GRANDE",
                    findCause(ex, RequestSizeLimitFilter.PayloadTooLargeException.class).getMessage(), List.of());
        }
        if (cause instanceof UnrecognizedPropertyException upe) {
            return respond(HttpStatus.BAD_REQUEST, "PROPIEDAD_NO_PERMITIDA",
                    "La propiedad '" + upe.getPropertyName() + "' no está permitida.",
                    List.of(new ErrorResponse.FieldError(upe.getPropertyName(),
                            "Propiedades permitidas aquí: " + knownProperties(upe.getKnownPropertyIds()) + ".")));
        }
        if (cause instanceof JsonEOFException eof) {
            return respond(HttpStatus.BAD_REQUEST, "JSON_MAL_FORMADO",
                    "El JSON está incompleto" + location(eof.getLocation())
                            + ". ¿Falta cerrar una llave } o unas comillas?", List.of());
        }
        if (cause instanceof JsonParseException jpe) {
            return respond(HttpStatus.BAD_REQUEST, "JSON_MAL_FORMADO",
                    "El JSON está mal formado" + location(jpe.getLocation()) + ": " + explainParse(jpe), List.of());
        }
        if (cause instanceof MismatchedInputException mie) {
            return respond(HttpStatus.BAD_REQUEST, "TIPO_INCORRECTO", explainMismatch(mie), fieldErrorFor(mie));
        }
        if (cause instanceof JsonMappingException jme) {
            return respond(HttpStatus.BAD_REQUEST, "JSON_NO_VALIDO",
                    "El JSON no tiene la estructura esperada" + location(jme.getLocation()) + ".", List.of());
        }
        return respond(HttpStatus.BAD_REQUEST, "CUERPO_VACIO_O_ILEGIBLE",
                "No se ha recibido un JSON válido. Comprueba que has escrito el adorno.", List.of());
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMediaType(HttpMediaTypeNotSupportedException ex) {
        return respond(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "TIPO_DE_CONTENIDO",
                "Envía el adorno con la cabecera Content-Type: application/json.", List.of());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethod(HttpRequestMethodNotSupportedException ex) {
        return respond(HttpStatus.METHOD_NOT_ALLOWED, "METODO_NO_PERMITIDO",
                "Método HTTP no permitido: " + ex.getMethod() + ".", List.of());
    }

    @ExceptionHandler(MissingRequestHeaderException.class)
    public ResponseEntity<ErrorResponse> handleMissingHeader(MissingRequestHeaderException ex) {
        return respond(HttpStatus.UNAUTHORIZED, "CONTRASENA_REQUERIDA",
                "Esta operación requiere la contraseña del profesor.", List.of());
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception ex) {
        log.error("Error inesperado en la API", ex);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "ERROR_INTERNO",
                "Ha ocurrido un error inesperado en el servidor. Inténtalo de nuevo.", List.of());
    }

    // ------------------------------------------------------------------ utilidades

    private static ResponseEntity<ErrorResponse> respond(HttpStatus status, String code, String message,
                                                         List<ErrorResponse.FieldError> errors) {
        return ResponseEntity.status(status).body(ErrorResponse.of(status.value(), code, message, errors));
    }

    /** "adorno.color" → "color" para que el alumno reconozca el campo de su JSON. */
    private static String simpleField(String path) {
        String field = path.startsWith("adorno.") ? path.substring("adorno.".length()) : path;
        return field.equals("formaSoloEnMarco") ? "forma" : field.replace("<list element>", "").replace(".[", "[");
    }

    private static int order(String field) {
        String base = field.contains("[") ? field.substring(0, field.indexOf('[')) : field;
        int i = FIELD_ORDER.indexOf(base);
        return i < 0 ? 99 : i;
    }

    private static String location(JsonLocation loc) {
        if (loc == null || loc.getLineNr() < 1) {
            return "";
        }
        return " (línea " + loc.getLineNr() + ", columna " + loc.getColumnNr() + ")";
    }

    private static String explainParse(JsonParseException ex) {
        String original = ex.getOriginalMessage() == null ? "" : ex.getOriginalMessage();
        if (original.startsWith("Duplicate field")) {
            return "hay una propiedad repetida " + extractQuoted(original) + ".";
        }
        if (original.contains("was expecting double-quote to start field name")) {
            return "los nombres de las propiedades deben ir entre comillas dobles, por ejemplo \"color\" (¿o sobra una coma al final?).";
        }
        if (original.contains("Unexpected character ('''")) {
            return "en JSON los textos van entre comillas dobles (\"), no simples (').";
        }
        if (original.contains("was expecting comma")) {
            return "falta una coma entre dos propiedades.";
        }
        if (original.contains("was expecting a colon")) {
            return "falta el símbolo ':' entre el nombre de la propiedad y su valor.";
        }
        if (original.contains("Unrecognized token")) {
            return "hay un valor que no es válido; los textos deben ir entre comillas dobles " + extractQuoted(original) + ".";
        }
        if (original.contains("Unexpected close marker")) {
            return "hay un cierre } o ] que no corresponde.";
        }
        if (original.contains("Illegal unquoted character")) {
            return "hay un carácter no permitido dentro de un texto (por ejemplo un salto de línea).";
        }
        return "revisa comillas, comas y llaves.";
    }

    private static String explainMismatch(MismatchedInputException ex) {
        String field = fieldPath(ex);
        String original = ex.getOriginalMessage() == null ? "" : ex.getOriginalMessage();
        if (original.startsWith("Trailing token")) {
            return "Sobra contenido después del final del JSON: solo debe haber un objeto { ... }.";
        }
        if (original.contains("No content to map")) {
            return "No se ha recibido ningún JSON.";
        }
        String expected = ex.getTargetType() == null ? "otro tipo de valor"
                : EXPECTED_TYPES.getOrDefault(ex.getTargetType().getSimpleName(), "otro tipo de valor");
        if (field.isEmpty()) {
            return "El JSON debe ser " + expected + ".";
        }
        return "El campo '" + field + "' tiene un tipo de valor incorrecto: debe ser " + expected + ".";
    }

    private static List<ErrorResponse.FieldError> fieldErrorFor(MismatchedInputException ex) {
        String field = fieldPath(ex);
        if (field.isEmpty() || ex.getTargetType() == null) {
            return List.of();
        }
        String expected = EXPECTED_TYPES.getOrDefault(ex.getTargetType().getSimpleName(), "otro tipo de valor");
        return List.of(new ErrorResponse.FieldError(field, "Debe ser " + expected + "."));
    }

    private static String fieldPath(JsonMappingException ex) {
        String path = ex.getPath().stream()
                .map(ref -> ref.getFieldName() != null ? "." + ref.getFieldName() : "[" + ref.getIndex() + "]")
                .collect(Collectors.joining()).replaceFirst("^\\.", "");
        return simpleField(path);
    }

    private static String knownProperties(Collection<Object> ids) {
        if (ids == null || ids.isEmpty()) {
            return "(ninguna)";
        }
        return ids.stream().map(String::valueOf).map(id -> "'" + id + "'").collect(Collectors.joining(", "));
    }

    private static String extractQuoted(String text) {
        int start = text.indexOf('\'');
        int end = start >= 0 ? text.indexOf('\'', start + 1) : -1;
        if (start < 0 || end < 0) {
            return "";
        }
        String token = text.substring(start, end + 1);
        return token.length() > 30 ? "" : "(" + token + ")";
    }

    private static <T extends Throwable> T findCause(Throwable ex, Class<T> type) {
        Throwable current = ex;
        while (current != null) {
            if (type.isInstance(current)) {
                return type.cast(current);
            }
            current = current.getCause();
        }
        return null;
    }
}
