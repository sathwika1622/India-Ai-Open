package com.krikbuzz.live.controller;

import com.krikbuzz.live.service.LeaderboardService;
import com.krikbuzz.live.service.MatchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches/{id}/leaderboard")
public class LeaderboardController {
    private final LeaderboardService leaderboardService;
    private final MatchService matchService;

    public LeaderboardController(LeaderboardService leaderboardService, MatchService matchService) {
        this.leaderboardService = leaderboardService;
        this.matchService = matchService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getLeaderboard(@PathVariable String id) {
        matchService.getMatchOrThrow(id);
        List<Map<String, Object>> rows = leaderboardService.getLeaderboard(id);
        return ResponseEntity.ok(Map.of("matchId", id, "leaderboard", rows, "count", rows.size()));
    }
}
