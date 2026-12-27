package com.krikbuzz.live.websocket;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.dto.BallResponse;
import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.repository.BallRepository;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;

@Component
public class LiveMatchWebSocketHandler extends TextWebSocketHandler {
    private final ObjectMapper objectMapper;
    private final BallRepository ballRepository;

    private final Map<String, Set<WebSocketSession>> matchSessions = new ConcurrentHashMap<>();
    private final Map<String, String> sessionMatch = new ConcurrentHashMap<>();
    private final Map<String, Integer> sessionLastSeq = new ConcurrentHashMap<>();

    public LiveMatchWebSocketHandler(ObjectMapper objectMapper, BallRepository ballRepository) {
        this.objectMapper = objectMapper;
        this.ballRepository = ballRepository;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        Map<String, String> params = UriComponentsBuilder.fromUri(session.getUri()).build().getQueryParams().toSingleValueMap();
        String matchId = params.getOrDefault("matchId", "demo");
        int since = 0;
        String sinceParam = params.containsKey("since") ? params.get("since") : params.get("lastSeq");
        if (sinceParam != null && !sinceParam.isBlank()) {
            try {
                since = Integer.parseInt(sinceParam.trim());
            } catch (NumberFormatException ignored) {}
        }

        sessionMatch.put(session.getId(), matchId);
        sessionLastSeq.put(session.getId(), Math.max(0, since));
        matchSessions.computeIfAbsent(matchId, k -> new CopyOnWriteArraySet<>()).add(session);

        // Replay any missed balls in order without duplicates before live updates
        List<Ball> missed = ballRepository.findByMatchIdAndSequenceGreaterThanOrderBySequenceAsc(matchId, Math.max(0, since));
        for (Ball b : missed) {
            sendBallIfNew(session, matchId, BallResponse.from(b));
        }

        send(session, new WebSocketMessage("SYNCED", matchId, Map.of(
                "replayedCount", missed.size(),
                "since", Math.max(0, since),
                "lastSeq", sessionLastSeq.getOrDefault(session.getId(), Math.max(0, since))
        )));
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> body = objectMapper.readValue(message.getPayload(), Map.class);
            String action = String.valueOf(body.getOrDefault("action", ""));
            if ("ping".equalsIgnoreCase(action)) {
                send(session, new WebSocketMessage("PONG", sessionMatch.getOrDefault(session.getId(), "demo"), Map.of("ok", true)));
            } else if ("sync".equalsIgnoreCase(action)) {
                String matchId = sessionMatch.getOrDefault(session.getId(), "demo");
                Object rawSince = body.containsKey("since") ? body.get("since") : body.get("lastSeq");
                int since = rawSince instanceof Number n ? n.intValue() : sessionLastSeq.getOrDefault(session.getId(), 0);
                List<Ball> missed = ballRepository.findByMatchIdAndSequenceGreaterThanOrderBySequenceAsc(matchId, Math.max(0, since));
                for (Ball b : missed) {
                    sendBallIfNew(session, matchId, BallResponse.from(b));
                }
            }
        } catch (Exception ignored) {}
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        String matchId = sessionMatch.remove(session.getId());
        sessionLastSeq.remove(session.getId());
        if (matchId != null) {
            Set<WebSocketSession> set = matchSessions.get(matchId);
            if (set != null) set.remove(session);
        }
    }

    public void broadcastBall(String matchId, BallResponse ball, Map<String, Object> summary) {
        Set<WebSocketSession> sessions = matchSessions.getOrDefault(matchId, Collections.emptySet());
        for (WebSocketSession s : sessions) {
            sendBallIfNew(s, matchId, ball);
            if (summary != null) {
                send(s, new WebSocketMessage("SCORE_UPDATE", matchId, summary));
            }
        }
    }

    public void broadcastEvent(String type, String matchId, Object payload) {
        Set<WebSocketSession> sessions = matchSessions.getOrDefault(matchId, Collections.emptySet());
        WebSocketMessage msg = new WebSocketMessage(type, matchId, payload);
        for (WebSocketSession s : sessions) {
            send(s, msg);
        }
    }

    public int getActiveConnections() {
        return sessionMatch.size();
    }

    private void sendBallIfNew(WebSocketSession session, String matchId, BallResponse ball) {
        int last = sessionLastSeq.getOrDefault(session.getId(), -1);
        if (ball.getSequence() <= last) return;
        sessionLastSeq.put(session.getId(), ball.getSequence());
        send(session, new WebSocketMessage("BALL_NEW", matchId, ball));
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

