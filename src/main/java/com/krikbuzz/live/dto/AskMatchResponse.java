package com.krikbuzz.live.dto;

import java.util.Map;

public class AskMatchResponse {
    private String answer;
    private String source;
    private boolean verifiedDataUsed;
    private Map<String, Object> snapshot;

    public AskMatchResponse(String answer, String source, boolean verifiedDataUsed, Map<String, Object> snapshot) {
        this.answer = answer;
        this.source = source;
        this.verifiedDataUsed = verifiedDataUsed;
        this.snapshot = snapshot;
    }

    public String getAnswer() { return answer; }
    public String getSource() { return source; }
    public boolean isVerifiedDataUsed() { return verifiedDataUsed; }
    public Map<String, Object> getSnapshot() { return snapshot; }
}

