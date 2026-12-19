package com.example.langchain4jlab.model;

import java.time.Instant;

/**
 * Represents a single message within a conversation or the Message Inspector.
 */
public class ChatMessage {

    public enum Role {
        SYSTEM,
        USER,
        AI
    }

    private Role role;
    private String content;
    private Instant timestamp;

    public ChatMessage() {
    }

    public ChatMessage(Role role, String content, Instant timestamp) {
        this.role = role;
        this.content = content;
        this.timestamp = timestamp;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
