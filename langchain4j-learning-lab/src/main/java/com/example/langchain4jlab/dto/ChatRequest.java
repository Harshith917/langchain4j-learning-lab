package com.example.langchain4jlab.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request payload for POST /api/chat.
 */
public class ChatRequest {

    @Size(max = 64, message = "Session ID must not exceed 64 characters.")
    @Pattern(regexp = "^[A-Za-z0-9_-]*$", message = "Session ID may only contain letters, numbers, hyphens, and underscores.")
    private String sessionId;

    @NotBlank(message = "Message must not be blank.")
    @Size(max = 8000, message = "Message must not exceed 8000 characters.")
    private String message;

    @Size(max = 2000, message = "System prompt must not exceed 2000 characters.")
    private String systemPrompt;

    @Size(max = 100, message = "Model name must not exceed 100 characters.")
    @Pattern(regexp = "^[A-Za-z0-9._-]*$", message = "Model name contains invalid characters.")
    private String modelName;

    @DecimalMin(value = "0.0", message = "Temperature must be between 0.0 and 2.0.")
    @DecimalMax(value = "2.0", message = "Temperature must be between 0.0 and 2.0.")
    private Double temperature;

    @Min(value = 1, message = "Maximum output tokens must be at least 1.")
    @Max(value = 8192, message = "Maximum output tokens must not exceed 8192.")
    private Integer maxOutputTokens;

    private Boolean memoryEnabled = Boolean.TRUE;

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    public Integer getMaxOutputTokens() {
        return maxOutputTokens;
    }

    public void setMaxOutputTokens(Integer maxOutputTokens) {
        this.maxOutputTokens = maxOutputTokens;
    }

    public Boolean getMemoryEnabled() {
        return memoryEnabled;
    }

    public void setMemoryEnabled(Boolean memoryEnabled) {
        this.memoryEnabled = memoryEnabled;
    }
}
