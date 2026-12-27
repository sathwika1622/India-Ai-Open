package com.krikbuzz.live.dto;

import com.krikbuzz.live.entity.Ball;
import java.time.Instant;

public class BallResponse {
    private Long id;
    private String matchId;
    private int inningsNumber;
    private int sequence;
    private int overNumber;
    private int ballInOver;
    private int runs;
    private int extras;
    private String extraType;
    private int totalRuns;
    private boolean legal;
    private boolean wicket;
    private String wicketType;
    private String batter;
    private String bowler;
    private String eventLabel;
    private String commentary;
    private String commentarySource;
    private int scoreSnapshot;
    private int wicketsSnapshot;
    private String oversSnapshot;
    private Instant createdAt;

    public static BallResponse from(Ball b) {
        BallResponse r = new BallResponse();
        r.id = b.getId();
        r.matchId = b.getMatchId();
        r.inningsNumber = b.getInningsNumber();
        r.sequence = b.getSequence();
        r.overNumber = b.getOverNumber();
        r.ballInOver = b.getBallInOver();
        r.runs = b.getRuns();
        r.extras = b.getExtras();
        r.extraType = b.getExtraType();
        r.totalRuns = b.getTotalRuns();
        r.legal = b.isLegal();
        r.wicket = b.isWicket();
        r.wicketType = b.getWicketType();
        r.batter = b.getBatter();
        r.bowler = b.getBowler();
        r.eventLabel = b.getEventLabel();
        r.commentary = b.getCommentary();
        r.commentarySource = b.getCommentarySource();
        r.scoreSnapshot = b.getScoreSnapshot();
        r.wicketsSnapshot = b.getWicketsSnapshot();
        r.oversSnapshot = b.getOversSnapshot();
        r.createdAt = b.getCreatedAt();
        return r;
    }

    public Long getId() { return id; }
    public String getMatchId() { return matchId; }
    public int getInningsNumber() { return inningsNumber; }
    public int getSequence() { return sequence; }
    public int getOverNumber() { return overNumber; }
    public int getBallInOver() { return ballInOver; }
    public int getRuns() { return runs; }
    public int getExtras() { return extras; }
    public String getExtraType() { return extraType; }
    public int getTotalRuns() { return totalRuns; }
    public boolean isLegal() { return legal; }
    public boolean isWicket() { return wicket; }
    public String getWicketType() { return wicketType; }
    public String getBatter() { return batter; }
    public String getBowler() { return bowler; }
    public String getEventLabel() { return eventLabel; }
    public String getCommentary() { return commentary; }
    public String getCommentarySource() { return commentarySource; }
    public int getScoreSnapshot() { return scoreSnapshot; }
    public int getWicketsSnapshot() { return wicketsSnapshot; }
    public String getOversSnapshot() { return oversSnapshot; }
    public Instant getCreatedAt() { return createdAt; }
}

