package com.krikbuzz.live.controller;

import com.krikbuzz.live.dto.AuthResponse;
import com.krikbuzz.live.dto.BallResponse;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.entity.Player;
import com.krikbuzz.live.entity.Prediction;
import com.krikbuzz.live.entity.Team;
import com.krikbuzz.live.repository.PredictionRepository;
import com.krikbuzz.live.security.Role;
import com.krikbuzz.live.service.*;
import com.krikbuzz.live.simulator.BallSimulatorService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AdminService adminService;
    private final MatchService matchService;
    private final BallSimulatorService simulatorService;
    private final UserService userService;
    private final ChatService chatService;
    private final PredictionRepository predictionRepository;

    public AdminController(
            AdminService adminService,
            MatchService matchService,
            BallSimulatorService simulatorService,
            UserService userService,
            ChatService chatService,
            PredictionRepository predictionRepository) {
        this.adminService = adminService;
        this.matchService = matchService;
        this.simulatorService = simulatorService;
        this.userService = userService;
        this.chatService = chatService;
        this.predictionRepository = predictionRepository;
    }

    @GetMapping("/analytics")
    public ResponseEntity<Map<String, Object>> analytics() {
        return ResponseEntity.ok(adminService.getAnalytics());
    }

    // Matches
    @GetMapping("/matches")
    public ResponseEntity<Map<String, Object>> matches() {
        return ResponseEntity.ok(Map.of("matches", matchService.listMatchesWithSummaries()));
    }

    @PostMapping("/matches")
    public ResponseEntity<Match> createMatch(@RequestBody Map<String, Object> payload) {
        return ResponseEntity.status(HttpStatus.CREATED).body(matchService.createMatch(payload));
    }

    @PutMapping("/matches/{id}/status")
    public ResponseEntity<Match> updateMatchStatus(
            @PathVariable String id,
            @RequestBody Map<String, String> payload) {
        String status = payload.getOrDefault("status", "LIVE");
        return ResponseEntity.ok(matchService.updateStatus(id, status));
    }

    @DeleteMapping("/matches/{id}")
    public ResponseEntity<Map<String, Object>> deleteMatch(@PathVariable String id) {
        matchService.deleteMatch(id);
        return ResponseEntity.ok(Map.of("deleted", true, "id", id));
    }

    @PostMapping("/matches/{id}/simulator")
    public ResponseEntity<Map<String, Object>> controlSimulator(
            @PathVariable String id,
            @RequestBody Map<String, Object> payload) {
        matchService.getMatchOrThrow(id);
        if (Boolean.TRUE.equals(payload.get("step"))) {
            BallResponse ball = simulatorService.simulateNextBall(id);
            return ResponseEntity.ok(Map.of("matchId", id, "stepped", true, "ball", ball));
        }
        boolean running = Boolean.parseBoolean(String.valueOf(payload.getOrDefault("running", true)));
        simulatorService.setRunning(id, running);
        return ResponseEntity.ok(Map.of("matchId", id, "running", running));
    }

    // Teams
    @GetMapping("/teams")
    public ResponseEntity<List<Team>> teams() {
        return ResponseEntity.ok(adminService.getAllTeams());
    }

    @PostMapping("/teams")
    public ResponseEntity<Team> createTeam(@RequestBody Team team) {
        team.setId(null);
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.saveTeam(team));
    }

    @PutMapping("/teams/{id}")
    public ResponseEntity<Team> updateTeam(@PathVariable Long id, @RequestBody Team team) {
        team.setId(id);
        return ResponseEntity.ok(adminService.saveTeam(team));
    }

    @DeleteMapping("/teams/{id}")
    public ResponseEntity<Map<String, Object>> deleteTeam(@PathVariable Long id) {
        adminService.deleteTeam(id);
        return ResponseEntity.ok(Map.of("deleted", true, "id", id));
    }

    // Players
    @GetMapping("/players")
    public ResponseEntity<List<Player>> players() {
        return ResponseEntity.ok(adminService.getAllPlayers());
    }

    @PostMapping("/players")
    public ResponseEntity<Player> createPlayer(@RequestBody Player player) {
        player.setId(null);
        return ResponseEntity.status(HttpStatus.CREATED).body(adminService.savePlayer(player));
    }

    @PutMapping("/players/{id}")
    public ResponseEntity<Player> updatePlayer(@PathVariable Long id, @RequestBody Player player) {
        player.setId(id);
        return ResponseEntity.ok(adminService.savePlayer(player));
    }

    @DeleteMapping("/players/{id}")
    public ResponseEntity<Map<String, Object>> deletePlayer(@PathVariable Long id) {
        adminService.deletePlayer(id);
        return ResponseEntity.ok(Map.of("deleted", true, "id", id));
    }

    // Users
    @GetMapping("/users")
    public ResponseEntity<List<AuthResponse.UserView>> users() {
        return ResponseEntity.ok(userService.findAll().stream().map(AuthResponse.UserView::from).toList());
    }

    @PutMapping("/users/{id}/role")
    public ResponseEntity<AuthResponse.UserView> updateUserRole(
            @PathVariable Long id,
            @RequestBody Map<String, String> payload) {
        Role role = Role.valueOf(payload.getOrDefault("role", "FAN").trim().toUpperCase());
        return ResponseEntity.ok(AuthResponse.UserView.from(userService.updateRole(id, role)));
    }

    @PutMapping("/users/{id}/active")
    public ResponseEntity<AuthResponse.UserView> toggleUserActive(
            @PathVariable Long id,
            @RequestBody Map<String, Object> payload) {
        boolean active = Boolean.parseBoolean(String.valueOf(payload.getOrDefault("active", true)));
        return ResponseEntity.ok(AuthResponse.UserView.from(userService.toggleActive(id, active)));
    }

    // Chat Monitoring
    @GetMapping("/chat")
    public ResponseEntity<Map<String, Object>> allChat() {
        return ResponseEntity.ok(Map.of("messages", chatService.getAllMessages()));
    }

    @DeleteMapping("/chat/{id}")
    public ResponseEntity<Map<String, Object>> deleteChat(@PathVariable Long id) {
        chatService.deleteMessage(id);
        return ResponseEntity.ok(Map.of("deleted", true, "id", id));
    }

    // Predictions Monitoring
    @GetMapping("/predictions")
    public ResponseEntity<Map<String, Object>> allPredictions(
            @RequestParam(name = "matchId", required = false) String matchId) {
        List<Prediction> predictions = (matchId != null && !matchId.isBlank())
                ? predictionRepository.findByMatchIdOrderByCreatedAtDesc(matchId)
                : predictionRepository.findAll();
        return ResponseEntity.ok(Map.of("predictions", predictions, "count", predictions.size()));
    }
}
