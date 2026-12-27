package com.krikbuzz.live.simulator;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
public class MatchSimulationConfig {
    @Value("${app.simulator.demo-match-id:demo}")
    private String demoMatchId;

    @Value("${app.simulator.interval-ms:3000}")
    private long intervalMs;

    @Value("${app.simulator.auto-start:true}")
    private boolean autoStart;

    public static final Map<String, List<String>> DEFAULT_BATTERS = Map.of(
        "India", List.of("Rohit Sharma", "Yashasvi Jaiswal", "Virat Kohli", "Suryakumar Yadav", "Rishabh Pant", "Hardik Pandya", "Ravindra Jadeja", "Axar Patel", "Kuldeep Yadav", "Jasprit Bumrah", "Mohammed Siraj"),
        "Australia", List.of("Travis Head", "Mitchell Marsh", "Steve Smith", "Glenn Maxwell", "Marcus Stoinis", "Josh Inglis", "Tim David", "Pat Cummins", "Mitchell Starc", "Adam Zampa", "Josh Hazlewood"),
        "England", List.of("Phil Salt", "Jos Buttler", "Will Jacks", "Harry Brook", "Liam Livingstone", "Sam Curran", "Moeen Ali", "Jofra Archer", "Adil Rashid", "Mark Wood", "Reece Topley"),
        "South Africa", List.of("Quinton de Kock", "Reeza Hendricks", "Aiden Markram", "Heinrich Klaasen", "David Miller", "Tristan Stubbs", "Marco Jansen", "Keshav Maharaj", "Kagiso Rabada", "Anrich Nortje", "Tabraiz Shamsi")
    );

    public static final Map<String, List<String>> DEFAULT_BOWLERS = Map.of(
        "India", List.of("Jasprit Bumrah", "Mohammed Siraj", "Hardik Pandya", "Kuldeep Yadav", "Ravindra Jadeja", "Axar Patel"),
        "Australia", List.of("Mitchell Starc", "Josh Hazlewood", "Pat Cummins", "Adam Zampa", "Glenn Maxwell", "Marcus Stoinis"),
        "England", List.of("Jofra Archer", "Mark Wood", "Reece Topley", "Sam Curran", "Adil Rashid", "Moeen Ali"),
        "South Africa", List.of("Kagiso Rabada", "Anrich Nortje", "Marco Jansen", "Keshav Maharaj", "Tabraiz Shamsi", "Aiden Markram")
    );

    public String getDemoMatchId() { return demoMatchId; }
    public long getIntervalMs() { return intervalMs; }
    public boolean isAutoStart() { return autoStart; }
}

