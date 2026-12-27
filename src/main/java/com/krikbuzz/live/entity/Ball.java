package com.krikbuzz.live.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "balls", uniqueConstraints = {
    @UniqueConstraint(name = "uk_balls_match_seq", columnNames = {"match_id", "sequence_num"})
}, indexes = {
    @Index(name = "idx_balls_match_innings_over", columnList = "match_id, innings_number, over_number")
})
public class Ball {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "match_id", nullable = false, length = 64)
    private String matchId;

    @Column(name = "innings_number", nullable = false)
    private int inningsNumber;

    @Column(name = "sequence_num", nullable = false)
    private int sequence;

    @Column(name = "over_number", nullable = false)
    private int overNumber;

    @Column(name = "ball_in_over", nullable = false)
    private int ballInOver;

    @Column(nullable = false)
    private int runs;

    @Column(nullable = false)
    private int extras;

    @Column(name = "extra_type", nullable = false, length = 20)
    private String extraType = "NONE";

    @Column(name = "total_runs", nullable = false)
    private int totalRuns;

    @Column(name = "is_legal", nullable = false)
    private boolean legal = true;

    @Column(name = "is_wicket", nullable = false)
    private boolean wicket = false;

    @Column(name = "wicket_type", length = 40)
    private String wicketType;

    @Column(nullable = false, length = 100)
    private String batter;

    @Column(nullable = false, length = 100)
    private String bowler;

    @Column(name = "event_label", nullable = false, length = 16)
    private String eventLabel;

    @Column(length = 500)
    private String commentary;

    @Column(name = "commentary_source", length = 30)
    private String commentarySource = "fallback";

    @Column(name = "score_snapshot", nullable = false)
    private int scoreSnapshot;

    @Column(name = "wickets_snapshot", nullable = false)
    private int wicketsSnapshot;

    @Column(name = "overs_snapshot", nullable = false, length = 12)
    private String oversSnapshot;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @PrePersist
    public void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getMatchId() { return matchId; }
    public void setMatchId(String matchId) { this.matchId = matchId; }
    public int getInningsNumber() { return inningsNumber; }
    public void setInningsNumber(int inningsNumber) { this.inningsNumber = inningsNumber; }
    public int getSequence() { return sequence; }
    public void setSequence(int sequence) { this.sequence = sequence; }
    public int getOverNumber() { return overNumber; }
    public void setOverNumber(int overNumber) { this.overNumber = overNumber; }
    public int getBallInOver() { return ballInOver; }
    public void setBallInOver(int ballInOver) { this.ballInOver = ballInOver; }
    public int getRuns() { return runs; }
    public void setRuns(int runs) { this.runs = runs; }
    public int getExtras() { return extras; }
    public void setExtras(int extras) { this.extras = extras; }
    public String getExtraType() { return extraType; }
    public void setExtraType(String extraType) { this.extraType = extraType; }
    public int getTotalRuns() { return totalRuns; }
    public void setTotalRuns(int totalRuns) { this.totalRuns = totalRuns; }
    public boolean isLegal() { return legal; }
    public void setLegal(boolean legal) { this.legal = legal; }
    public boolean isWicket() { return wicket; }
    public void setWicket(boolean wicket) { this.wicket = wicket; }
    public String getWicketType() { return wicketType; }
    public void setWicketType(String wicketType) { this.wicketType = wicketType; }
    public String getBatter() { return batter; }
    public void setBatter(String batter) { this.batter = batter; }
    public String getBowler() { return bowler; }
    public void setBowler(String bowler) { this.bowler = bowler; }
    public String getEventLabel() { return eventLabel; }
    public void setEventLabel(String eventLabel) { this.eventLabel = eventLabel; }
    public String getCommentary() { return commentary; }
    public void setCommentary(String commentary) { this.commentary = commentary; }
    public String getCommentarySource() { return commentarySource; }
    public void setCommentarySource(String commentarySource) { this.commentarySource = commentarySource; }
    public int getScoreSnapshot() { return scoreSnapshot; }
    public void setScoreSnapshot(int scoreSnapshot) { this.scoreSnapshot = scoreSnapshot; }
    public int getWicketsSnapshot() { return wicketsSnapshot; }
    public void setWicketsSnapshot(int wicketsSnapshot) { this.wicketsSnapshot = wicketsSnapshot; }
    public String getOversSnapshot() { return oversSnapshot; }
    public void setOversSnapshot(String oversSnapshot) { this.oversSnapshot = oversSnapshot; }
    public Instant getCreatedAt() { return createdAt; }
}

