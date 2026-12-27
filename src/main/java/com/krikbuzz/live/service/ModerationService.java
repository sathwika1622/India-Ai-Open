package com.krikbuzz.live.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ModerationService {
    private static final Pattern JSON_PATTERN = Pattern.compile("\\{[\\s\\S]*\\}");
    private static final List<Pattern> BLOCKED_PATTERNS = List.of(
        Pattern.compile("\\b(idiot|stupid|moron|loser|dumbass|scumbag|trash\\s+human)\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b(fuck|fucking|shit|bitch|bastard|asshole|cunt|motherfucker)\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b(kill\\s+yourself|go\\s+die|murder|bomb\\s+threat|terrorist)\\b", Pattern.CASE_INSENSITIVE),
        Pattern.compile("\\b(free\\s+crypto|scam\\s+link|click\\s+here\\s+http)\\b", Pattern.CASE_INSENSITIVE)
    );

    private final GeminiClient geminiClient;
    private final ObjectMapper objectMapper;

    public ModerationService(GeminiClient geminiClient, ObjectMapper objectMapper) {
        this.geminiClient = geminiClient;
        this.objectMapper = objectMapper;
    }

    public Map<String, Object> moderate(String text) {
        String safe = text == null ? "" : text.trim();

        if (geminiClient.isConfigured()) {
            String prompt = String.join("\n",
                    "You are a strict chat moderator for a family-friendly live cricket fan chat.",
                    "Determine if the following message contains profanity, abuse, harassment, hate speech, threats, or spam.",
                    "Friendly cricket banter and cheering (e.g. \"Great shot!\", \"What a six!\", \"Come on India!\") MUST be allowed.",
                    "Respond ONLY with valid JSON: {\"allowed\": true|false, \"reason\": \"short reason\"}",
                    "Message: \"\"\"" + safe + "\"\"\""
            );
            Optional<String> aiRaw = geminiClient.generateText(prompt);
            if (aiRaw.isPresent()) {
                Matcher matcher = JSON_PATTERN.matcher(aiRaw.get());
                if (matcher.find()) {
                    try {
                        JsonNode node = objectMapper.readTree(matcher.group());
                        boolean allowed = node.path("allowed").asBoolean(true);
                        String reason = node.path("reason").asText(
                                allowed ? "Approved by Gemini moderation." : "Blocked by Gemini moderation.");
                        return Map.of(
                                "allowed", allowed,
                                "source", "gemini",
                                "reason", reason
                        );
                    } catch (Exception ignored) {
                        // Fall through to deterministic fallback filter
                    }
                }
            }
        }

        for (Pattern p : BLOCKED_PATTERNS) {
            if (p.matcher(safe).find()) {
                return Map.of(
                    "allowed", false,
                    "source", "fallback-filter",
                    "reason", "Message blocked by moderation: abusive or harmful language detected."
                );
            }
        }
        return Map.of(
            "allowed", true,
            "source", "fallback-filter",
            "reason", "Approved"
        );
    }
}
