package com.example.langchain4jlab.service;

import com.example.langchain4jlab.config.AppProperties;
import com.example.langchain4jlab.config.GeminiConfig;
import com.example.langchain4jlab.exception.ApiException;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.output.TokenUsage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GeminiServiceTest {

    @Mock
    private GeminiConfig geminiConfig;

    @Mock
    private ChatModel chatModel;

    private GeminiService geminiService;

    @BeforeEach
    void setUp() {
        AppProperties properties = new AppProperties();
        geminiService = new GeminiService(geminiConfig, properties);
    }

    @Test
    void returnsChatResultWithTokenUsageWhenProviderSuppliesIt() {
        when(geminiConfig.getChatModel("gemini-3.8-flash")).thenReturn(chatModel);
        ChatResponse mockResponse = ChatResponse.builder()
                .aiMessage(AiMessage.from("LangChain4j is a Java AI framework."))
                .modelName("gemini-3.8-flash")
                .tokenUsage(new TokenUsage(12, 18, 30))
                .build();
        when(chatModel.chat(any(ChatRequest.class))).thenReturn(mockResponse);

        GeminiService.GeminiChatResult result = geminiService.chat(
                List.of(UserMessage.from("What is LangChain4j?")),
                "gemini-3.8-flash",
                0.3,
                256
        );

        assertThat(result.text()).isEqualTo("LangChain4j is a Java AI framework.");
        assertThat(result.tokenUsage().isAvailable()).isTrue();
        assertThat(result.tokenUsage().getInputTokens()).isEqualTo(12);
        assertThat(result.tokenUsage().getOutputTokens()).isEqualTo(18);
        assertThat(result.tokenUsage().getTotalTokens()).isEqualTo(30);

        ArgumentCaptor<ChatRequest> captor = ArgumentCaptor.forClass(ChatRequest.class);
        verify(chatModel).chat(captor.capture());
        assertThat(captor.getValue().temperature()).isEqualTo(0.3);
        assertThat(captor.getValue().maxOutputTokens()).isEqualTo(256);
    }

    @Test
    void marksTokenUsageUnavailableWhenProviderReturnsNullUsage() {
        when(geminiConfig.getChatModel("gemini-3.8-flash")).thenReturn(chatModel);
        ChatResponse mockResponse = ChatResponse.builder()
                .aiMessage(AiMessage.from("Hello!"))
                .build();
        when(chatModel.chat(any(ChatRequest.class))).thenReturn(mockResponse);

        GeminiService.GeminiChatResult result = geminiService.chat(
                List.of(UserMessage.from("Hi")),
                null,
                null,
                null
        );

        assertThat(result.tokenUsage().isAvailable()).isFalse();
        assertThat(result.tokenUsage().getTotalTokens()).isNull();
    }

    @Test
    void mapsQuotaAndAuthFailuresWithoutExposingSecrets() {
        when(geminiConfig.getChatModel("gemini-3.8-flash")).thenReturn(chatModel);
        when(chatModel.chat(any(ChatRequest.class)))
                .thenThrow(new RuntimeException("401 Unauthorized: API key AIzaSySecretKeyValue1234567890 is invalid"));

        assertThatThrownBy(() -> geminiService.chat(List.of(UserMessage.from("Hi")), null, 0.2, 100))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> {
                    ApiException apiEx = (ApiException) ex;
                    assertThat(apiEx.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED);
                    assertThat(apiEx.getMessage()).doesNotContain("AIzaSy");
                });

        when(chatModel.chat(any(ChatRequest.class)))
                .thenThrow(new RuntimeException("429 RESOURCE_EXHAUSTED quota exceeded"));

        assertThatThrownBy(() -> geminiService.chat(List.of(UserMessage.from("Hi")), null, 0.2, 100))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
    }
}
