package com.example.langchain4jlab.dto;

import java.time.Instant;

/**
 * Health check response for GET /api/health.
 */
public class HealthResponse {

    private String status;
    private boolean geminiConfigured;
    private Instant timestamp;

    public HealthResponse() {
    }

    public HealthResponse(String status, boolean geminiConfigured, Instant timestamp) {
        this.status = status;
        this.geminiConfigured = geminiConfigured;
        this.timestamp = timestamp;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public boolean isGeminiConfigured() {
        return geminiConfigured;
    }

    public void setGeminiConfigured(boolean geminiConfigured) {
        this.geminiConfigured = geminiConfigured;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
