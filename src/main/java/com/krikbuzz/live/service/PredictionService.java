package com.krikbuzz.live.service;

import com.krikbuzz.live.dto.PredictionRequest;
import com.krikbuzz.live.entity.*;
import com.krikbuzz.live.exception.PredictionLockedException;
import com.krikbuzz.live.repository.BallRepository;
import com.krikbuzz.live.repository.InningsRepository;
import com.krikbuzz.live.repository.PredictionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
public class PredictionService {
    public static final List<String> VALID_BUCKETS = List.of("0-5", "6-10", "11+");

    private final PredictionRepository predictionRepository;
    private final InningsRepository inningsRepository;
    private final BallRepository ballRepository;
    private final MatchService matchService;

    public PredictionService(
            PredictionRepository predictionRepository,
            InningsRepository inningsRepository,
            BallRepository ballRepository,
            MatchService matchService) {
        this.predictionRepository = predictionRepository;
        this.inningsRepository = inningsRepository;
        this.ballRepository = ballRepository;
        this.matchService = matchService;
    }

    public static String bucketFromRuns(int runs) {
        if (runs <= 5) return "0-5";
        if (runs <= 10) return "6-10";
        return "11+";
    }

    public static int calculatePoints(String predictedBucket, int actualRuns) {
        String actualBucket = bucketFromRuns(actualRuns);
        int pi = VALID_BUCKETS.indexOf(predictedBucket);
        int ai = VALID_BUCKETS.indexOf(actualBucket);
        if (pi < 0 || ai < 0) return 0;
        int diff = Math.abs(pi - ai);
        if (diff == 0) return 10;
        if (diff == 1) return 3;
        return 0;
    }

    public int getMinOpenOver(String matchId, int inningsNumber) {
        Innings inn = inningsRepository.findByMatchIdAndNumber(matchId, inningsNumber).orElse(null);
        if (inn == null) return 1;
        int completedOvers = inn.getLegalBalls() / 6;
        boolean inProgress = (inn.getLegalBalls() % 6) > 0;
        boolean startedExtra = ballRepository.existsByMatchIdAndInningsNumberAndOverNumber(matchId, inningsNumber, completedOvers + 1);
        return (inProgress || startedExtra) ? completedOvers + 2 : completedOvers + 1;
    }

    public List<Prediction> getUserPredictions(String matchId, Long userId) {
        return predictionRepository.findByMatchIdAndUserIdOrderByInningsNumberDescOverNumberDesc(matchId, userId);
    }

    public List<Prediction> getAllPredictionsForMatch(String matchId) {
        return predictionRepository.findByMatchIdOrderByCreatedAtDesc(matchId);
    }

    @Transactional
    public Prediction submitPrediction(String matchId, User user, PredictionRequest req) {
        Match match = matchService.getMatchOrThrow(matchId);
        if (req.getOver() > match.getTotalOvers()) {
            throw new IllegalArgumentException("Over must be between 1 and " + match.getTotalOvers());
        }

        // Check lock: once the over has started (even with a wide/no-ball), reject!
        Innings inn = inningsRepository.findByMatchIdAndNumber(matchId, req.getInnings()).orElse(null);
        if (inn != null) {
            if (inn.isCompleted()) {
                throw new PredictionLockedException("Innings " + req.getInnings() + " is already completed.");
            }
            int overFirstBallIndex = (req.getOver() - 1) * 6;
            if (inn.getLegalBalls() > overFirstBallIndex ||
                    ballRepository.existsByMatchIdAndInningsNumberAndOverNumber(matchId, req.getInnings(), req.getOver())) {
                throw new PredictionLockedException("Over " + req.getOver() + " has already started — predictions are locked.");
            }
        }

        if (predictionRepository.findByMatchIdAndUserIdAndInningsNumberAndOverNumber(
                matchId, user.getId(), req.getInnings(), req.getOver()).isPresent()) {
            throw new IllegalStateException("You already submitted a prediction for innings "
                    + req.getInnings() + ", over " + req.getOver() + ".");
        }

        Prediction p = new Prediction();
        p.setMatchId(matchId);
        p.setUserId(user.getId());
        p.setUserName(user.getName());
        p.setInningsNumber(req.getInnings());
        p.setOverNumber(req.getOver());
        p.setBucket(req.getBucket());
        p.setStatus("PENDING");
        return predictionRepository.save(p);
    }

    @Transactional
    public int scoreCompletedOver(String matchId, int inningsNumber, int overNumber) {
        List<Prediction> pending = predictionRepository.findByMatchIdAndInningsNumberAndOverNumberAndStatus(
                matchId, inningsNumber, overNumber, "PENDING");
        if (pending.isEmpty()) return 0;

        List<Ball> overBalls = ballRepository.findByMatchIdAndInningsNumberAndOverNumberOrderBySequenceAsc(
                matchId, inningsNumber, overNumber);
        int actualRuns = overBalls.stream().mapToInt(Ball::getTotalRuns).sum();

        Instant now = Instant.now();
        for (Prediction p : pending) {
            p.setActualRuns(actualRuns);
            p.setPoints(calculatePoints(p.getBucket(), actualRuns));
            p.setStatus("SCORED");
            p.setScoredAt(now);
            predictionRepository.save(p);
        }
        return pending.size();
    }
}

