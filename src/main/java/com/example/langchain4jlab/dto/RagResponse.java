package com.example.langchain4jlab.dto;

import com.example.langchain4jlab.model.TokenUsageInfo;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Response payload for POST /api/rag/ask containing grounded answer and source references.
 */
public class RagResponse {

    private String question;
    private String answer;
    private List<SourceReference> sources = new ArrayList<>();
    private boolean sufficientContext;
    private String modelName;
    private TokenUsageInfo tokenUsage;
    private Instant timestamp;

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public String getAnswer() {
        return answer;
    }

    public void setAnswer(String answer) {
        this.answer = answer;
    }

    public List<SourceReference> getSources() {
        return sources;
    }

    public void setSources(List<SourceReference> sources) {
        this.sources = sources != null ? sources : new ArrayList<>();
    }

    public boolean isSufficientContext() {
        return sufficientContext;
    }

    public void setSufficientContext(boolean sufficientContext) {
        this.sufficientContext = sufficientContext;
    }

    public String getModelName() {
        return modelName;
    }

    public void setModelName(String modelName) {
        this.modelName = modelName;
    }

    public TokenUsageInfo getTokenUsage() {
        return tokenUsage;
    }

    public void setTokenUsage(TokenUsageInfo tokenUsage) {
        this.tokenUsage = tokenUsage;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
