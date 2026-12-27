package com.krikbuzz.live.controller;

import com.krikbuzz.live.dto.PredictionRequest;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.entity.Prediction;
import com.krikbuzz.live.security.CustomUserDetails;
import com.krikbuzz.live.service.MatchService;
import com.krikbuzz.live.service.PredictionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/matches/{id}/predictions")
public class PredictionController {
    private final PredictionService predictionService;
    private final MatchService matchService;

    public PredictionController(PredictionService predictionService, MatchService matchService) {
        this.predictionService = predictionService;
        this.matchService = matchService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getMyPredictions(
            @PathVariable String id,
            @AuthenticationPrincipal CustomUserDetails principal) {
        Match match = matchService.getMatchOrThrow(id);
        List<Prediction> predictions = predictionService.getUserPredictions(id, principal.getId());
        int minOpenOver = predictionService.getMinOpenOver(id, match.getCurrentInnings());

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("matchId", id);
        body.put("currentInnings", match.getCurrentInnings());
        body.put("totalOvers", match.getTotalOvers());
        body.put("minOpenOver", minOpenOver);
        body.put("buckets", PredictionService.VALID_BUCKETS);
        body.put("predictions", predictions);
        return ResponseEntity.ok(body);
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> submitPrediction(
            @PathVariable String id,
            @Valid @RequestBody PredictionRequest req,
            @AuthenticationPrincipal CustomUserDetails principal) {
        Prediction saved = predictionService.submitPrediction(id, principal.getUser(), req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(Map.of("prediction", saved, "message", "Prediction submitted successfully."));
    }
}
