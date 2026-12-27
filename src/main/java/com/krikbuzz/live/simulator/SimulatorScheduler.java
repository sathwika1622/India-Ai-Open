package com.krikbuzz.live.simulator;

import com.krikbuzz.live.entity.Match;
import com.krikbuzz.live.repository.MatchRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SimulatorScheduler {
    private final MatchRepository matchRepository;
    private final BallSimulatorService simulatorService;
    private final MatchSimulationConfig config;

    public SimulatorScheduler(
            MatchRepository matchRepository,
            BallSimulatorService simulatorService,
            MatchSimulationConfig config) {
        this.matchRepository = matchRepository;
        this.simulatorService = simulatorService;
        this.config = config;
    }

    @Scheduled(fixedRateString = "${app.simulator.interval-ms:3000}", initialDelay = 2500)
    public void tick() {
        if (!config.isAutoStart()) return;
        List<Match> matches = matchRepository.findAll();
        for (Match m : matches) {
            if (m.isSimulatorRunning()) {
                try {
                    simulatorService.simulateNextBall(m.getId());
                } catch (Exception ex) {
                    System.err.println("[Simulator] Failed tick for " + m.getId() + ": " + ex.getMessage());
                }
            }
        }
    }
}

