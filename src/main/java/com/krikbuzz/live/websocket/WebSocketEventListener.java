package com.krikbuzz.live.websocket;

import org.springframework.stereotype.Component;

import java.util.concurrent.atomic.AtomicLong;

@Component
public class WebSocketEventListener {
    private final AtomicLong totalMessagesBroadcast = new AtomicLong(0);

    public void recordBroadcast() {
        totalMessagesBroadcast.incrementAndGet();
    }

    public long getTotalMessagesBroadcast() {
        return totalMessagesBroadcast.get();
    }
}

