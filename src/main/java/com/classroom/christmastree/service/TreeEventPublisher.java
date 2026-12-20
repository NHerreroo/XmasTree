package com.classroom.christmastree.service;

import com.classroom.christmastree.config.WebSocketConfig;
import com.classroom.christmastree.dto.TreeEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.messaging.MessagingException;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

/** Publica los cambios del árbol en el tópico STOMP al que están suscritos todos los navegadores. */
@Component
public class TreeEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(TreeEventPublisher.class);

    private final SimpMessagingTemplate messaging;

    public TreeEventPublisher(SimpMessagingTemplate messaging) {
        this.messaging = messaging;
    }

    public void publish(TreeEvent event) {
        try {
            messaging.convertAndSend(WebSocketConfig.ORNAMENTS_TOPIC, event);
        } catch (MessagingException ex) {
            // Un fallo al notificar no debe deshacer el adorno: los clientes se resincronizan al reconectar.
            log.warn("No se pudo publicar el evento {}: {}", event.evento(), ex.getMessage());
        }
    }
}
