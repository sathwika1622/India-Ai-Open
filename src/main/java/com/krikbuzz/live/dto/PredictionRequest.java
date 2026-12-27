package com.krikbuzz.live.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class PredictionRequest {
    @Min(1)
    @Max(2)
    private int innings = 1;

    @Min(1)
    @Max(50)
    private int over;

    @NotBlank(message = "Bucket is required")
    @Pattern(regexp = "^(0-5|6-10|11\\+)$", message = "Bucket must be 0-5, 6-10, or 11+")
    private String bucket;

    public int getInnings() { return innings; }
    public void setInnings(int innings) { this.innings = innings; }
    public int getOver() { return over; }
    public void setOver(int over) { this.over = over; }
    public String getBucket() { return bucket; }
    public void setBucket(String bucket) { this.bucket = bucket; }
}

