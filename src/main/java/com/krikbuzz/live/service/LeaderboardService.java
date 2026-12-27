package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.Prediction;
import com.krikbuzz.live.repository.PredictionRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class LeaderboardService {
    private final PredictionRepository predictionRepository;

    public LeaderboardService(PredictionRepository predictionRepository) {
        this.predictionRepository = predictionRepository;
    }

    public List<Map<String, Object>> getLeaderboard(String matchId) {
        List<Prediction> predictions = predictionRepository.findByMatchIdOrderByCreatedAtDesc(matchId);
        Map<Long, Map<String, Object>> byUser = new LinkedHashMap<>();

        for (Prediction p : predictions) {
            Map<String, Object> row = byUser.computeIfAbsent(p.getUserId(), uid -> {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("userId", uid);
                m.put("userName", p.getUserName());
                m.put("totalPoints", 0);
                m.put("exactHits", 0);
                m.put("adjacentHits", 0);
                m.put("totalPredictions", 0);
                return m;
            });
            row.put("totalPredictions", (int) row.get("totalPredictions") + 1);
            if ("SCORED".equals(p.getStatus()) && p.getPoints() != null) {
                row.put("totalPoints", (int) row.get("totalPoints") + p.getPoints());
                if (p.getPoints() == 10) row.put("exactHits", (int) row.get("exactHits") + 1);
                if (p.getPoints() == 3) row.put("adjacentHits", (int) row.get("adjacentHits") + 1);
            }
        }

        List<Map<String, Object>> sorted = new ArrayList<>(byUser.values());
        sorted.sort((a, b) -> {
            int c1 = Integer.compare((int) b.get("totalPoints"), (int) a.get("totalPoints"));
            if (c1 != 0) return c1;
            int c2 = Integer.compare((int) b.get("exactHits"), (int) a.get("exactHits"));
            if (c2 != 0) return c2;
            return Integer.compare((int) b.get("adjacentHits"), (int) a.get("adjacentHits"));
        });

        for (int i = 0; i < sorted.size(); i++) {
            sorted.get(i).put("rank", i + 1);
        }
        return sorted;
    }
}

