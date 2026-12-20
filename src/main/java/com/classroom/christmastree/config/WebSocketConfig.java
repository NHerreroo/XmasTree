package com.classroom.christmastree.config;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageDeliveryException;
import org.springframework.messaging.simp.config.ChannelRegistration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.messaging.simp.stomp.StompCommand;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.messaging.support.ChannelInterceptor;
import org.springframework.messaging.support.MessageHeaderAccessor;
import org.springframework.scheduling.TaskScheduler;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketTransportRegistration;

/**
 * WebSocket + STOMP.
 * <ul>
 *   <li>Endpoint: {@code /ws} (WebSocket nativo; solo mismo origen).</li>
 *   <li>Tópico: {@value #ORNAMENTS_TOPIC}, al que se suscriben el árbol y los alumnos.</li>
 *   <li>Los clientes solo pueden <b>escuchar</b>: los adornos se envían por la API REST, que valida.
 *       Si un cliente intentara publicar directamente en el tópico (para saltarse la validación),
 *       el interceptor lo rechaza.</li>
 *   <li>Heartbeats cada 10 s para detectar desconexiones (wifi del aula, portátil suspendido...).</li>
 * </ul>
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    public static final String ENDPOINT = "/ws";
    public static final String ORNAMENTS_TOPIC = "/topic/ornaments";
    private static final long HEARTBEAT_MS = 10_000;

    private final TaskScheduler brokerScheduler;

    public WebSocketConfig(@Lazy @Qualifier("messageBrokerTaskScheduler") TaskScheduler brokerScheduler) {
        this.brokerScheduler = brokerScheduler;
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        registry.addEndpoint(ENDPOINT);
    }

    @Override
    public void configureMessageBroker(MessageBrokerRegistry registry) {
        registry.enableSimpleBroker("/topic")
                .setHeartbeatValue(new long[]{HEARTBEAT_MS, HEARTBEAT_MS})
                .setTaskScheduler(brokerScheduler);
        registry.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void configureWebSocketTransport(WebSocketTransportRegistration registration) {
        registration.setMessageSizeLimit(8 * 1024)
                .setSendBufferSizeLimit(512 * 1024)
                .setSendTimeLimit(15_000);
    }

    @Override
    public void configureClientInboundChannel(ChannelRegistration registration) {
        registration.interceptors(new ReadOnlyClientInterceptor());
    }

    /** Solo permite conectarse, suscribirse a {@value #ORNAMENTS_TOPIC} y desconectarse. */
    static final class ReadOnlyClientInterceptor implements ChannelInterceptor {

        @Override
        public Message<?> preSend(Message<?> message, MessageChannel channel) {
            StompHeaderAccessor accessor = MessageHeaderAccessor.getAccessor(message, StompHeaderAccessor.class);
            if (accessor == null || accessor.getCommand() == null) {
                return message; // heartbeats y mensajes internos
            }
            StompCommand command = accessor.getCommand();
            if (command == StompCommand.SEND) {
                throw new MessageDeliveryException("Los clientes no pueden publicar mensajes. Usa POST /api/ornaments.");
            }
            if (command == StompCommand.SUBSCRIBE && !ORNAMENTS_TOPIC.equals(accessor.getDestination())) {
                throw new MessageDeliveryException("Solo se permite suscribirse a " + ORNAMENTS_TOPIC);
            }
            return message;
        }
    }
}
