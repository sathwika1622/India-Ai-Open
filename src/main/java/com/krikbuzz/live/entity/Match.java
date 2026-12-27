package com.krikbuzz.live.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "matches")
public class Match {
    @Id
    @Column(length = 64)
    private String id;

    @Column(nullable = false, length = 150)
    private String title;

    @Column(nullable = false, length = 120)
    private String series = "Krikbuzz Champions Cup 2026";

    @Column(nullable = false, length = 20)
    private String format = "T20";

    @Column(nullable = false, length = 160)
    private String venue;

    @Column(name = "team_a", nullable = false, length = 80)
    private String teamA;

    @Column(name = "team_b", nullable = false, length = 80)
    private String teamB;

    @Column(name = "team_a_short", nullable = false, length = 10)
    private String teamAShort;

    @Column(name = "team_b_short", nullable = false, length = 10)
    private String teamBShort;

    @Column(nullable = false, length = 20)
    private String status = "LIVE";

    @Column(name = "current_innings", nullable = false)
    private int currentInnings = 1;

    @Column(name = "total_overs", nullable = false)
    private int totalOvers = 20;

    @Column(name = "toss_info", length = 220)
    private String tossInfo = "";

    @Column(name = "simulator_running", nullable = false)
    private boolean simulatorRunning = false;

    @Column(name = "result_summary", length = 220)
    private String resultSummary = "";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    public void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    public void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getSeries() { return series; }
    public void setSeries(String series) { this.series = series; }
    public String getFormat() { return format; }
    public void setFormat(String format) { this.format = format; }
    public String getVenue() { return venue; }
    public void setVenue(String venue) { this.venue = venue; }
    public String getTeamA() { return teamA; }
    public void setTeamA(String teamA) { this.teamA = teamA; }
    public String getTeamB() { return teamB; }
    public void setTeamB(String teamB) { this.teamB = teamB; }
    public String getTeamAShort() { return teamAShort; }
    public void setTeamAShort(String teamAShort) { this.teamAShort = teamAShort; }
    public String getTeamBShort() { return teamBShort; }
    public void setTeamBShort(String teamBShort) { this.teamBShort = teamBShort; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public int getCurrentInnings() { return currentInnings; }
    public void setCurrentInnings(int currentInnings) { this.currentInnings = currentInnings; }
    public int getTotalOvers() { return totalOvers; }
    public void setTotalOvers(int totalOvers) { this.totalOvers = totalOvers; }
    public String getTossInfo() { return tossInfo; }
    public void setTossInfo(String tossInfo) { this.tossInfo = tossInfo; }
    public boolean isSimulatorRunning() { return simulatorRunning; }
    public void setSimulatorRunning(boolean simulatorRunning) { this.simulatorRunning = simulatorRunning; }
    public String getResultSummary() { return resultSummary; }
    public void setResultSummary(String resultSummary) { this.resultSummary = resultSummary; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

