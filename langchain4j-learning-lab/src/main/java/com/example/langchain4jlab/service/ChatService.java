package com.example.langchain4jlab.service;

import com.example.langchain4jlab.config.AppProperties;
import com.example.langchain4jlab.dto.ChatRequest;
import com.example.langchain4jlab.dto.ChatResponse;
import com.example.langchain4jlab.model.ChatMessage;
import com.example.langchain4jlab.model.ChatSession;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.memory.ChatMemory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Coordinates Chat Playground interactions, System/User/Ai messages,
 * per-request parameter tuning, and session-isolated ChatMemory.
 */
@Service
public class ChatService {

    public static final String DEFAULT_SYSTEM_PROMPT =
            "You are a helpful Java programming assistant. Explain technical concepts in simple English with practical examples.";

    private final GeminiService geminiService;
    private final ChatMemoryService chatMemoryService;
    private final AppProperties properties;

    public ChatService(
            GeminiService geminiService,
            ChatMemoryService chatMemoryService,
            AppProperties properties) {
        this.geminiService = geminiService;
        this.chatMemoryService = chatMemoryService;
        this.properties = properties;
    }

    public ChatResponse chat(ChatRequest request) {
        boolean memoryEnabled = request.getMemoryEnabled() == null || request.getMemoryEnabled();
        String systemPrompt = (request.getSystemPrompt() == null || request.getSystemPrompt().isBlank())
                ? DEFAULT_SYSTEM_PROMPT
                : request.getSystemPrompt().trim();
        String userText = request.getMessage().trim();

        double temperature = request.getTemperature() != null
                ? request.getTemperature()
                : properties.getChat().getDefaultTemperature();
        int maxOutputTokens = request.getMaxOutputTokens() != null
                ? request.getMaxOutputTokens()
                : properties.getChat().getDefaultMaxOutputTokens();

        if (!memoryEnabled) {
            return executeStatelessChat(request, systemPrompt, userText, temperature, maxOutputTokens);
        }

        ChatSession session = chatMemoryService.getOrCreateSession(request.getSessionId());
        synchronized (session) {
            ChatMemory memory = session.getChatMemory();
            memory.add(SystemMessage.from(systemPrompt));
            memory.add(UserMessage.from(userText));

            GeminiService.GeminiChatResult result = geminiService.chat(
                    memory.messages(),
                    request.getModelName(),
                    temperature,
                    maxOutputTokens
            );

            memory.add(AiMessage.from(result.text()));
            session.recordDisplayMessage(ChatMessage.Role.USER, userText);
            session.recordDisplayMessage(ChatMessage.Role.AI, result.text());

            return buildResponse(
                    session.getSessionId(),
                    result,
                    temperature,
                    maxOutputTokens,
                    true,
                    memory.messages().size(),
                    systemPrompt,
                    userText,
                    session.getDisplayHistory()
            );
        }
    }

    private ChatResponse executeStatelessChat(
            ChatRequest request,
            String systemPrompt,
            String userText,
            double temperature,
            int maxOutputTokens) {
        String sessionId = (request.getSessionId() != null && !request.getSessionId().isBlank())
                ? chatMemoryService.validateSessionId(request.getSessionId())
                : "stateless";

        List<dev.langchain4j.data.message.ChatMessage> messages = List.of(
                SystemMessage.from(systemPrompt),
                UserMessage.from(userText)
        );

        GeminiService.GeminiChatResult result = geminiService.chat(
                messages,
                request.getModelName(),
                temperature,
                maxOutputTokens
        );

        Instant now = Instant.now();
        List<ChatMessage> singleTurnHistory = List.of(
                new ChatMessage(ChatMessage.Role.USER, userText, now),
                new ChatMessage(ChatMessage.Role.AI, result.text(), now)
        );

        return buildResponse(
                sessionId,
                result,
                temperature,
                maxOutputTokens,
                false,
                0,
                systemPrompt,
                userText,
                singleTurnHistory
        );
    }

    private ChatResponse buildResponse(
            String sessionId,
            GeminiService.GeminiChatResult result,
            double temperature,
            int maxOutputTokens,
            boolean memoryEnabled,
            int memoryMessageCount,
            String systemPrompt,
            String userText,
            List<ChatMessage> history) {

        Instant now = Instant.now();
        List<ChatMessage> messageRoles = new ArrayList<>();
        messageRoles.add(new ChatMessage(ChatMessage.Role.SYSTEM, systemPrompt, now));
        messageRoles.add(new ChatMessage(ChatMessage.Role.USER, userText, now));
        messageRoles.add(new ChatMessage(ChatMessage.Role.AI, result.text(), now));

        ChatResponse response = new ChatResponse();
        response.setSessionId(sessionId);
        response.setModelName(result.modelName());
        response.setAnswer(result.text());
        response.setTemperature(temperature);
        response.setMaxOutputTokens(maxOutputTokens);
        response.setMemoryEnabled(memoryEnabled);
        response.setMemoryMessageCount(memoryMessageCount);
        response.setTokenUsage(result.tokenUsage());
        response.setMessageRoles(messageRoles);
        response.setHistory(history);
        response.setTimestamp(now);
        return response;
    }
}
