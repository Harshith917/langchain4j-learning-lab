package com.example.langchain4jlab.service;

import com.example.langchain4jlab.config.AppProperties;
import com.example.langchain4jlab.dto.ChatRequest;
import com.example.langchain4jlab.dto.ChatResponse;
import com.example.langchain4jlab.exception.ApiException;
import com.example.langchain4jlab.model.ChatMessage;
import com.example.langchain4jlab.model.ChatSession;
import com.example.langchain4jlab.model.TokenUsageInfo;
import dev.langchain4j.data.message.UserMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ChatMemoryAndServiceTest {

    @Mock
    private GeminiService geminiService;

    private ChatMemoryService memoryService;
    private ChatService chatService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getChat().getMemory().setMaxMessages(20);
        memoryService = new ChatMemoryService(props);
        chatService = new ChatService(geminiService, memoryService, props);
    }

    @Test
    void enforcesSessionIsolationAndBoundedWindow() {
        ChatSession alpha = memoryService.getOrCreateSession("session-alpha");
        ChatSession beta = memoryService.getOrCreateSession("session-beta");

        for (int i = 1; i <= 25; i++) {
            alpha.getChatMemory().add(UserMessage.from("Alpha message " + i));
        }
        beta.getChatMemory().add(UserMessage.from("Beta only message"));

        assertThat(alpha.getChatMemory().messages()).hasSizeLessThanOrEqualTo(20);
        assertThat(beta.getChatMemory().messages()).hasSize(1);
        assertThat(memoryService.getActiveSessionCount()).isEqualTo(2);
    }

    @Test
    void clearsSessionAndRejectsInvalidOrMissingSessionIds() {
        memoryService.getOrCreateSession("session-one");
        memoryService.clearSession("session-one");

        assertThatThrownBy(() -> memoryService.getExistingSession("session-one"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> memoryService.validateSessionId("bad/../session"))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));
    }

    @Test
    void chatServiceReturnsMessageRolesAndUpdatesMemory() {
        when(geminiService.chat(anyList(), any(), any(), any()))
                .thenReturn(new GeminiService.GeminiChatResult(
                        "Nice to meet you, Harshith.",
                        "gemini-3.8-flash",
                        TokenUsageInfo.of(10, 8, 18)
                ));

        ChatRequest req = new ChatRequest();
        req.setSessionId("harshith-session");
        req.setMessage("My name is Harshith.");
        req.setSystemPrompt("You are a Java tutor.");
        req.setTemperature(0.2);
        req.setMaxOutputTokens(512);
        req.setMemoryEnabled(true);

        ChatResponse response = chatService.chat(req);

        assertThat(response.getSessionId()).isEqualTo("harshith-session");
        assertThat(response.getAnswer()).isEqualTo("Nice to meet you, Harshith.");
        assertThat(response.getMessageRoles()).extracting(ChatMessage::getRole)
                .containsExactly(ChatMessage.Role.SYSTEM, ChatMessage.Role.USER, ChatMessage.Role.AI);
        assertThat(response.getMemoryMessageCount()).isEqualTo(3);
    }
}
