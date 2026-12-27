package com.krikbuzz.live.websocket;

import java.time.Instant;

public class WebSocketMessage {
    private String type;
    private String matchId;
    private Object payload;
    private Instant timestamp;

    public WebSocketMessage() {
        this.timestamp = Instant.now();
    }

    public WebSocketMessage(String type, String matchId, Object payload) {
        this.type = type;
        this.matchId = matchId;
        this.payload = payload;
        this.timestamp = Instant.now();
    }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getMatchId() { return matchId; }
    public void setMatchId(String matchId) { this.matchId = matchId; }
    public Object getPayload() { return payload; }
    public void setPayload(Object payload) { this.payload = payload; }
    public Instant getTimestamp() { return timestamp; }
    public void setTimestamp(Instant timestamp) { this.timestamp = timestamp; }
}

