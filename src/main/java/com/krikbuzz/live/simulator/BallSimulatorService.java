package com.krikbuzz.live.simulator;

import com.krikbuzz.live.dto.BallResponse;
import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.entity.Innings;
import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.repository.BallRepository;
import com.krikbuzz.live.repository.InningsRepository;
import com.krikbuzz.live.repository.MatchRepository;
import com.krikbuzz.live.repository.PredictionRepository;
import com.krikbuzz.live.service.AiCommentaryService;
import com.krikbuzz.live.service.LeaderboardService;
import com.krikbuzz.live.service.PredictionService;
import com.krikbuzz.live.websocket.LiveMatchWebSocketHandler;
import com.krikbuzz.live.websocket.WebSocketEventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class BallSimulatorService {
    private static final String[] WICKET_TYPES = {"Caught", "Bowled", "LBW", "Run Out", "Stumped"};
    private final Random random = new Random();
    private final Map<String, Integer> maxSeqFloor = new ConcurrentHashMap<>();

    private final MatchRepository matchRepository;
    private final InningsRepository inningsRepository;
    private final BallRepository ballRepository;
    private final PredictionRepository predictionRepository;
    private final PredictionService predictionService;
    private final LeaderboardService leaderboardService;
    private final AiCommentaryService aiCommentaryService;
    private final LiveMatchWebSocketHandler liveMatchWs;
    private final WebSocketEventListener wsListener;

    public BallSimulatorService(
            MatchRepository matchRepository,
            InningsRepository inningsRepository,
            BallRepository ballRepository,
            PredictionRepository predictionRepository,
            PredictionService predictionService,
            LeaderboardService leaderboardService,
            AiCommentaryService aiCommentaryService,
            LiveMatchWebSocketHandler liveMatchWs,
            WebSocketEventListener wsListener) {
        this.matchRepository = matchRepository;
        this.inningsRepository = inningsRepository;
        this.ballRepository = ballRepository;
        this.predictionRepository = predictionRepository;
        this.predictionService = predictionService;
        this.leaderboardService = leaderboardService;
        this.aiCommentaryService = aiCommentaryService;
        this.liveMatchWs = liveMatchWs;
        this.wsListener = wsListener;
    }

    @Transactional
    public BallResponse simulateNextBall(String matchId) {
        Match match = matchRepository.findById(matchId).orElse(null);
        if (match == null) return null;

        Innings inn = inningsRepository.findByMatchIdAndNumber(matchId, match.getCurrentInnings())
                .orElseGet(() -> createInnings(matchId, 1, match.getTeamA(), match.getTeamB()));

        if (inn.isCompleted()) {
            if (match.getCurrentInnings() == 1) {
                int target = inn.getTotalRuns() + 1;
                inn = inningsRepository.findByMatchIdAndNumber(matchId, 2)
                        .orElseGet(() -> createInnings(matchId, 2, match.getTeamB(), match.getTeamA()));
                inn.setTargetRuns(target);
                inn.setCompleted(false);
                inningsRepository.save(inn);
                match.setCurrentInnings(2);
                match.setStatus("LIVE");
                matchRepository.save(match);
            } else {
                // Keep sequence monotonic while cycling demo match indefinitely
                int floor = Math.max(
                        maxSeqFloor.getOrDefault(matchId, 0),
                        ballRepository.findFirstByMatchIdOrderBySequenceDesc(matchId).map(Ball::getSequence).orElse(0));
                maxSeqFloor.put(matchId, floor);
                ballRepository.deleteByMatchId(matchId);
                predictionRepository.deleteByMatchId(matchId);
                for (Innings existing : inningsRepository.findByMatchIdOrderByNumberAsc(matchId)) {
                    existing.setTotalRuns(0);
                    existing.setWickets(0);
                    existing.setLegalBalls(0);
                    existing.setExtras(0);
                    existing.setTargetRuns(null);
                    existing.setCompleted(false);
                    inningsRepository.save(existing);
                }
                match.setCurrentInnings(1);
                match.setStatus("LIVE");
                matchRepository.save(match);
                inn = inningsRepository.findByMatchIdAndNumber(matchId, 1).orElseThrow();
                liveMatchWs.broadcastEvent("MATCH_RESET", matchId, Map.of("message", "New match cycle started!"));
            }
        }

        int dbMax = ballRepository.findFirstByMatchIdOrderBySequenceDesc(matchId).map(Ball::getSequence).orElse(0);
        int seq = Math.max(maxSeqFloor.getOrDefault(matchId, 0), dbMax) + 1;
        maxSeqFloor.put(matchId, seq);

        int overIdx = inn.getLegalBalls() / 6;
        int overNum = overIdx + 1;
        int ballIdxBefore = inn.getLegalBalls() % 6;

        List<String> batters = MatchSimulationConfig.DEFAULT_BATTERS.getOrDefault(
                inn.getBattingTeam(), List.of(inn.getBattingTeam() + " Batter 1", inn.getBattingTeam() + " Batter 2"));
        List<String> bowlers = MatchSimulationConfig.DEFAULT_BOWLERS.getOrDefault(
                inn.getBowlingTeam(), List.of(inn.getBowlingTeam() + " Bowler 1", inn.getBowlingTeam() + " Bowler 2"));

        String batter = batters.get(Math.min(inn.getWickets() + ((inn.getTotalRuns() + ballIdxBefore) % 2), batters.size() - 1));
        String bowler = bowlers.get(overIdx % bowlers.size());

        // Roll realistic outcome
        double r = random.nextDouble();
        int runs = 0, extras = 0;
        String extraType = "NONE", wicketType = null, eventLabel;
        boolean legal = true, wicket = false;

        if (r < 0.04) {
            extras = 1; extraType = "WIDE"; legal = false; eventLabel = "WD";
        } else if (r < 0.07) {
            runs = random.nextDouble() < 0.3 ? 4 : 0;
            extras = 1; extraType = "NO_BALL"; legal = false;
            eventLabel = runs > 0 ? "NB+" + runs : "NB";
        } else if (r < 0.12) {
            wicket = true; wicketType = WICKET_TYPES[random.nextInt(WICKET_TYPES.length)]; eventLabel = "W";
        } else if (r < 0.38) {
            runs = 0; eventLabel = "0";
        } else if (r < 0.67) {
            runs = 1; eventLabel = "1";
        } else if (r < 0.80) {
            runs = 2; eventLabel = "2";
        } else if (r < 0.83) {
            runs = 3; eventLabel = "3";
        } else if (r < 0.94) {
            runs = 4; eventLabel = "4";
        } else {
            runs = 6; eventLabel = "6";
        }

        int totalDeliveryRuns = runs + extras;
        int newLegal = inn.getLegalBalls() + (legal ? 1 : 0);
        int newTotal = inn.getTotalRuns() + totalDeliveryRuns;
        int newExtras = inn.getExtras() + extras;
        int newWickets = inn.getWickets() + (wicket ? 1 : 0);
        String oversSnap = ScoreCalculator.formatOvers(newLegal);

        boolean targetReached = inn.getNumber() == 2 && inn.getTargetRuns() != null && newTotal >= inn.getTargetRuns();
        boolean complete = newLegal >= match.getTotalOvers() * 6 || newWickets >= 10 || targetReached;
        boolean overDone = legal && (newLegal % 6 == 0);

        inn.setLegalBalls(newLegal);
        inn.setTotalRuns(newTotal);
        inn.setExtras(newExtras);
        inn.setWickets(newWickets);
        inn.setCompleted(complete);
        inningsRepository.save(inn);

        match.setStatus("LIVE");
        matchRepository.save(match);

        Ball ball = new Ball();
        ball.setMatchId(matchId);
        ball.setInningsNumber(inn.getNumber());
        ball.setSequence(seq);
        ball.setOverNumber(overNum);
        ball.setBallInOver(legal ? (newLegal - 1) % 6 : ballIdxBefore);
        ball.setRuns(runs);
        ball.setExtras(extras);
        ball.setExtraType(extraType);
        ball.setTotalRuns(totalDeliveryRuns);
        ball.setLegal(legal);
        ball.setWicket(wicket);
        ball.setWicketType(wicketType);
        ball.setBatter(batter);
        ball.setBowler(bowler);
        ball.setEventLabel(eventLabel);
        ball.setScoreSnapshot(newTotal);
        ball.setWicketsSnapshot(newWickets);
        ball.setOversSnapshot(oversSnap);
        // Use immediate fallback commentary so live WebSocket broadcast is never delayed by AI latency
        ball.setCommentary(aiCommentaryService.generateFallbackCommentary(ball));
        ball.setCommentarySource("fallback");

        Ball saved = ballRepository.save(ball);
        BallResponse dto = BallResponse.from(saved);
        Map<String, Object> summary = ScoreCalculator.buildInningsSummary(inn, seq);

        liveMatchWs.broadcastBall(matchId, dto, summary);
        wsListener.recordBroadcast();

        // Enrich commentary with Gemini asynchronously after transaction commit
        if (aiCommentaryService.isGeminiConfigured()) {
            Long savedId = saved.getId();
            if (TransactionSynchronizationManager.isSynchronizationActive()) {
                TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        aiCommentaryService.enrichCommentaryAsync(savedId);
                    }
                });
            } else {
                aiCommentaryService.enrichCommentaryAsync(savedId);
            }
        }

        if (overDone) {
            int scored = predictionService.scoreCompletedOver(matchId, inn.getNumber(), overNum);
            if (scored > 0) {
                liveMatchWs.broadcastEvent("LEADERBOARD_UPDATE", matchId, leaderboardService.getLeaderboard(matchId));
            }
        }

        return dto;
    }

    public boolean setRunning(String matchId, boolean running) {
        Match m = matchRepository.findById(matchId).orElse(null);
        if (m == null) return false;
        m.setSimulatorRunning(running);
        if (running) m.setStatus("LIVE");
        matchRepository.save(m);
        liveMatchWs.broadcastEvent("SIMULATOR_STATUS", matchId, Map.of("running", running));
        return running;
    }

    private Innings createInnings(String matchId, int number, String bat, String bowl) {
        Innings i = new Innings();
        i.setMatchId(matchId);
        i.setNumber(number);
        i.setBattingTeam(bat);
        i.setBowlingTeam(bowl);
        return inningsRepository.save(i);
    }
}

