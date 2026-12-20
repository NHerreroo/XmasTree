package com.classroom.christmastree.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.messaging.SessionConnectedEvent;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Lleva la cuenta de las pantallas conectadas por WebSocket.
 * Spring puede notificar la desconexión de una sesión más de una vez, por eso se usa un conjunto de ids.
 */
@Component
public class ConnectionTracker {

    private static final Logger log = LoggerFactory.getLogger(ConnectionTracker.class);

    /** Evento interno: ha cambiado el número de conexiones. */
    public record ConnectionsChanged(int count) {
    }

    private final Set<String> sessions = ConcurrentHashMap.newKeySet();
    private final ApplicationEventPublisher events;

    public ConnectionTracker(ApplicationEventPublisher events) {
        this.events = events;
    }

    public int count() {
        return sessions.size();
    }

    @EventListener
    public void onConnected(SessionConnectedEvent event) {
        String id = (String) event.getMessage().getHeaders().get("simpSessionId");
        if (id != null && sessions.add(id)) {
            log.debug("Pantalla conectada ({}). Total: {}", id, sessions.size());
            events.publishEvent(new ConnectionsChanged(sessions.size()));
        }
    }

    @EventListener
    public void onDisconnected(SessionDisconnectEvent event) {
        if (sessions.remove(event.getSessionId())) {
            log.debug("Pantalla desconectada ({}, {}). Total: {}",
                    event.getSessionId(), event.getCloseStatus(), sessions.size());
            events.publishEvent(new ConnectionsChanged(sessions.size()));
        }
    }
}
