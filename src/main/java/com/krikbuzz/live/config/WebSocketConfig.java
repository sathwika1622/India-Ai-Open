package com.krikbuzz.live.config;

import com.krikbuzz.live.websocket.ChatWebSocketHandler;
import com.krikbuzz.live.websocket.LiveMatchWebSocketHandler;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.socket.config.annotation.EnableWebSocket;
import org.springframework.web.socket.config.annotation.WebSocketConfigurer;
import org.springframework.web.socket.config.annotation.WebSocketHandlerRegistry;

@Configuration
@EnableWebSocket
public class WebSocketConfig implements WebSocketConfigurer {
    private final LiveMatchWebSocketHandler liveMatchHandler;
    private final ChatWebSocketHandler chatHandler;

    public WebSocketConfig(LiveMatchWebSocketHandler liveMatchHandler, ChatWebSocketHandler chatHandler) {
        this.liveMatchHandler = liveMatchHandler;
        this.chatHandler = chatHandler;
    }

    @Override
    public void registerWebSocketHandlers(WebSocketHandlerRegistry registry) {
        // Required contract: /ws?matchId=demo&since=0
        registry.addHandler(liveMatchHandler, "/ws").setAllowedOriginPatterns("*");
        // Backward-compatible aliases
        registry.addHandler(liveMatchHandler, "/ws/live-match").setAllowedOriginPatterns("*");
        registry.addHandler(chatHandler, "/ws/chat").setAllowedOriginPatterns("*");
    }
}

