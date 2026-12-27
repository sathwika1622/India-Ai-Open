package com.krikbuzz.live.controller;

import com.krikbuzz.live.dto.ChatRequest;
import com.krikbuzz.live.entity.ChatMessage;
import com.krikbuzz.live.security.CustomUserDetails;
import com.krikbuzz.live.service.ChatService;
import com.krikbuzz.live.service.MatchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches/{id}/chat")
public class ChatController {
    private final ChatService chatService;
    private final MatchService matchService;

    public ChatController(ChatService chatService, MatchService matchService) {
        this.chatService = chatService;
        this.matchService = matchService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getMessages(@PathVariable String id) {
        matchService.getMatchOrThrow(id);
        List<ChatMessage> messages = chatService.getRecentMessages(id);
        return ResponseEntity.ok(Map.of("matchId", id, "messages", messages, "count", messages.size()));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> postMessage(
            @PathVariable String id,
            @Valid @RequestBody ChatRequest req,
            @AuthenticationPrincipal CustomUserDetails principal) {
        if (principal == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("error", "Authentication required to post chat messages."));
        }
        matchService.getMatchOrThrow(id);
        Map<String, Object> result = chatService.postMessage(id, principal.getUser(), req.getText());
        int status = (int) result.getOrDefault("status", 200);
        return ResponseEntity.status(status).body(result);
    }
}
