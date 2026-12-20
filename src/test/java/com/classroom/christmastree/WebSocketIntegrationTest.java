package com.classroom.christmastree;

import com.classroom.christmastree.service.OrnamentService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.converter.MappingJackson2MessageConverter;
import org.springframework.messaging.simp.stomp.StompFrameHandler;
import org.springframework.messaging.simp.stomp.StompHeaders;
import org.springframework.messaging.simp.stomp.StompSession;
import org.springframework.messaging.simp.stomp.StompSessionHandlerAdapter;
import org.springframework.web.socket.client.standard.StandardWebSocketClient;
import org.springframework.web.socket.messaging.WebSocketStompClient;

import java.lang.reflect.Type;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Prueba de extremo a extremo: un cliente STOMP real se suscribe a /topic/ornaments
 * y recibe el adorno que otro alumno envía por la API REST.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = "classroom.teacher-password=secreto-ws")
class WebSocketIntegrationTest {

    @LocalServerPort
    int port;

    @Autowired
    TestRestTemplate rest;

    @Autowired
    OrnamentService service;

    private WebSocketStompClient stompClient;

    @BeforeEach
    void setUp() {
        service.reset();
        stompClient = new WebSocketStompClient(new StandardWebSocketClient());
        stompClient.setMessageConverter(new MappingJackson2MessageConverter());
    }

    @AfterEach
    void tearDown() {
        stompClient.stop();
    }

    private StompSession connect() throws Exception {
        return stompClient.connectAsync("ws://localhost:" + port + "/ws", new StompSessionHandlerAdapter() {
        }).get(5, TimeUnit.SECONDS);
    }

    private BlockingQueue<Map<String, Object>> subscribe(StompSession session) throws InterruptedException {
        BlockingQueue<Map<String, Object>> events = new LinkedBlockingQueue<>();
        session.subscribe("/topic/ornaments", new StompFrameHandler() {
            @Override
            public Type getPayloadType(StompHeaders headers) {
                return Map.class;
            }

            @Override
            @SuppressWarnings("unchecked")
            public void handleFrame(StompHeaders headers, Object payload) {
                events.add((Map<String, Object>) payload);
            }
        });
        Thread.sleep(300); // deja que la suscripción se registre en el broker
        return events;
    }

    /** Siguiente evento que modifica el árbol (ignora los avisos de conexiones). */
    private static Map<String, Object> nextTreeEvent(BlockingQueue<Map<String, Object>> events) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < deadline) {
            Map<String, Object> event = events.poll(deadline - System.currentTimeMillis(), TimeUnit.MILLISECONDS);
            if (event != null && !"CONEXIONES".equals(event.get("evento"))) {
                return event;
            }
        }
        return null;
    }

    @Test
    @SuppressWarnings("unchecked")
    void ornamentPostedByRestIsBroadcastToSubscribers() throws Exception {
        StompSession treeScreen = connect();
        BlockingQueue<Map<String, Object>> events = subscribe(treeScreen);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        ResponseEntity<String> response = rest.postForEntity("/api/ornaments", new HttpEntity<>("""
                {"alumno":"Laura","adorno":{"nombre":"Estrella","tipo":"estrella","color":"#ffd700","mensaje":"Bon Nadal!","tamano":44}}""",
                headers), String.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED);

        Map<String, Object> event = nextTreeEvent(events);
        assertThat(event).isNotNull();
        assertThat(event.get("evento")).isEqualTo("ADORNO_ANADIDO");
        assertThat(event.get("total")).isEqualTo(1);
        assertThat(event.get("ultimoAlumno")).isEqualTo("Laura");
        Map<String, Object> ornament = (Map<String, Object>) event.get("adorno");
        assertThat(ornament.get("nombre")).isEqualTo("Estrella");
        assertThat(ornament.get("mensaje")).isEqualTo("Bon Nadal!");

        // El reinicio del profesor también llega a todos
        HttpHeaders admin = new HttpHeaders();
        admin.set("X-Teacher-Password", "secreto-ws");
        assertThat(rest.postForEntity("/api/admin/reset", new HttpEntity<>(admin), String.class).getStatusCode())
                .isEqualTo(HttpStatus.OK);
        Map<String, Object> reset = nextTreeEvent(events);
        assertThat(reset).isNotNull();
        assertThat(reset.get("evento")).isEqualTo("ARBOL_REINICIADO");
        assertThat(reset.get("total")).isEqualTo(0);

        treeScreen.disconnect();
    }

    @Test
    void clientsCannotPublishDirectlyToTheTopic() throws Exception {
        StompSession observer = connect();
        BlockingQueue<Map<String, Object>> events = subscribe(observer);

        StompSession attacker = connect();
        attacker.send("/topic/ornaments", Map.of("evento", "ADORNO_ANADIDO", "revision", 999));

        assertThat(nextTreeEvent(events)).as("el mensaje falso no debe llegar a nadie").isNull();
        observer.disconnect();
    }
}
