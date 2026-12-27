package com.krikbuzz.live.simulator;

import com.krikbuzz.live.entity.Innings;
import java.util.LinkedHashMap;
import java.util.Map;

public class ScoreCalculator {
    private ScoreCalculator() {}

    public static String formatOvers(int legalBalls) {
        return (legalBalls / 6) + "." + (legalBalls % 6);
    }

    public static double calculateRunRate(int totalRuns, int legalBalls) {
        if (legalBalls <= 0) return 0.0;
        return round((totalRuns * 6.0) / legalBalls);
    }

    public static double round(double val) {
        return Math.round(val * 100.0) / 100.0;
    }

    public static Map<String, Object> buildInningsSummary(Innings inn, int lastSequence) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("inningsNumber", inn.getNumber());
        m.put("battingTeam", inn.getBattingTeam());
        m.put("bowlingTeam", inn.getBowlingTeam());
        m.put("totalRuns", inn.getTotalRuns());
        m.put("wickets", inn.getWickets());
        m.put("legalBalls", inn.getLegalBalls());
        m.put("overs", formatOvers(inn.getLegalBalls()));
        m.put("extras", inn.getExtras());
        m.put("runRate", calculateRunRate(inn.getTotalRuns(), inn.getLegalBalls()));
        m.put("targetRuns", inn.getTargetRuns());
        m.put("isCompleted", inn.isCompleted());
        m.put("lastSequence", lastSequence);
        return m;
    }
}

