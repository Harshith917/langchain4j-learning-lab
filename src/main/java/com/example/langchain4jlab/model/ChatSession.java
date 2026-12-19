package com.example.langchain4jlab.model;

import dev.langchain4j.memory.ChatMemory;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Holds an isolated conversation session backed by LangChain4j ChatMemory.
 */
public class ChatSession {

    private final String sessionId;
    private final ChatMemory chatMemory;
    private final Instant createdAt;
    private volatile Instant lastActiveAt;
    private final List<ChatMessage> displayHistory = new ArrayList<>();

    public ChatSession(String sessionId, ChatMemory chatMemory) {
        this.sessionId = sessionId;
        this.chatMemory = chatMemory;
        this.createdAt = Instant.now();
        this.lastActiveAt = this.createdAt;
    }

    public String getSessionId() {
        return sessionId;
    }

    public ChatMemory getChatMemory() {
        return chatMemory;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getLastActiveAt() {
        return lastActiveAt;
    }

    public void touch() {
        this.lastActiveAt = Instant.now();
    }

    public synchronized void recordDisplayMessage(ChatMessage.Role role, String content) {
        displayHistory.add(new ChatMessage(role, content, Instant.now()));
        touch();
    }

    public synchronized List<ChatMessage> getDisplayHistory() {
        return Collections.unmodifiableList(new ArrayList<>(displayHistory));
    }

    public synchronized void clearHistory() {
        chatMemory.clear();
        displayHistory.clear();
        touch();
    }
}
