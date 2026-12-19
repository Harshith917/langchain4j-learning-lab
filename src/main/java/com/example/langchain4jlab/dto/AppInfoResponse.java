package com.example.langchain4jlab.dto;

/**
 * Public application status and metrics returned by GET /api/info.
 * Never includes sensitive credentials or API keys.
 */
public class AppInfoResponse {

    private String appName;
    private boolean geminiConfigured;
    private String geminiStatus;
    private String chatModel;
    private String embeddingModel;
    private long uploadedDocumentsCount;
    private long indexedDocumentsCount;
    private int indexedChunksCount;
    private int chatSessionsCount;
    private double defaultTemperature;
    private int defaultMaxOutputTokens;
    private int memoryWindowMaxMessages;
    private String vectorStoreNote;

    public String getAppName() {
        return appName;
    }

    public void setAppName(String appName) {
        this.appName = appName;
    }

    public boolean isGeminiConfigured() {
        return geminiConfigured;
    }

    public void setGeminiConfigured(boolean geminiConfigured) {
        this.geminiConfigured = geminiConfigured;
    }

    public String getGeminiStatus() {
        return geminiStatus;
    }

    public void setGeminiStatus(String geminiStatus) {
        this.geminiStatus = geminiStatus;
    }

    public String getChatModel() {
        return chatModel;
    }

    public void setChatModel(String chatModel) {
        this.chatModel = chatModel;
    }

    public String getEmbeddingModel() {
        return embeddingModel;
    }

    public void setEmbeddingModel(String embeddingModel) {
        this.embeddingModel = embeddingModel;
    }

    public long getUploadedDocumentsCount() {
        return uploadedDocumentsCount;
    }

    public void setUploadedDocumentsCount(long uploadedDocumentsCount) {
        this.uploadedDocumentsCount = uploadedDocumentsCount;
    }

    public long getIndexedDocumentsCount() {
        return indexedDocumentsCount;
    }

    public void setIndexedDocumentsCount(long indexedDocumentsCount) {
        this.indexedDocumentsCount = indexedDocumentsCount;
    }

    public int getIndexedChunksCount() {
        return indexedChunksCount;
    }

    public void setIndexedChunksCount(int indexedChunksCount) {
        this.indexedChunksCount = indexedChunksCount;
    }

    public int getChatSessionsCount() {
        return chatSessionsCount;
    }

    public void setChatSessionsCount(int chatSessionsCount) {
        this.chatSessionsCount = chatSessionsCount;
    }

    public double getDefaultTemperature() {
        return defaultTemperature;
    }

    public void setDefaultTemperature(double defaultTemperature) {
        this.defaultTemperature = defaultTemperature;
    }

    public int getDefaultMaxOutputTokens() {
        return defaultMaxOutputTokens;
    }

    public void setDefaultMaxOutputTokens(int defaultMaxOutputTokens) {
        this.defaultMaxOutputTokens = defaultMaxOutputTokens;
    }

    public int getMemoryWindowMaxMessages() {
        return memoryWindowMaxMessages;
    }

    public void setMemoryWindowMaxMessages(int memoryWindowMaxMessages) {
        this.memoryWindowMaxMessages = memoryWindowMaxMessages;
    }

    public String getVectorStoreNote() {
        return vectorStoreNote;
    }

    public void setVectorStoreNote(String vectorStoreNote) {
        this.vectorStoreNote = vectorStoreNote;
    }
}
