package com.example.langchain4jlab.config;

import dev.langchain4j.data.document.DocumentParser;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.parser.TextDocumentParser;
import dev.langchain4j.data.document.parser.apache.pdfbox.ApachePdfBoxDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.TokenCountEstimator;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.nio.charset.StandardCharsets;

/**
 * Configures core LangChain4j components: vector store, document parsers,
 * token-aware document splitter, and OpenAPI documentation metadata.
 */
@Configuration
public class LangChain4jConfig {

    @Bean
    public InMemoryEmbeddingStore<TextSegment> embeddingStore() {
        return new InMemoryEmbeddingStore<>();
    }

    @Bean
    public ApachePdfBoxDocumentParser pdfDocumentParser() {
        return ApachePdfBoxDocumentParser.builder()
                .includeMetadata(true)
                .build();
    }

    @Bean
    public TextDocumentParser textDocumentParser() {
        return new TextDocumentParser(StandardCharsets.UTF_8);
    }

    /**
     * Local deterministic token estimator (~4 characters per token) so document
     * splitting does not require external API calls during ingestion.
     */
    @Bean
    public TokenCountEstimator tokenCountEstimator() {
        return new TokenCountEstimator() {
            @Override
            public int estimateTokenCountInText(String text) {
                if (text == null || text.isEmpty()) {
                    return 0;
                }
                return Math.max(1, (int) Math.ceil(text.length() / 4.0));
            }

            @Override
            public int estimateTokenCountInMessage(ChatMessage message) {
                return message == null ? 0 : estimateTokenCountInText(message.toString());
            }

            @Override
            public int estimateTokenCountInMessages(Iterable<ChatMessage> messages) {
                int total = 0;
                if (messages != null) {
                    for (ChatMessage msg : messages) {
                        total += estimateTokenCountInMessage(msg);
                    }
                }
                return total;
            }
        };
    }

    @Bean
    public DocumentSplitter documentSplitter(AppProperties properties, TokenCountEstimator tokenCountEstimator) {
        int chunkSize = properties.getRag().getChunkSizeTokens();
        int overlap = properties.getRag().getChunkOverlapTokens();
        return DocumentSplitters.recursive(chunkSize, overlap, tokenCountEstimator);
    }

    @Bean
    public OpenAPI learningLabOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("LangChain4j Learning Lab API")
                        .version("1.0.0")
                        .description("Educational REST API demonstrating LangChain4j ChatModels, ChatMemory, Embeddings, InMemoryEmbeddingStore, and RAG with Google Gemini."));
    }
}
