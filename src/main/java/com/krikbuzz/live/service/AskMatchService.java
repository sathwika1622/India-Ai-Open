package com.krikbuzz.live.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.krikbuzz.live.dto.AskMatchResponse;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class AskMatchService {
    private final MatchService matchService;
    private final GeminiClient geminiClient;
    private final ObjectMapper objectMapper;

    public AskMatchService(MatchService matchService, GeminiClient geminiClient, ObjectMapper objectMapper) {
        this.matchService = matchService;
        this.geminiClient = geminiClient;
        this.objectMapper = objectMapper;
    }

    @SuppressWarnings("unchecked")
    public AskMatchResponse ask(String matchId, String question) {
        Map<String, Object> details = matchService.getMatchDetails(matchId);
        Map<String, Object> active = (Map<String, Object>) details.get("activeInnings");
        Map<String, Object> totals = (Map<String, Object>) details.get("totals");
        Map<String, Object> topScorer = (Map<String, Object>) details.get("topScorer");
        Map<String, Object> topBowler = (Map<String, Object>) details.get("topBowler");

        Map<String, Object> snapshot = new LinkedHashMap<>();
        if (active != null) {
            snapshot.put("battingTeam", active.get("battingTeam"));
            snapshot.put("bowlingTeam", active.get("bowlingTeam"));
            snapshot.put("totalRuns", active.get("totalRuns"));
            snapshot.put("wickets", active.get("wickets"));
            snapshot.put("overs", active.get("overs"));
            snapshot.put("runRate", active.get("runRate"));
        }

        if (geminiClient.isConfigured()) {
            try {
                Map<String, Object> context = new LinkedHashMap<>();
                context.put("match", details.get("match"));
                context.put("activeInnings", active);
                context.put("innings", details.get("innings"));
                context.put("totals", totals);
                context.put("topScorer", topScorer);
                context.put("topBowler", topBowler);
                List<?> batters = (List<?>) details.getOrDefault("batters", List.of());
                List<?> bowlers = (List<?>) details.getOrDefault("bowlers", List.of());
                context.put("batters", batters.stream().limit(11).toList());
                context.put("bowlers", bowlers.stream().limit(8).toList());
                context.put("lastBall", details.get("lastBall"));

                String prompt = String.join("\n\n",
                        "You are \"Ask the Match\", an official AI cricket stats assistant for Krikbuzz Live.",
                        "STRICT RULES:",
                        "1. Answer ONLY using the verified MySQL JSON stats provided below.",
                        "2. NEVER invent, estimate, or alter any number, player statistic, weather detail, or career record.",
                        "3. If the question cannot be answered strictly from the JSON data below, politely refuse and state what match data is unavailable.",
                        "4. Keep answers clear, concise, and factual (1-3 sentences).",
                        "VERIFIED_MATCH_DATA:\n" + objectMapper.writeValueAsString(context),
                        "USER_QUESTION: " + question
                );
                Optional<String> aiAnswer = geminiClient.generateText(prompt);
                if (aiAnswer.isPresent()) {
                    return new AskMatchResponse(aiAnswer.get(), "gemini", true, snapshot);
                }
            } catch (Exception ex) {
                System.err.println("[AskMatch] Gemini fallback triggered: " + ex.getMessage());
            }
        }

        String q = question == null ? "" : question.toLowerCase().trim();
        String prefix = "[Verified MySQL Data - Demo fallback] ";
        String answer;
        if (active == null) {
            answer = prefix + "No innings data is recorded yet for this match.";
        } else if (q.contains("top scorer") || q.contains("most runs") || q.contains("highest scorer") || q.contains("best bat")) {
            answer = topScorer == null
                    ? prefix + "No runs have been recorded yet."
                    : prefix + topScorer.get("name") + " is the top scorer with " + topScorer.get("runs") +
                      " runs off " + topScorer.get("balls") + " balls (SR " + topScorer.get("strikeRate") + ").";
        } else if (q.contains("top bowler") || q.contains("most wickets") || q.contains("best bowler")) {
            answer = topBowler == null
                    ? prefix + "No deliveries have been bowled yet."
                    : prefix + topBowler.get("name") + " leads the bowling with " + topBowler.get("wickets") +
                      " wicket(s) for " + topBowler.get("runs") + " runs in " + topBowler.get("overs") + " overs (economy " + topBowler.get("economy") + ").";
        } else if (q.contains("wicket")) {
            answer = prefix + active.get("wickets") + " wicket(s) have fallen in the current innings (" +
                     active.get("battingTeam") + " " + active.get("totalRuns") + "/" + active.get("wickets") +
                     " in " + active.get("overs") + " overs). Total match wickets: " + totals.get("wickets") + ".";
        } else if (q.contains("run rate") || q.contains("crr") || q.matches(".*\\brr\\b.*")) {
            answer = prefix + active.get("battingTeam") + "'s current run rate is " + active.get("runRate") + " per over.";
        } else if (q.contains("six")) {
            answer = prefix + totals.get("sixes") + " six(es) have been hit so far in this match.";
        } else if (q.contains("four") || q.contains("boundar")) {
            answer = prefix + totals.get("fours") + " four(s) and " + totals.get("sixes") + " six(es) have been hit so far.";
        } else if (q.contains("extra") || q.contains("wide") || q.contains("no ball") || q.contains("no-ball")) {
            answer = prefix + "Total extras: " + totals.get("extras") + " (" + totals.get("wides") + " wides, " +
                     totals.get("noBalls") + " no-balls).";
        } else if (q.contains("batting")) {
            answer = prefix + active.get("battingTeam") + " are currently batting against " + active.get("bowlingTeam") + ".";
        } else if (q.contains("bowling")) {
            answer = prefix + active.get("bowlingTeam") + " are currently bowling against " + active.get("battingTeam") + ".";
        } else if (q.contains("score") || q.contains("over") || q.contains("runs")) {
            answer = prefix + active.get("battingTeam") + " are " + active.get("totalRuns") + "/" + active.get("wickets") +
                     " in " + active.get("overs") + " overs (RR " + active.get("runRate") + ").";
        } else {
            answer = prefix + "I can only answer questions strictly from stored match data (score, wickets, run rate, overs, top scorer, top bowler, fours, sixes, extras, batting/bowling team). I cannot answer \"" + question + "\".";
        }

        return new AskMatchResponse(answer, "fallback", true, snapshot);
    }
}
