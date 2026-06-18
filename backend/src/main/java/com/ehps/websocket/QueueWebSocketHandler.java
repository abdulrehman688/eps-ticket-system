package com.ehps.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * QueueWebSocketHandler - Manages WebSocket sessions and broadcasts real-time
 * scheduling events to all connected clients.
 *
 * Broadcast event types:
 *  - QUEUE_UPDATE      : queue contents / order changed
 *  - TICKET_PROCESSED  : a ticket was dequeued and resolved
 *  - PRIORITY_UPDATED  : priority scores were recalculated
 *  - DASHBOARD_REFRESH : metrics changed, dashboard should refresh
 */
@Component
public class QueueWebSocketHandler extends TextWebSocketHandler {

    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.put(session.getId(), session);
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session.getId());
    }

    /**
     * Broadcasts an event of the given type with the given payload to all
     * connected WebSocket clients.
     */
    public void broadcast(String eventType, Object payload) {
        try {
            Map<String, Object> message = Map.of(
                    "type", eventType,
                    "timestamp", System.currentTimeMillis(),
                    "data", payload
            );
            String json = objectMapper.writeValueAsString(message);
            TextMessage textMessage = new TextMessage(json);

            for (WebSocketSession session : sessions.values()) {
                if (session.isOpen()) {
                    try {
                        session.sendMessage(textMessage);
                    } catch (IOException e) {
                        // Ignore broken sessions - they'll be cleaned up on disconnect
                    }
                }
            }
        } catch (Exception e) {
            // Log and continue - broadcasting failures shouldn't break core logic
            System.err.println("WebSocket broadcast failed: " + e.getMessage());
        }
    }
}
