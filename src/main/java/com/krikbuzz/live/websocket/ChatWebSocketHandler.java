package com.krikbuzz.live.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Component
public class ChatWebSocketHandler extends TextWebSocketHandler {
    private final ObjectMapper objectMapper;
    private final Map<String, Set<WebSocketSession>> chatSessions = new ConcurrentHashMap<>();
    private final Map<String, String> sessionMatch = new ConcurrentHashMap<>();

    public ChatWebSocketHandler(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Map<String, String> params = UriComponentsBuilder.fromUri(session.getUri()).build().getQueryParams().toSingleValueMap();
        String matchId = params.getOrDefault("matchId", "demo");
        sessionMatch.put(session.getId(), matchId);
        chatSessions.computeIfAbsent(matchId, k -> new CopyOnWriteArraySet<>()).add(session);
        send(session, new WebSocketMessage("CHAT_CONNECTED", matchId, Map.of("connected", true)));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        // Chat submissions go through REST POST /api/matches/{id}/chat for JWT + rate limit + AI moderation.
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> body = objectMapper.readValue(message.getPayload(), Map.class);
            if ("ping".equalsIgnoreCase(String.valueOf(body.getOrDefault("action", "")))) {
                send(session, new WebSocketMessage("PONG", sessionMatch.getOrDefault(session.getId(), "demo"), Map.of("ok", true)));
            }
        } catch (Exception ignored) {}
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String matchId = sessionMatch.remove(session.getId());
        if (matchId != null) {
            Set<WebSocketSession> set = chatSessions.get(matchId);
            if (set != null) set.remove(session);
        }
    }

    public void broadcastChat(String matchId, Object messagePayload) {
        Set<WebSocketSession> sessions = chatSessions.getOrDefault(matchId, Collections.emptySet());
        WebSocketMessage msg = new WebSocketMessage("CHAT_MESSAGE", matchId, messagePayload);
        for (WebSocketSession s : sessions) {
            send(s, msg);
        }
    }

    public void broadcastModerationAction(String matchId, Object payload) {
        Set<WebSocketSession> sessions = chatSessions.getOrDefault(matchId, Collections.emptySet());
        WebSocketMessage msg = new WebSocketMessage("CHAT_DELETED", matchId, payload);
        for (WebSocketSession s : sessions) {
            send(s, msg);
        }
    }

    public int getActiveConnections() {
        return sessionMatch.size();
    }

    private void send(WebSocketSession session, WebSocketMessage msg) {
        if (!session.isOpen()) return;
        try {
            synchronized (session) {
                session.sendMessage(new TextMessage(objectMapper.writeValueAsString(msg)));
            }
        } catch (IOException ignored) {}
    }
}

