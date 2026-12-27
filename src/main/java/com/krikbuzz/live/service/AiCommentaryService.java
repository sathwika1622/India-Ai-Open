package com.krikbuzz.live.service;

import com.krikbuzz.live.dto.BallResponse;
import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.repository.BallRepository;
import com.krikbuzz.live.websocket.LiveMatchWebSocketHandler;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AiCommentaryService {
    private final GeminiClient geminiClient;
    private final BallRepository ballRepository;
    private final LiveMatchWebSocketHandler liveMatchWs;

    public AiCommentaryService(
            GeminiClient geminiClient,
            BallRepository ballRepository,
            LiveMatchWebSocketHandler liveMatchWs) {
        this.geminiClient = geminiClient;
        this.ballRepository = ballRepository;
        this.liveMatchWs = liveMatchWs;
    }

    public boolean isGeminiConfigured() {
        return geminiClient.isConfigured();
    }

    /**
     * Immediate deterministic fallback commentary so live broadcasts are never delayed by AI latency.
     */
    public String generateFallbackCommentary(Ball b) {
        String over = b.getOversSnapshot();
        if (b.isWicket()) {
            return over + " [Demo fallback] WICKET! " + b.getBatter() + " departs (" +
                    (b.getWicketType() != null ? b.getWicketType() : "out") + ") off " + b.getBowler() + "!";
        }
        if ("WIDE".equals(b.getExtraType())) {
            return over + " [Demo fallback] Wide ball from " + b.getBowler() + "; " + b.getTotalRuns() + " extra run added.";
        }
        if ("NO_BALL".equals(b.getExtraType())) {
            return over + " [Demo fallback] No-ball by " + b.getBowler() + "! " + b.getTotalRuns() + " run(s) on the delivery.";
        }
        if (b.getRuns() == 6) {
            return over + " [Demo fallback] MASSIVE SIX! " + b.getBatter() + " clears the boundary off " + b.getBowler() + "!";
        }
        if (b.getRuns() == 4) {
            return over + " [Demo fallback] FOUR! Crisp boundary by " + b.getBatter() + " off " + b.getBowler() + ".";
        }
        if (b.getRuns() == 0) {
            return over + " [Demo fallback] Dot ball. Tight line from " + b.getBowler() + " to " + b.getBatter() + ".";
        }
        return over + " [Demo fallback] " + b.getBatter() + " takes " + b.getRuns() +
                (b.getRuns() == 1 ? " run" : " runs") + " off " + b.getBowler() + ".";
    }

    /**
     * Backward-compatible synchronous helper returning immediate fallback text.
     */
    public String generateCommentary(Ball b) {
        return generateFallbackCommentary(b);
    }

    /**
     * Asynchronously enhances commentary via Google Gemini after the ball has already been saved and broadcast.
     * Never blocks or delays live score updates.
     */
    @Async
    public void enrichCommentaryAsync(Long ballId) {
        if (!geminiClient.isConfigured() || ballId == null) {
            return;
        }
        Ball ball = ballRepository.findById(ballId).orElse(null);
        if (ball == null) {
            return;
        }
        String prompt = String.join("\n",
                "You are a concise live cricket commentator.",
                "Write exactly ONE short exciting sentence (max 20 words) describing ONLY this single delivery.",
                "Do NOT invent any player statistics, averages, history, or facts not listed below.",
                "Delivery facts: Over " + ball.getOversSnapshot()
                        + ", Bowler: " + ball.getBowler()
                        + ", Batter: " + ball.getBatter()
                        + ", Runs off bat: " + ball.getRuns()
                        + ", Extras: " + ball.getExtras() + " (" + ball.getExtraType() + ")"
                        + ", Wicket: " + (ball.isWicket() ? (ball.getWicketType() != null ? ball.getWicketType() : "Yes") : "No")
                        + ", Score after ball: " + ball.getScoreSnapshot() + "/" + ball.getWicketsSnapshot() + "."
        );

        Optional<String> aiText = geminiClient.generateText(prompt);
        if (aiText.isPresent()) {
            String cleaned = aiText.get().replaceAll("\\s+", " ").trim();
            if (cleaned.length() > 480) {
                cleaned = cleaned.substring(0, 480);
            }
            ball.setCommentary(cleaned);
            ball.setCommentarySource("gemini");
            Ball updated = ballRepository.save(ball);
            liveMatchWs.broadcastEvent("COMMENTARY_UPDATE", updated.getMatchId(), BallResponse.from(updated));
        }
    }
}
