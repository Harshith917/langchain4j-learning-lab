package com.example.langchain4jlab.config;

import com.example.langchain4jlab.exception.ApiException;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.googleai.GoogleAiEmbeddingModel;
import dev.langchain4j.model.googleai.GoogleAiGeminiChatModel;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Configures and provides Google Gemini ChatModel and EmbeddingModel instances
 * using LangChain4j builders while keeping API keys strictly server-side.
 */
@Configuration
public class GeminiConfig {

    private final AppProperties properties;
    private final Map<String, ChatModel> chatModelCache = new ConcurrentHashMap<>();
    private volatile EmbeddingModel cachedEmbeddingModel;

    public GeminiConfig(AppProperties properties) {
        this.properties = properties;
    }

    /**
     * Checks whether a non-blank Gemini API key is configured.
     * Never returns or logs the key value.
     */
    public boolean isApiKeyConfigured() {
        String key = properties.getGemini().getApiKey();
        return key != null && !key.isBlank() && !"YOUR_GEMINI_API_KEY_HERE".equals(key);
    }

    public String getDefaultChatModelName() {
        return properties.getGemini().getChatModel();
    }

    public String getEmbeddingModelName() {
        return properties.getGemini().getEmbeddingModel();
    }

    /**
     * Returns a configured GoogleAiGeminiChatModel for the given model identifier.
     */
    public ChatModel getChatModel(String modelName) {
        ensureConfigured();
        String targetModel = (modelName == null || modelName.isBlank())
                ? properties.getGemini().getChatModel()
                : modelName.trim();

        return chatModelCache.computeIfAbsent(targetModel, this::buildChatModel);
    }

    /**
     * Returns the configured GoogleAiEmbeddingModel instance.
     */
    public EmbeddingModel getEmbeddingModel() {
        ensureConfigured();
        if (cachedEmbeddingModel == null) {
            synchronized (this) {
                if (cachedEmbeddingModel == null) {
                    cachedEmbeddingModel = buildEmbeddingModel();
                }
            }
        }
        return cachedEmbeddingModel;
    }

    protected ChatModel buildChatModel(String modelName) {
        return GoogleAiGeminiChatModel.builder()
                .apiKey(properties.getGemini().getApiKey())
                .modelName(modelName)
                .temperature(properties.getChat().getDefaultTemperature())
                .maxOutputTokens(properties.getChat().getDefaultMaxOutputTokens())
                .timeout(Duration.ofSeconds(properties.getGemini().getTimeoutSeconds()))
                .maxRetries(properties.getGemini().getMaxRetries())
                .build();
    }

    protected EmbeddingModel buildEmbeddingModel() {
        return GoogleAiEmbeddingModel.builder()
                .apiKey(properties.getGemini().getApiKey())
                .modelName(properties.getGemini().getEmbeddingModel())
                .timeout(Duration.ofSeconds(properties.getGemini().getTimeoutSeconds()))
                .maxRetries(properties.getGemini().getMaxRetries())
                .build();
    }

    private void ensureConfigured() {
        if (!isApiKeyConfigured()) {
            throw new ApiException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "Gemini API key is not configured. Set the GEMINI_AI_KEY environment variable from Google AI Studio (https://aistudio.google.com/api-keys) and restart the application."
            );
        }
    }
}
