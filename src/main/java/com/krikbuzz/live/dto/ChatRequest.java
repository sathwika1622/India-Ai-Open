package com.krikbuzz.live.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ChatRequest {
    @NotBlank(message = "Message cannot be empty")
    @Size(max = 400, message = "Message cannot exceed 400 characters")
    private String text;

    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
}

