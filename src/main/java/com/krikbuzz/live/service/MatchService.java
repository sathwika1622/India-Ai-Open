package com.krikbuzz.live.service;

import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.Innings;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.exception.ResourceNotFoundException;
import com.krikbuzz.live.repository.BallRepository;
import com.krikbuzz.live.repository.InningsRepository;
import com.krikbuzz.live.repository.MatchRepository;
import com.krikbuzz.live.simulator.ScoreCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class MatchService {
    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final BallRepository ballRepository;

    public MatchService(MatchRepository matchRepository, InningsRepository inningsRepository, BallRepository ballRepository) {
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.ballRepository = ballRepository;
    }

    public List<Map<String, Object>> listMatchesWithSummaries() {
        List<Match> matches = matchRepository.findAllByOrderByCreatedAtAsc();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Match m : matches) {
            List<Innings> innList = inningsRepository.findByMatchIdOrderByNumberAsc(m.getId());
            Innings active = innList.stream()
                    .filter(i -> i.getNumber() == m.getCurrentInnings())
                    .findFirst()
                    .orElse(innList.isEmpty() ? null : innList.get(0));

            Map<String, Object> item = new LinkedHashMap<>();
            item.put("id", m.getId());
            item.put("title", m.getTitle());
            item.put("series", m.getSeries());
            item.put("format", m.getFormat());
            item.put("venue", m.getVenue());
            item.put("teamA", m.getTeamA());
            item.put("teamB", m.getTeamB());
            item.put("teamAShort", m.getTeamAShort());
            item.put("teamBShort", m.getTeamBShort());
            item.put("status", m.getStatus());
            item.put("currentInnings", m.getCurrentInnings());
            item.put("totalOvers", m.getTotalOvers());
            item.put("tossInfo", m.getTossInfo());
            item.put("simulatorRunning", m.isSimulatorRunning());
            item.put("resultSummary", m.getResultSummary());
            item.put("scoreSummary", active != null ? ScoreCalculator.buildInningsSummary(active, getLastSequence(m.getId())) : null);
            result.add(item);
        }
        return result;
    }

    public Match getMatchOrThrow(String matchId) {
        return matchRepository.findById(matchId)
                .orElseThrow(() -> new ResourceNotFoundException("Match not found: " + matchId));
    }

    public Map<String, Object> getMatchDetails(String matchId) {
        Match match = getMatchOrThrow(matchId);
        List<Innings> innList = inningsRepository.findByMatchIdOrderByNumberAsc(matchId);
        List<Ball> ballsDesc = ballRepository.findByMatchIdOrderBySequenceDesc(matchId);
        List<Ball> balls = new ArrayList<>(ballsDesc);
        Collections.reverse(balls);

        Innings active = innList.stream()
                .filter(i -> i.getNumber() == match.getCurrentInnings())
                .findFirst()
                .orElse(innList.isEmpty() ? null : innList.get(0));

        // Compute verified batter/bowler stats strictly from stored balls
        Map<String, Map<String, Object>> batterMap = new LinkedHashMap<>();
        Map<String, Map<String, Object>> bowlerMap = new LinkedHashMap<>();
        int fours = 0, sixes = 0, wickets = 0, wides = 0, noBalls = 0;

        for (Ball b : balls) {
            if (b.getRuns() == 4) fours++;
            if (b.getRuns() == 6) sixes++;
            if (b.isWicket()) wickets++;
            if ("WIDE".equals(b.getExtraType())) wides += b.getExtras();
            if ("NO_BALL".equals(b.getExtraType())) noBalls += b.getExtras();

            Map<String, Object> bt = batterMap.computeIfAbsent(b.getBatter(), name -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("name", name);
                row.put("runs", 0);
                row.put("balls", 0);
                row.put("fours", 0);
                row.put("sixes", 0);
                row.put("strikeRate", 0.0);
                return row;
            });
            bt.put("runs", (int) bt.get("runs") + b.getRuns());
            if (!"WIDE".equals(b.getExtraType())) bt.put("balls", (int) bt.get("balls") + 1);
            if (b.getRuns() == 4) bt.put("fours", (int) bt.get("fours") + 1);
            if (b.getRuns() == 6) bt.put("sixes", (int) bt.get("sixes") + 1);
            int faced = (int) bt.get("balls");
            bt.put("strikeRate", faced > 0 ? ScoreCalculator.round(((int) bt.get("runs") * 100.0) / faced) : 0.0);

            Map<String, Object> bw = bowlerMap.computeIfAbsent(b.getBowler(), name -> {
                Map<String, Object> row = new LinkedHashMap<>();
                row.put("name", name);
                row.put("legalBalls", 0);
                row.put("overs", "0.0");
                row.put("runs", 0);
                row.put("wickets", 0);
                row.put("economy", 0.0);
                return row;
            });
            if (b.isLegal()) bw.put("legalBalls", (int) bw.get("legalBalls") + 1);
            bw.put("runs", (int) bw.get("runs") + b.getTotalRuns());
            if (b.isWicket()) bw.put("wickets", (int) bw.get("wickets") + 1);
            int lb = (int) bw.get("legalBalls");
            bw.put("overs", ScoreCalculator.formatOvers(lb));
            bw.put("economy", ScoreCalculator.calculateRunRate((int) bw.get("runs"), lb));
        }

        List<Map<String, Object>> batters = new ArrayList<>(batterMap.values());
        batters.sort((a, b) -> Integer.compare((int) b.get("runs"), (int) a.get("runs")));

        List<Map<String, Object>> bowlers = new ArrayList<>(bowlerMap.values());
        bowlers.sort((a, b) -> {
            int cmp = Integer.compare((int) b.get("wickets"), (int) a.get("wickets"));
            return cmp != 0 ? cmp : Double.compare((double) a.get("economy"), (double) b.get("economy"));
        });

        Map<String, Object> totals = new LinkedHashMap<>();
        totals.put("fours", fours);
        totals.put("sixes", sixes);
        totals.put("wickets", wickets);
        totals.put("wides", wides);
        totals.put("noBalls", noBalls);
        totals.put("extras", wides + noBalls);

        int lastSeq = balls.isEmpty() ? 0 : balls.get(balls.size() - 1).getSequence();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("match", match);
        response.put("activeInnings", active != null ? ScoreCalculator.buildInningsSummary(active, lastSeq) : null);
        response.put("innings", innList.stream().map(i -> ScoreCalculator.buildInningsSummary(i, lastSeq)).toList());
        response.put("batters", batters);
        response.put("bowlers", bowlers);
        response.put("topScorer", batters.isEmpty() ? null : batters.get(0));
        response.put("topBowler", bowlers.isEmpty() ? null : bowlers.get(0));
        response.put("totals", totals);
        response.put("lastSequence", lastSeq);
        response.put("lastBall", balls.isEmpty() ? null : balls.get(balls.size() - 1));
        return response;
    }

    @Transactional
    public Match createMatch(Map<String, Object> payload) {
        String rawId = String.valueOf(payload.getOrDefault("id", "")).trim().toLowerCase().replaceAll("[^a-z0-9-]", "-");
        if (rawId.isBlank()) {
            rawId = "match-" + (System.currentTimeMillis() % 100000);
        }
        if (matchRepository.existsById(rawId)) {
            throw new IllegalStateException("Match ID already exists: " + rawId);
        }
        String teamA = String.valueOf(payload.getOrDefault("teamA", "India")).trim();
        String teamB = String.valueOf(payload.getOrDefault("teamB", "Australia")).trim();
        Match m = new Match();
        m.setId(rawId);
        m.setTitle(payload.containsKey("title") && !String.valueOf(payload.get("title")).isBlank()
                ? String.valueOf(payload.get("title")).trim() : teamA + " vs " + teamB);
        m.setSeries(String.valueOf(payload.getOrDefault("series", "Krikbuzz Champions Cup 2026")).trim());
        m.setFormat(String.valueOf(payload.getOrDefault("format", "T20")).trim());
        m.setVenue(String.valueOf(payload.getOrDefault("venue", "Eden Gardens, Kolkata")).trim());
        m.setTeamA(teamA);
        m.setTeamB(teamB);
        m.setTeamAShort(makeShort(payload.get("teamAShort"), teamA));
        m.setTeamBShort(makeShort(payload.get("teamBShort"), teamB));
        m.setStatus(String.valueOf(payload.getOrDefault("status", "UPCOMING")).toUpperCase());
        m.setTotalOvers(parseInt(payload.get("totalOvers"), 20));
        m.setTossInfo(String.valueOf(payload.getOrDefault("tossInfo", "Toss pending")).trim());
        Match saved = matchRepository.save(m);

        Innings i1 = new Innings();
        i1.setMatchId(saved.getId());
        i1.setNumber(1);
        i1.setBattingTeam(teamA);
        i1.setBowlingTeam(teamB);
        inningsRepository.save(i1);

        Innings i2 = new Innings();
        i2.setMatchId(saved.getId());
        i2.setNumber(2);
        i2.setBattingTeam(teamB);
        i2.setBowlingTeam(teamA);
        inningsRepository.save(i2);
        return saved;
    }

    public Match updateStatus(String matchId, String status) {
        Match m = getMatchOrThrow(matchId);
        m.setStatus(status.toUpperCase());
        return matchRepository.save(m);
    }

    @Transactional
    public void deleteMatch(String matchId) {
        if ("demo".equals(matchId)) {
            throw new IllegalArgumentException("The default 'demo' match cannot be deleted.");
        }
        Match m = getMatchOrThrow(matchId);
        ballRepository.deleteByMatchId(m.getId());
        inningsRepository.deleteByMatchId(m.getId());
        matchRepository.delete(m);
    }

    private int getLastSequence(String matchId) {
        return ballRepository.findFirstByMatchIdOrderBySequenceDesc(matchId).map(Ball::getSequence).orElse(0);
    }

    private String makeShort(Object provided, String fallback) {
        if (provided != null && !String.valueOf(provided).isBlank()) {
            return String.valueOf(provided).trim().toUpperCase();
        }
        String clean = fallback.replaceAll("[^A-Za-z]", "").toUpperCase();
        return clean.substring(0, Math.min(3, clean.length()));
    }

    private int parseInt(Object v, int def) {
        try { return v != null ? Integer.parseInt(String.valueOf(v)) : def; }
        catch (NumberFormatException e) { return def; }
    }
}

