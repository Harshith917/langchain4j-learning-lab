package com.example.langchain4jlab.service;

import com.example.langchain4jlab.config.AppProperties;
import com.example.langchain4jlab.config.GeminiConfig;
import com.example.langchain4jlab.exception.ApiException;
import com.example.langchain4jlab.model.TokenUsageInfo;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.request.ChatRequestParameters;
import dev.langchain4j.model.chat.response.ChatResponse;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatRequestParameters;
import dev.langchain4j.model.output.Response;
import dev.langchain4j.model.output.TokenUsage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

/**
 * Facade over LangChain4j's GoogleAiGeminiChatModel and GoogleAiEmbeddingModel.
 * Translates provider errors into safe, user-friendly ApiExceptions without exposing secrets.
 */
@Service
public class GeminiService {

    private static final Logger log = LoggerFactory.getLogger(GeminiService.class);

    private final GeminiConfig geminiConfig;
    private final AppProperties properties;

    public GeminiService(GeminiConfig geminiConfig, AppProperties properties) {
        this.geminiConfig = geminiConfig;
        this.properties = properties;
    }

    public boolean isConfigured() {
        return geminiConfig.isApiKeyConfigured();
    }

    public String getDefaultChatModelName() {
        return geminiConfig.getDefaultChatModelName();
    }

    public String getEmbeddingModelName() {
        return geminiConfig.getEmbeddingModelName();
    }

    /**
     * Executes a chat completion against Google Gemini using LangChain4j ChatRequest/ChatResponse.
     */
    public GeminiChatResult chat(
            List<ChatMessage> messages,
            String requestedModelName,
            Double requestedTemperature,
            Integer requestedMaxOutputTokens) {

        String modelName = (requestedModelName == null || requestedModelName.isBlank())
                ? properties.getGemini().getChatModel()
                : requestedModelName.trim();
        double temperature = requestedTemperature != null
                ? requestedTemperature
                : properties.getChat().getDefaultTemperature();
        int maxOutputTokens = requestedMaxOutputTokens != null
                ? requestedMaxOutputTokens
                : properties.getChat().getDefaultMaxOutputTokens();

        validateParameters(temperature, maxOutputTokens);

        ChatModel chatModel = geminiConfig.getChatModel(modelName);
        ChatRequestParameters requestParameters = GoogleAiGeminiChatRequestParameters.builder()
                .modelName(modelName)
                .temperature(temperature)
                .maxOutputTokens(maxOutputTokens)
                .build();

        ChatRequest chatRequest = ChatRequest.builder()
                .messages(messages)
                .parameters(requestParameters)
                .build();

        try {
            ChatResponse response = chatModel.chat(chatRequest);
            if (response == null || response.aiMessage() == null || response.aiMessage().text() == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Gemini returned an empty response.");
            }
            TokenUsageInfo tokenUsage = extractTokenUsage(response.tokenUsage());
            String resolvedModel = response.modelName() != null && !response.modelName().isBlank()
                    ? response.modelName()
                    : modelName;
            return new GeminiChatResult(response.aiMessage().text(), resolvedModel, tokenUsage);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw mapProviderException("Gemini chat request failed", ex);
        }
    }

    public Embedding embedText(String text) {
        EmbeddingModel embeddingModel = geminiConfig.getEmbeddingModel();
        try {
            Response<Embedding> response = embeddingModel.embed(text);
            if (response == null || response.content() == null) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Embedding model returned an empty vector.");
            }
            return response.content();
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw mapProviderException("Embedding generation failed", ex);
        }
    }

    public List<Embedding> embedSegments(List<TextSegment> segments) {
        EmbeddingModel embeddingModel = geminiConfig.getEmbeddingModel();
        try {
            Response<List<Embedding>> response = embeddingModel.embedAll(segments);
            if (response == null || response.content() == null || response.content().size() != segments.size()) {
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Embedding model returned incomplete vector results.");
            }
            return response.content();
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception ex) {
            throw mapProviderException("Batch embedding generation failed", ex);
        }
    }

    private void validateParameters(double temperature, int maxOutputTokens) {
        if (temperature < 0.0 || temperature > 2.0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Temperature must be between 0.0 and 2.0.");
        }
        if (maxOutputTokens < 1 || maxOutputTokens > 8192) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Maximum output tokens must be between 1 and 8192.");
        }
    }

    private TokenUsageInfo extractTokenUsage(TokenUsage usage) {
        if (usage == null) {
            return TokenUsageInfo.unavailable();
        }
        return TokenUsageInfo.of(
                usage.inputTokenCount(),
                usage.outputTokenCount(),
                usage.totalTokenCount()
        );
    }

    private ApiException mapProviderException(String prefix, Exception ex) {
        String raw = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
        String lower = raw.toLowerCase(Locale.ROOT);
        log.warn("{}: {}", prefix, sanitizeForLog(raw));

        if (lower.contains("api key") || lower.contains("unauthorized") || lower.contains("401")
                || lower.contains("403") || lower.contains("permission_denied") || lower.contains("unauthenticated")) {
            return new ApiException(
                    HttpStatus.UNAUTHORIZED,
                    "Gemini API authentication failed. Please verify that GEMINI_AI_KEY is valid."
            );
        }
        if (lower.contains("429") || lower.contains("quota") || lower.contains("resource_exhausted")
                || lower.contains("rate limit")) {
            return new ApiException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Gemini API quota or rate limit was exceeded. Please wait briefly and try again."
            );
        }
        if (lower.contains("not_found") || lower.contains("404") || lower.contains("is not found")) {
            return new ApiException(
                    HttpStatus.BAD_REQUEST,
                    "The selected Gemini model is unavailable or not supported for this endpoint."
            );
        }
        if (lower.contains("timeout") || lower.contains("timed out") || lower.contains("connect")
                || lower.contains("unknownhost") || lower.contains("unavailable")) {
            return new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Unable to reach the Gemini API service right now. Please check your network connection and retry."
            );
        }
        return new ApiException(
                HttpStatus.BAD_GATEWAY,
                prefix + ". Please verify your Gemini configuration and try again."
        );
    }

    private String sanitizeForLog(String raw) {
        return raw.replaceAll("AIza[0-9A-Za-z_-]{15,}", "[REDACTED_KEY]");
    }

    public record GeminiChatResult(String text, String modelName, TokenUsageInfo tokenUsage) {
    }
}
