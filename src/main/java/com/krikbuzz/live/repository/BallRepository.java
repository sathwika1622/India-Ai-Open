package com.krikbuzz.live.repository;

import com.krikbuzz.live.entity.Ball;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface BallRepository extends JpaRepository<Ball, Long> {
    List<Ball> findByMatchIdAndSequenceGreaterThanOrderBySequenceAsc(String matchId, int since);
    List<Ball> findByMatchIdOrderBySequenceDesc(String matchId);
    List<Ball> findByMatchIdAndInningsNumberAndOverNumberOrderBySequenceAsc(String matchId, int inningsNumber, int overNumber);
    Optional<Ball> findFirstByMatchIdOrderBySequenceDesc(String matchId);
    boolean existsByMatchIdAndInningsNumberAndOverNumber(String matchId, int inningsNumber, int overNumber);
    void deleteByMatchId(String matchId);
}

