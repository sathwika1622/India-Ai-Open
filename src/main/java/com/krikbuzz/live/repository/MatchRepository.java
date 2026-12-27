package com.krikbuzz.live.repository;

import com.krikbuzz.live.entity.Match;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MatchRepository extends JpaRepository<Match, String> {
    List<Match> findByStatusOrderByCreatedAtDesc(String status);
    List<Match> findAllByOrderByCreatedAtAsc();
}

