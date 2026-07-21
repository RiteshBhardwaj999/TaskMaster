package com.example.taskmaster.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.messaging.simp.config.MessageBrokerRegistry;
import org.springframework.web.socket.config.annotation.EnableWebSocketMessageBroker;
import org.springframework.web.socket.config.annotation.StompEndpointRegistry;
import org.springframework.web.socket.config.annotation.WebSocketMessageBrokerConfigurer;

/**
 * WebSocket configuration using STOMP protocol.
 *
 * How WebSocket + STOMP works:
 *
 * 1. Client connects to the STOMP endpoint: ws://localhost:8080/ws
 * 2. Client subscribes to a topic: /topic/user/{userId}/notifications
 * 3. When something happens (task assigned, comment added), the server
 *    sends a message to that topic via SimpMessagingTemplate
 * 4. All clients subscribed to that topic receive the message instantly
 *
 * Why STOMP over raw WebSocket?
 *   Raw WebSocket is like TCP — just bytes. STOMP adds structure:
 *   - SUBSCRIBE/UNSUBSCRIBE commands
 *   - Topic-based routing
 *   - Message headers
 *   This makes it much easier to build real-time features.
 *
 * enableSimpleBroker("/topic"):
 *   Creates an in-memory message broker. In production with multiple servers,
 *   you'd use an external broker like RabbitMQ or Redis Pub/Sub.
 *
 * setApplicationDestinationPrefixes("/app"):
 *   Messages sent by clients to /app/... are routed to @MessageMapping methods.
 *
 * withSockJS():
 *   Fallback for browsers that don't support WebSocket. SockJS emulates
 *   WebSocket using HTTP long-polling or other transports.
 */
@Configuration
@EnableWebSocketMessageBroker
public class WebSocketConfig implements WebSocketMessageBrokerConfigurer {

    @Override
    public void configureMessageBroker(MessageBrokerRegistry config) {
        // Enable a simple in-memory broker for topics
        config.enableSimpleBroker("/topic");
        // Prefix for messages FROM clients TO server
        config.setApplicationDestinationPrefixes("/app");
    }

    @Override
    public void registerStompEndpoints(StompEndpointRegistry registry) {
        // WebSocket endpoint that clients connect to
        registry.addEndpoint("/ws")
                .setAllowedOriginPatterns("*")  // Allow all origins (restrict in production)
                .withSockJS();  // Fallback for browsers without WebSocket support
    }
}
