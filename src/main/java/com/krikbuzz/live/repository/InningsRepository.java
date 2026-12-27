package com.krikbuzz.live.repository;

import com.krikbuzz.live.entity.Innings;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface InningsRepository extends JpaRepository<Innings, Long> {
    List<Innings> findByMatchIdOrderByNumberAsc(String matchId);
    Optional<Innings> findByMatchIdAndNumber(String matchId, int number);
    void deleteByMatchId(String matchId);
}

