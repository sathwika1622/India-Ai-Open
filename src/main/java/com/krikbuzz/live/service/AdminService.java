package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.Player;
import com.krikbuzz.live.entity.Team;
import com.krikbuzz.live.repository.*;
import com.krikbuzz.live.websocket.ChatWebSocketHandler;
import com.krikbuzz.live.websocket.LiveMatchWebSocketHandler;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminService {
    private final UserRepository userRepository;
    private final MatchRepository matchRepository;
    private final BallRepository ballRepository;
    private final PredictionRepository predictionRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final LiveMatchWebSocketHandler liveMatchWs;
    private final ChatWebSocketHandler chatWs;
    private final AiCommentaryService aiService;

    public AdminService(
            UserRepository userRepository,
            MatchRepository matchRepository,
            BallRepository ballRepository,
            PredictionRepository predictionRepository,
            ChatMessageRepository chatMessageRepository,
            TeamRepository teamRepository,
            PlayerRepository playerRepository,
            LiveMatchWebSocketHandler liveMatchWs,
            ChatWebSocketHandler chatWs,
            AiCommentaryService aiService) {
        this.userRepository = userRepository;
        this.matchRepository = matchRepository;
        this.ballRepository = ballRepository;
        this.predictionRepository = predictionRepository;
        this.chatMessageRepository = chatMessageRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.liveMatchWs = liveMatchWs;
        this.chatWs = chatWs;
        this.aiService = aiService;
    }

    public Map<String, Object> getAnalytics() {
        Map<String, Object> analytics = new LinkedHashMap<>();
        analytics.put("totalUsers", userRepository.count());
        analytics.put("totalMatches", matchRepository.count());
        analytics.put("totalBalls", ballRepository.count());
        analytics.put("totalPredictions", predictionRepository.count());
        analytics.put("totalChatMessages", chatMessageRepository.count());
        analytics.put("flaggedMessages", chatMessageRepository.countByFlaggedTrue());
        analytics.put("totalTeams", teamRepository.count());
        analytics.put("totalPlayers", playerRepository.count());
        analytics.put("liveMatchSockets", liveMatchWs.getActiveConnections());
        analytics.put("chatSockets", chatWs.getActiveConnections());
        analytics.put("geminiConfigured", aiService.isGeminiConfigured());
        return analytics;
    }

    public List<Team> getAllTeams() { return teamRepository.findAll(); }

    public Team saveTeam(Team team) {
        team.setShortCode(team.getShortCode().trim().toUpperCase());
        return teamRepository.save(team);
    }

    public void deleteTeam(Long id) { teamRepository.deleteById(id); }

    public List<Player> getAllPlayers() { return playerRepository.findAll(); }

    public Player savePlayer(Player player) { return playerRepository.save(player); }

    public void deletePlayer(Long id) { playerRepository.deleteById(id); }
}

