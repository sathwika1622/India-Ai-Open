package com.krikbuzz.live;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.entity.User;
import com.krikbuzz.live.repository.ChatMessageRepository;
import com.krikbuzz.live.security.JwtService;
import com.krikbuzz.live.security.Role;
import com.krikbuzz.live.service.ChatService;
import com.krikbuzz.live.service.GeminiClient;
import com.krikbuzz.live.service.ModerationService;
import com.krikbuzz.live.service.PredictionService;
import com.krikbuzz.live.simulator.ScoreCalculator;
import com.krikbuzz.live.websocket.ChatWebSocketHandler;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class KrikbuzzLiveUnitTests {

    @Test
    void predictionBucketsAndPointsWorkCorrectly() {
        assertEquals("0-5", PredictionService.bucketFromRuns(0));
        assertEquals("0-5", PredictionService.bucketFromRuns(5));
        assertEquals("6-10", PredictionService.bucketFromRuns(6));
        assertEquals("6-10", PredictionService.bucketFromRuns(10));
        assertEquals("11+", PredictionService.bucketFromRuns(11));
        assertEquals("11+", PredictionService.bucketFromRuns(24));

        assertEquals(10, PredictionService.calculatePoints("6-10", 8));
        assertEquals(3, PredictionService.calculatePoints("6-10", 4));
        assertEquals(3, PredictionService.calculatePoints("6-10", 14));
        assertEquals(0, PredictionService.calculatePoints("0-5", 12));
        assertEquals(0, PredictionService.calculatePoints("11+", 2));
    }

    @Test
    void scoreCalculatorFormatsOversAndRunRate() {
        assertEquals("0.0", ScoreCalculator.formatOvers(0));
        assertEquals("0.5", ScoreCalculator.formatOvers(5));
        assertEquals("1.0", ScoreCalculator.formatOvers(6));
        assertEquals("2.3", ScoreCalculator.formatOvers(15));
        assertEquals(0.0, ScoreCalculator.calculateRunRate(10, 0));
        assertEquals(12.0, ScoreCalculator.calculateRunRate(12, 6));
        assertEquals(8.0, ScoreCalculator.calculateRunRate(20, 15));
    }

    @Test
    void moderationFallbackBlocksAbuseAndAllowsCheering() {
        ObjectMapper mapper = new ObjectMapper();
        GeminiClient unconfigured = new GeminiClient(mapper, "", "gemini-1.5-flash", 2000);
        ModerationService mod = new ModerationService(unconfigured, mapper);

        Map<String, Object> ok = mod.moderate("What a massive six by Kohli! Go India!");
        assertEquals(true, ok.get("allowed"));

        Map<String, Object> bad = mod.moderate("you are an idiot");
        assertEquals(false, bad.get("allowed"));

        Map<String, Object> spam = mod.moderate("free crypto click here http");
        assertEquals(false, spam.get("allowed"));
    }

    @Test
    void chatRateLimitBlocksSixthMessageWithinWindow() {
        ChatService chatService = new ChatService(
                mock(ChatMessageRepository.class),
                mock(ModerationService.class),
                mock(ChatWebSocketHandler.class));
        for (int i = 0; i < 5; i++) {
            assertTrue(chatService.checkRateLimit(42L), "Message " + (i + 1) + " should be allowed");
        }
        assertFalse(chatService.checkRateLimit(42L), "6th message within 10s must be rate-limited");
        assertTrue(chatService.checkRateLimit(99L), "Different user must not share rate bucket");
    }

    @Test
    void jwtGeneratesAndValidatesToken() {
        JwtService jwt = new JwtService("TestSecretKeyForKrikbuzzLiveUnitTests2026SuperSecure!", 60_000L);
        User user = new User();
        user.setId(7L);
        user.setName("Rohit Fan");
        user.setEmail("rohit@krikbuzz.live");
        user.setRole(Role.FAN);

        String token = jwt.generateToken(user);
        assertNotNull(token);
        assertTrue(jwt.isValid(token));
        assertEquals("rohit@krikbuzz.live", jwt.extractEmail(token));
        assertFalse(jwt.isValid(token + "corrupted"));
    }
}
