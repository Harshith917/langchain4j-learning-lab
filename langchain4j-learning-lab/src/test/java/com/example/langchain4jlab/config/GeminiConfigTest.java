package com.example.langchain4jlab.config;

import com.example.langchain4jlab.exception.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class GeminiConfigTest {

    @Test
    void reportsNotConfiguredWhenApiKeyIsMissingOrPlaceholder() {
        AppProperties props = new AppProperties();
        props.getGemini().setApiKey("");
        GeminiConfig config = new GeminiConfig(props);

        assertThat(config.isApiKeyConfigured()).isFalse();
        assertThatThrownBy(() -> config.getChatModel(null))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));

        props.getGemini().setApiKey("YOUR_GEMINI_API_KEY_HERE");
        assertThat(config.isApiKeyConfigured()).isFalse();
    }

    @Test
    void buildsChatAndEmbeddingModelsWhenApiKeyIsPresent() {
        AppProperties props = new AppProperties();
        props.getGemini().setApiKey("test-key-not-real-12345");
        props.getGemini().setChatModel("gemini-3.8-flash");
        props.getGemini().setEmbeddingModel("gemini-embedding-001");

        GeminiConfig config = new GeminiConfig(props);

        assertThat(config.isApiKeyConfigured()).isTrue();
        assertThat(config.getChatModel(null)).isNotNull();
        assertThat(config.getEmbeddingModel()).isNotNull();
        assertThat(config.getDefaultChatModelName()).isEqualTo("gemini-3.8-flash");
        assertThat(config.getEmbeddingModelName()).isEqualTo("gemini-embedding-001");
    }
}
