package com.krikbuzz.live.controller;

import com.krikbuzz.live.dto.AuthResponse;
import com.krikbuzz.live.entity.Prediction;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.repository.PredictionRepository;
import com.krikbuzz.live.security.CustomUserDetails;
import com.krikbuzz.live.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class UserController {
    private final UserService userService;
    private final PredictionRepository predictionRepository;

    public UserController(UserService userService, PredictionRepository predictionRepository) {
        this.userService = userService;
        this.predictionRepository = predictionRepository;
    }

    @GetMapping("/profile")
    public ResponseEntity<Map<String, Object>> getProfile(@AuthenticationPrincipal CustomUserDetails principal) {
        User user = userService.getById(principal.getId());
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("user", AuthResponse.UserView.from(user));
        body.put("stats", userService.getUserStats(user.getId()));
        return ResponseEntity.ok(body);
    }

    @PutMapping("/profile")
    public ResponseEntity<Map<String, Object>> updateProfile(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestBody Map<String, Object> payload) {
        String name = payload.containsKey("name") ? String.valueOf(payload.get("name")) : null;
        String favTeam = payload.containsKey("favoriteTeam") ? String.valueOf(payload.get("favoriteTeam")) : null;
        String bio = payload.containsKey("bio") ? String.valueOf(payload.get("bio")) : null;
        User updated = userService.updateProfile(principal.getId(), name, favTeam, bio);
        return ResponseEntity.ok(Map.of("user", AuthResponse.UserView.from(updated), "message", "Profile updated."));
    }

    @GetMapping("/predictions")
    public ResponseEntity<Map<String, Object>> getAllMyPredictions(@AuthenticationPrincipal CustomUserDetails principal) {
        List<Prediction> predictions = predictionRepository.findByUserIdOrderByCreatedAtDesc(principal.getId());
        return ResponseEntity.ok(Map.of("predictions", predictions, "count", predictions.size()));
    }
}
