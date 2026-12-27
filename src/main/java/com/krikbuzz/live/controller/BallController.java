package com.krikbuzz.live.controller;

import com.krikbuzz.live.dto.BallResponse;
import com.krikbuzz.live.service.BallService;
import com.krikbuzz.live.service.MatchService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches/{id}/balls")
public class BallController {
    private final BallService ballService;
    private final MatchService matchService;

    public BallController(BallService ballService, MatchService matchService) {
        this.ballService = ballService;
        this.matchService = matchService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getBalls(
            @PathVariable String id,
            @RequestParam(name = "since", required = false) Integer since,
            @RequestParam(name = "limit", required = false) Integer limit) {
        matchService.getMatchOrThrow(id);
        List<BallResponse> balls;
        if (since != null) {
            balls = ballService.getBallsSince(id, Math.max(0, since));
        } else if (limit != null && limit > 0) {
            balls = ballService.getRecentBallsDesc(id, limit);
        } else {
            balls = ballService.getBallsSince(id, 0);
        }
        int lastSeq = balls.stream().mapToInt(BallResponse::getSequence).max().orElse(since != null ? since : 0);

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("matchId", id);
        body.put("since", since != null ? Math.max(0, since) : 0);
        body.put("lastSequence", lastSeq);
        body.put("count", balls.size());
        body.put("balls", balls);
        return ResponseEntity.ok(body);
    }
}
