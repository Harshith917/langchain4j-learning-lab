package com.example.langchain4jlab.service;

import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingSearchResult;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;

/**
 * Manages embedding generation via Gemini and vector storage/retrieval in LangChain4j's InMemoryEmbeddingStore.
 * Note: InMemoryEmbeddingStore is for educational prototyping and is rebuilt from local files on restart.
 */
@Service
public class EmbeddingService {

    private static final int EMBEDDING_BATCH_SIZE = 25;

    private final GeminiService geminiService;
    private final InMemoryEmbeddingStore<TextSegment> embeddingStore;

    public EmbeddingService(GeminiService geminiService, InMemoryEmbeddingStore<TextSegment> embeddingStore) {
        this.geminiService = geminiService;
        this.embeddingStore = embeddingStore;
    }

    /**
     * Converts document text segments into dense vector embeddings and stores them in the vector store.
     */
    public int indexSegments(List<TextSegment> segments) {
        if (segments == null || segments.isEmpty()) {
            return 0;
        }
        int totalIndexed = 0;
        for (int start = 0; start < segments.size(); start += EMBEDDING_BATCH_SIZE) {
            int end = Math.min(start + EMBEDDING_BATCH_SIZE, segments.size());
            List<TextSegment> batch = new ArrayList<>(segments.subList(start, end));
            List<Embedding> embeddings = geminiService.embedSegments(batch);
            embeddingStore.addAll(embeddings, batch);
            totalIndexed += batch.size();
        }
        return totalIndexed;
    }

    /**
     * Searches the vector store for the most semantically similar segments to the query.
     */
    public List<EmbeddingMatch<TextSegment>> search(String query, int maxResults, double minScore) {
        if (embeddingStore.isEmpty()) {
            return List.of();
        }
        Embedding queryEmbedding = geminiService.embedText(query);
        EmbeddingSearchRequest request = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
                .maxResults(maxResults)
                .minScore(minScore)
                .build();
        EmbeddingSearchResult<TextSegment> result = embeddingStore.search(request);
        return result != null && result.matches() != null ? result.matches() : List.of();
    }

    /**
     * Removes all vector entries belonging to a specific document ID.
     */
    public void removeByDocumentId(String documentId) {
        if (documentId == null || documentId.isBlank()) {
            return;
        }
        embeddingStore.removeAll(metadataKey("documentId").isEqualTo(documentId));
    }

    public int getIndexedChunkCount() {
        return embeddingStore.size();
    }

    public boolean isEmpty() {
        return embeddingStore.isEmpty();
    }
}
