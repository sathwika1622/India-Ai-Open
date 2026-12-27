package com.krikbuzz.live.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AskMatchRequest {
    @NotBlank(message = "Question is required")
    @Size(min = 2, max = 300)
    private String question;

    public String getQuestion() { return question; }
    public void setQuestion(String question) { this.question = question; }
}

