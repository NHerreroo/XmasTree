package com.classroom.christmastree.service;

import com.classroom.christmastree.config.ClassroomProperties;
import com.classroom.christmastree.dto.OrnamentRequest;
import com.classroom.christmastree.dto.OrnamentResponse;
import com.classroom.christmastree.dto.SubmissionRequest;
import com.classroom.christmastree.dto.TreeEvent;
import com.classroom.christmastree.dto.TreeStateResponse;
import com.classroom.christmastree.exception.ApiException;
import com.classroom.christmastree.model.Ornament;
import com.classroom.christmastree.model.OrnamentStyle;
import com.classroom.christmastree.model.OrnamentType;
import com.classroom.christmastree.model.Point;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * El árbol compartido, guardado en memoria.
 * <p>
 * Todas las operaciones que modifican el árbol están sincronizadas sobre un único cerrojo:
 * con unas decenas de alumnos es lo más simple y no supone ningún cuello de botella.
 * Cada cambio incrementa la {@code revision} del árbol, que los navegadores usan para
 * detectar si se han perdido algún evento y deben resincronizarse.
 */
@Service
public class OrnamentService {

    private static final Logger log = LoggerFactory.getLogger(OrnamentService.class);

    /** Resultado de colgar un adorno. {@code created=false} si era un reenvío del mismo envío. */
    public record SubmissionResult(OrnamentResponse ornament, boolean created, int total) {
    }

    /** Hueco mínimo (en unidades del lienzo) que debe quedar entre dos adornos. */
    static final double MIN_GAP = 2;
    /** Cuánto se encogen todos los adornos cada vez que uno nuevo no cabe. */
    static final double SHRINK_FACTOR = 0.92;
    /** Escala mínima: a partir de aquí los adornos ya no se encogen más (se permitiría algún solape). */
    static final double MIN_SCALE = 0.08;

    private final Object lock = new Object();
    private final List<Ornament> ornaments = new ArrayList<>();
    private final Map<String, Ornament> bySubmissionId = new HashMap<>();
    private final Set<String> designs = new HashSet<>();
    private final Map<String, Integer> perStudent = new HashMap<>();
    private String lastStudent;
    private long revision;
    /**
     * Escala de todos los adornos (1 = tamaño original). Baja cuando el árbol se llena, para que
     * siempre quepan más adornos sin taparse. Las posiciones no cambian: al encoger todos, los huecos crecen.
     */
    private double scale = 1.0;

    private final PlacementService placement;
    private final TreeEventPublisher publisher;
    private final ConnectionTracker connections;
    private final ClassroomProperties properties;
    private final Clock clock;

    @Autowired
    public OrnamentService(PlacementService placement, TreeEventPublisher publisher,
                           ConnectionTracker connections, ClassroomProperties properties) {
        this(placement, publisher, connections, properties, Clock.systemUTC());
    }

    OrnamentService(PlacementService placement, TreeEventPublisher publisher, ConnectionTracker connections,
                    ClassroomProperties properties, Clock clock) {
        this.placement = placement;
        this.publisher = publisher;
        this.connections = connections;
        this.properties = properties;
        this.clock = clock;
    }

    /**
     * Cuelga un adorno ya validado en el árbol y avisa a todos los clientes conectados.
     *
     * @throws ApiException si el adorno está repetido, el árbol está lleno o el alumno ha alcanzado su límite
     */
    public SubmissionResult add(SubmissionRequest request) {
        synchronized (lock) {
            // 1. Reenvío del mismo envío (doble clic, reintento): devolvemos el adorno ya creado.
            if (request.envioId() != null) {
                Ornament previous = bySubmissionId.get(request.envioId());
                if (previous != null) {
                    return new SubmissionResult(OrnamentResponse.from(previous), false, ornaments.size());
                }
            }

            OrnamentRequest data = request.adorno();
            String student = request.alumno();
            String studentKey = student.toLowerCase(Locale.ROOT);
            String color = normalizeColor(data.color());
            OrnamentType type = OrnamentType.fromCode(data.tipo())
                    .orElseThrow(() -> new IllegalArgumentException("Tipo no validado: " + data.tipo()));

            // 2. Reglas del aula. Dos adornos son "el mismo" si coinciden en todos sus campos.
            String design = studentKey + "|" + data.toString().toLowerCase(Locale.ROOT);
            if (designs.contains(design)) {
                throw ApiException.duplicateOrnament();
            }
            if (ornaments.size() >= properties.maxOrnaments()) {
                throw ApiException.treeFull(properties.maxOrnaments());
            }
            if (perStudent.getOrDefault(studentKey, 0) >= properties.maxOrnamentsPerStudent()) {
                throw ApiException.studentLimit(properties.maxOrnamentsPerStudent());
            }

            // 3. Colgar el adorno.
            OrnamentStyle style = styleOf(data, type);
            Point position = findRoom(data.tamano(), style.posicion());
            revision++;
            Ornament ornament = new Ornament(
                    UUID.randomUUID().toString(),
                    data.nombre(), type, color, data.mensaje(), data.tamano(), student,
                    position,
                    data.rotacion() == null ? 0 : data.rotacion(),
                    ornaments.size() + 1,
                    revision,
                    Instant.now(clock),
                    style);

            ornaments.add(ornament);
            designs.add(design);
            perStudent.merge(studentKey, 1, Integer::sum);
            if (request.envioId() != null) {
                bySubmissionId.put(request.envioId(), ornament);
            }
            lastStudent = student;

            OrnamentResponse response = OrnamentResponse.from(ornament);
            log.info("Adorno nº{} '{}' ({}) añadido por {}", ornament.numero(), ornament.nombre(), type.code(), student);

            // 4. Avisar a todos (dentro del cerrojo para que los eventos salgan en orden de revisión).
            publisher.publish(event(TreeEvent.Type.ADORNO_ANADIDO, response));
            return new SubmissionResult(response, true, ornaments.size());
        }
    }

