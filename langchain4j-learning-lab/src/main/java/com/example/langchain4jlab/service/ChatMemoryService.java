package com.example.langchain4jlab.service;

import com.example.langchain4jlab.config.AppProperties;
import com.example.langchain4jlab.exception.ApiException;
import com.example.langchain4jlab.model.ChatSession;
import dev.langchain4j.memory.ChatMemory;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * In-memory registry managing isolated LangChain4j MessageWindowChatMemory instances per session ID.
 * Note: Conversation memory is temporary context only — the LLM does not permanently learn from it.
 */
@Service
public class ChatMemoryService {

    private static final Pattern VALID_SESSION_ID = Pattern.compile("^[A-Za-z0-9_-]{1,64}$");
    private static final Duration SESSION_TTL = Duration.ofHours(4);

    private final AppProperties properties;
    private final Map<String, ChatSession> sessions = new ConcurrentHashMap<>();

    public ChatMemoryService(AppProperties properties) {
        this.properties = properties;
    }

    /**
     * Resolves an existing active session or creates a new isolated session.
     * Generates a fresh session ID when none is supplied.
     */
    public ChatSession getOrCreateSession(String requestedSessionId) {
        evictExpiredSessions();
        String sessionId = (requestedSessionId == null || requestedSessionId.isBlank())
                ? generateSessionId()
                : validateSessionId(requestedSessionId);

        return sessions.computeIfAbsent(sessionId, id -> {
            ChatMemory memory = MessageWindowChatMemory.builder()
                    .id(id)
                    .maxMessages(properties.getChat().getMemory().getMaxMessages())
                    .alwaysKeepSystemMessageFirst(true)
                    .build();
            return new ChatSession(id, memory);
        });
    }

    /**
     * Retrieves an existing non-expired session or throws 404/400 on invalid or expired IDs.
     */
    public ChatSession getExistingSession(String sessionId) {
        evictExpiredSessions();
        String validatedId = validateSessionId(sessionId);
        ChatSession session = sessions.get(validatedId);
        if (session == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Chat session '" + validatedId + "' was not found or has expired.");
        }
        return session;
    }

    /**
     * Clears and removes a session's conversation memory.
     */
    public void clearSession(String sessionId) {
        evictExpiredSessions();
        String validatedId = validateSessionId(sessionId);
        ChatSession session = sessions.remove(validatedId);
        if (session == null) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Chat session '" + validatedId + "' was not found or already cleared.");
        }
        session.clearHistory();
    }

    public List<SessionSummary> listSessions() {
        evictExpiredSessions();
        List<SessionSummary> summaries = new ArrayList<>();
        for (ChatSession session : sessions.values()) {
            summaries.add(new SessionSummary(
                    session.getSessionId(),
                    session.getDisplayHistory().size(),
                    session.getChatMemory().messages().size(),
                    session.getCreatedAt(),
                    session.getLastActiveAt()
            ));
        }
        summaries.sort(Comparator.comparing(SessionSummary::lastActiveAt).reversed());
        return summaries;
    }

    public int getActiveSessionCount() {
        evictExpiredSessions();
        return sessions.size();
    }

    public int getMaxMessagesWindow() {
        return properties.getChat().getMemory().getMaxMessages();
    }

    public String validateSessionId(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Session ID must not be blank.");
        }
        String trimmed = sessionId.trim();
        if (!VALID_SESSION_ID.matcher(trimmed).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid session ID format. Use 1-64 alphanumeric characters, hyphens, or underscores.");
        }
        return trimmed;
    }

    private String generateSessionId() {
        return "session-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private void evictExpiredSessions() {
        Instant cutoff = Instant.now().minus(SESSION_TTL);
        sessions.entrySet().removeIf(entry -> entry.getValue().getLastActiveAt().isBefore(cutoff));
    }

    public record SessionSummary(
            String sessionId,
            int totalMessages,
            int memoryWindowMessages,
            Instant createdAt,
            Instant lastActiveAt
    ) {
    }
}
