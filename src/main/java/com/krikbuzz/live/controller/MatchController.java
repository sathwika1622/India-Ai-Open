package com.krikbuzz.live.controller;

import com.krikbuzz.live.dto.BallResponse;
import com.krikbuzz.live.service.AiCommentaryService;
import com.krikbuzz.live.service.MatchService;
import com.krikbuzz.live.simulator.BallSimulatorService;
import com.krikbuzz.live.websocket.ChatWebSocketHandler;
import com.krikbuzz.live.websocket.LiveMatchWebSocketHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
public class MatchController {
    private final MatchService matchService;
    private final BallSimulatorService simulatorService;
    private final AiCommentaryService aiCommentaryService;
    private final LiveMatchWebSocketHandler liveMatchWs;
    private final ChatWebSocketHandler chatWs;

    public MatchController(
            MatchService matchService,
            BallSimulatorService simulatorService,
            AiCommentaryService aiCommentaryService,
            LiveMatchWebSocketHandler liveMatchWs,
            ChatWebSocketHandler chatWs) {
        this.matchService = matchService;
        this.simulatorService = simulatorService;
        this.aiCommentaryService = aiCommentaryService;
        this.liveMatchWs = liveMatchWs;
        this.chatWs = chatWs;
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("status", "ok");
        body.put("service", "KrikbuzzLive");
        body.put("database", "mysql");
        body.put("geminiConfigured", aiCommentaryService.isGeminiConfigured());
        body.put("liveMatchSockets", liveMatchWs.getActiveConnections());
        body.put("chatSockets", chatWs.getActiveConnections());
        body.put("timestamp", Instant.now().toString());
        return ResponseEntity.ok(body);
    }

    @GetMapping("/matches")
    public ResponseEntity<Map<String, Object>> listMatches() {
        List<Map<String, Object>> matches = matchService.listMatchesWithSummaries();
        return ResponseEntity.ok(Map.of("matches", matches, "count", matches.size()));
    }

    @GetMapping("/matches/{id}")
    public ResponseEntity<Map<String, Object>> getMatch(@PathVariable String id) {
        return ResponseEntity.ok(matchService.getMatchDetails(id));
    }

    @PostMapping("/matches/{id}/simulate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> simulate(
            @PathVariable String id,
            @RequestBody(required = false) Map<String, Object> payload) {
        matchService.getMatchOrThrow(id);

        if (payload != null && payload.containsKey("running")) {
            boolean running = Boolean.parseBoolean(String.valueOf(payload.get("running")));
            simulatorService.setRunning(id, running);
            return ResponseEntity.ok(Map.of("matchId", id, "running", running));
        }

        BallResponse ball = simulatorService.simulateNextBall(id);
        Map<String, Object> details = matchService.getMatchDetails(id);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("matchId", id);
        response.put("ball", ball);
        response.put("activeInnings", details.get("activeInnings"));
        return ResponseEntity.ok(response);
    }
}