    /** Vacía el árbol (operación del profesor) y avisa a todos los clientes. */
    public int reset() {
        synchronized (lock) {
            int removed = ornaments.size();
            ornaments.clear();
            bySubmissionId.clear();
            designs.clear();
            perStudent.clear();
            lastStudent = null;
            scale = 1.0;
            revision++;
            log.info("El profesor ha vaciado el árbol ({} adornos eliminados)", removed);
            publisher.publish(event(TreeEvent.Type.ARBOL_REINICIADO, null));
            return removed;
        }
    }

    /** Estado completo del árbol, para los clientes que se conectan o reconectan. */
    public TreeStateResponse state() {
        synchronized (lock) {
            return new TreeStateResponse(
                    revision,
                    ornaments.stream().map(OrnamentResponse::from).toList(),
                    ornaments.size(),
                    perStudent.size(),
                    lastStudent,
                    properties.maxOrnaments(),
                    connections.count(),
                    scale);
        }
    }

    public int count() {
        synchronized (lock) {
            return ornaments.size();
        }
    }

    @EventListener
    public void onConnectionsChanged(ConnectionTracker.ConnectionsChanged changed) {
        synchronized (lock) {
            publisher.publish(event(TreeEvent.Type.CONEXIONES, null));
        }
    }

    private TreeEvent event(TreeEvent.Type type, OrnamentResponse ornament) {
        return new TreeEvent(type, revision, ornament, ornaments.size(), perStudent.size(), lastStudent,
                connections.count(), scale);
    }

    /**
     * Busca sitio sin solapes para un adorno nuevo. Si no lo hay a la escala actual,
     * encoge todos los adornos un poco y vuelve a intentarlo.
     */
    private Point findRoom(int size, String zone) {
        while (true) {
            PlacementService.Spot spot = placement.findSpot(ornaments, size, zone, scale, MIN_GAP);
            if (spot.clearance() >= MIN_GAP || scale <= MIN_SCALE) {
                return spot.point();
            }
            scale = Math.max(MIN_SCALE, Math.round(scale * SHRINK_FACTOR * 1000) / 1000.0);
            log.info("El árbol está lleno: los adornos se encogen a escala {}", scale);
        }
    }

    /** Escala actual de los adornos (para pruebas). */
    double scale() {
        synchronized (lock) {
            return scale;
        }
    }

    /** Resuelve los campos opcionales a sus valores normalizados o por defecto. */
    private static OrnamentStyle styleOf(OrnamentRequest d, OrnamentType type) {
        return new OrnamentStyle(
                d.colorSecundario() == null ? null : normalizeColor(d.colorSecundario()),
                d.colorBorde() == null ? null : normalizeColor(d.colorBorde()),
                d.patron() == null ? "liso" : d.patron(),
                type == OrnamentType.MARCO ? (d.forma() == null ? "redonda" : d.forma()) : null,
                d.foto(),
                d.emoji(),
                d.letras(),
                d.pegatinas() == null ? List.of() : List.copyOf(d.pegatinas()),
                Boolean.TRUE.equals(d.brillo()),
                d.animacion() == null ? "ninguna" : d.animacion(),
                d.opacidad() == null ? 1.0 : Math.round(d.opacidad() * 100) / 100.0,
                d.posicion() == null ? "auto" : d.posicion());
    }

    /** "#F00" → "#ff0000". */
    static String normalizeColor(String color) {
        String hex = color.substring(1).toLowerCase(Locale.ROOT);
        if (hex.length() == 3) {
            hex = "" + hex.charAt(0) + hex.charAt(0) + hex.charAt(1) + hex.charAt(1) + hex.charAt(2) + hex.charAt(2);
        }
        return "#" + hex;
    }
}
