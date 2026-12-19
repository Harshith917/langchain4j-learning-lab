package com.example.langchain4jlab.model;

/**
 * Token usage metadata reported by the LLM provider (never fabricated).
 */
public class TokenUsageInfo {

    private boolean available;
    private Integer inputTokens;
    private Integer outputTokens;
    private Integer totalTokens;
    private String note;

    public TokenUsageInfo() {
    }

    public TokenUsageInfo(boolean available, Integer inputTokens, Integer outputTokens, Integer totalTokens, String note) {
        this.available = available;
        this.inputTokens = inputTokens;
        this.outputTokens = outputTokens;
        this.totalTokens = totalTokens;
        this.note = note;
    }

    public static TokenUsageInfo unavailable() {
        return new TokenUsageInfo(false, null, null, null, "Token usage metadata was not returned by the provider.");
    }

    public static TokenUsageInfo of(Integer inputTokens, Integer outputTokens, Integer totalTokens) {
        if (inputTokens == null && outputTokens == null && totalTokens == null) {
            return unavailable();
        }
        return new TokenUsageInfo(true, inputTokens, outputTokens, totalTokens, null);
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }

    public Integer getInputTokens() {
        return inputTokens;
    }

    public void setInputTokens(Integer inputTokens) {
        this.inputTokens = inputTokens;
    }

    public Integer getOutputTokens() {
        return outputTokens;
    }

    public void setOutputTokens(Integer outputTokens) {
        this.outputTokens = outputTokens;
    }

    public Integer getTotalTokens() {
        return totalTokens;
    }

    public void setTotalTokens(Integer totalTokens) {
        this.totalTokens = totalTokens;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }
}
