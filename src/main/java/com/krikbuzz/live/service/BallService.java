package com.krikbuzz.live.service;

import com.krikbuzz.live.dto.BallResponse;
import com.krikbuzz.live.entity.Ball;
import com.krikbuzz.live.repository.BallRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BallService {
    private final BallRepository ballRepository;

    public BallService(BallRepository ballRepository) {
        this.ballRepository = ballRepository;
    }

    public List<BallResponse> getBallsSince(String matchId, int since) {
        List<Ball> balls = ballRepository.findByMatchIdAndSequenceGreaterThanOrderBySequenceAsc(matchId, Math.max(0, since));
        return balls.stream().map(BallResponse::from).toList();
    }

    public List<BallResponse> getRecentBallsDesc(String matchId, int limit) {
        List<Ball> all = ballRepository.findByMatchIdOrderBySequenceDesc(matchId);
        return all.stream().limit(Math.max(1, limit)).map(BallResponse::from).toList();
    }
}

