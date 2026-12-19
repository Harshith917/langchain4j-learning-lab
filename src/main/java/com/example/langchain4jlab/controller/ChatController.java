package com.example.langchain4jlab.controller;

import com.example.langchain4jlab.dto.ChatRequest;
import com.example.langchain4jlab.dto.ChatResponse;
import com.example.langchain4jlab.model.ChatMessage;
import com.example.langchain4jlab.model.ChatSession;
import com.example.langchain4jlab.service.ChatMemoryService;
import com.example.langchain4jlab.service.ChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * REST endpoints for Chat Playground, System/User/Ai Message Inspection, and ChatMemory sessions.
 */
@RestController
@RequestMapping("/api/chat")
@Tag(name = "Chat Playground", description = "Chat with Gemini via LangChain4j ChatModel, inspect message roles, and manage ChatMemory sessions")
public class ChatController {

    private final ChatService chatService;
    private final ChatMemoryService chatMemoryService;

    public ChatController(ChatService chatService, ChatMemoryService chatMemoryService) {
        this.chatService = chatService;
        this.chatMemoryService = chatMemoryService;
    }

    @PostMapping
    @Operation(summary = "Send a chat message", description = "Sends a prompt to Google Gemini with configurable temperature, maxOutputTokens, systemPrompt, and session memory.")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request) {
        return chatService.chat(request);
    }

    @GetMapping("/sessions")
    @Operation(summary = "List active chat sessions", description = "Returns metadata about isolated in-memory chat sessions.")
    public List<ChatMemoryService.SessionSummary> listSessions() {
        return chatMemoryService.listSessions();
    }

    @GetMapping("/{sessionId}/history")
    @Operation(summary = "Get session history", description = "Returns conversation history and bounded memory count for an existing session.")
    public Map<String, Object> getHistory(@PathVariable String sessionId) {
        ChatSession session = chatMemoryService.getExistingSession(sessionId);
        List<ChatMessage> history = session.getDisplayHistory();
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sessionId", session.getSessionId());
        payload.put("history", history);
        payload.put("memoryMessageCount", session.getChatMemory().messages().size());
        payload.put("maxWindowMessages", chatMemoryService.getMaxMessagesWindow());
        return payload;
    }

    @DeleteMapping("/{sessionId}")
    @Operation(summary = "Clear chat memory", description = "Clears and removes conversation memory for the specified session ID.")
    public Map<String, Object> clearSession(@PathVariable String sessionId) {
        chatMemoryService.clearSession(sessionId);
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("sessionId", sessionId);
        response.put("cleared", true);
        response.put("message", "Conversation memory cleared for session '" + sessionId + "'.");
        return response;
    }
}
