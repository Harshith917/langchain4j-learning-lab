package com.example.langchain4jlab.dto;

import com.example.langchain4jlab.model.ChatMessage;
import com.example.langchain4jlab.model.TokenUsageInfo;

import java.time.Instant;
import java.util.List;

/**
 * Response payload for POST /api/chat containing AI reply, token usage, and message role inspection data.
 */
public class ChatResponse {

    private String sessionId;
    private String modelName;
    private String answer;
    private Double temperature;
    private Integer maxOutputTokens;
    private boolean memoryEnabled;
    private int memoryMessageCount;
    private TokenUsageInfo tokenUsage;
    private List<ChatMessage> messageRoles;
    private List<ChatMessage> history;
    private Instant timestamp;

    public String getSessionId() {
        return sessionId;
    }

    public void setSessionId(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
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

    public boolean isMemoryEnabled() {
        return memoryEnabled;
    }

    public void setMemoryEnabled(boolean memoryEnabled) {
        this.memoryEnabled = memoryEnabled;
    }

    public int getMemoryMessageCount() {
        return memoryMessageCount;
    }

    public void setMemoryMessageCount(int memoryMessageCount) {
        this.memoryMessageCount = memoryMessageCount;
    }

    public TokenUsageInfo getTokenUsage() {
        return tokenUsage;
    }

    public void setTokenUsage(TokenUsageInfo tokenUsage) {
        this.tokenUsage = tokenUsage;
    }

    public List<ChatMessage> getMessageRoles() {
        return messageRoles;
    }

    public void setMessageRoles(List<ChatMessage> messageRoles) {
        this.messageRoles = messageRoles;
    }

    public List<ChatMessage> getHistory() {
        return history;
    }

    public void setHistory(List<ChatMessage> history) {
        this.history = history;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
