package com.example.dispatch.Handler;

import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class DispatchWebSocketHandler extends TextWebSocketHandler {

    // Maps to track active connections
    private final Map<String, WebSocketSession> riderSessions = new ConcurrentHashMap<>();
    private final Map<String, WebSocketSession> driverSessions = new ConcurrentHashMap<>();

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        String path = session.getUri().getPath();
        System.out.println("[WEBSOCKET] Connection attempt on path: " + path);

        // Path formats: /ws/rider/{riderId} or /ws/driver/{driverId}
        String[] parts = path.split("/");
        if (parts.length >= 4) {
            String role = parts[2].toLowerCase();
            String userId = parts[3];

            if ("rider".equals(role)) {
                riderSessions.put(userId, session);
                System.out.println("[WEBSOCKET] Rider " + userId + " connected. Session count: " + riderSessions.size());
                session.sendMessage(new TextMessage("{\"type\":\"CONNECT_ACK\",\"role\":\"rider\",\"userId\":\"" + userId + "\"}"));
            } else if ("driver".equals(role)) {
                driverSessions.put(userId, session);
                System.out.println("[WEBSOCKET] Driver " + userId + " connected. Session count: " + driverSessions.size());
                session.sendMessage(new TextMessage("{\"type\":\"CONNECT_ACK\",\"role\":\"driver\",\"userId\":\"" + userId + "\"}"));
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        String path = session.getUri().getPath();
        String[] parts = path.split("/");
        if (parts.length >= 4) {
            String role = parts[2].toLowerCase();
            String userId = parts[3];

            if ("rider".equals(role)) {
                riderSessions.remove(userId);
                System.out.println("[WEBSOCKET] Rider " + userId + " disconnected. Session count: " + riderSessions.size());
            } else if ("driver".equals(role)) {
                driverSessions.remove(userId);
                System.out.println("[WEBSOCKET] Driver " + userId + " disconnected. Session count: " + driverSessions.size());
            }
        }
    }

    public boolean sendMessageToRider(String riderId, String message) {
        WebSocketSession session = riderSessions.get(riderId);
        return sendMessage(session, message, "Rider", riderId);
    }

    public boolean sendMessageToDriver(String driverId, String message) {
        WebSocketSession session = driverSessions.get(driverId);
        return sendMessage(session, message, "Driver", driverId);
    }

    private boolean sendMessage(WebSocketSession session, String message, String role, String id) {
        if (session != null && session.isOpen()) {
            try {
                session.sendMessage(new TextMessage(message));
                System.out.println("[WEBSOCKET] Pushed update to " + role + " " + id + ": " + message);
                return true;
            } catch (IOException e) {
                System.err.println("[WEBSOCKET] Error sending message to " + role + " " + id + ": " + e.getMessage());
            }
        } else {
            System.out.println("[WEBSOCKET] Session offline for " + role + " " + id);
        }
        return false;
    }
}
