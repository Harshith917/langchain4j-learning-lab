package com.example.langchain4jlab.repository;

import com.example.langchain4jlab.model.UploadedDocument;
import org.springframework.stereotype.Repository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe in-memory repository for tracking uploaded document metadata and status.
 */
@Repository
public class InMemoryDocumentRepository implements DocumentRepository {

    private final Map<String, UploadedDocument> store = new ConcurrentHashMap<>();

    @Override
    public UploadedDocument save(UploadedDocument document) {
        store.put(document.getDocumentId(), document);
        return document;
    }

    @Override
    public Optional<UploadedDocument> findById(String documentId) {
        return Optional.ofNullable(store.get(documentId));
    }

    @Override
    public List<UploadedDocument> findAll() {
        List<UploadedDocument> docs = new ArrayList<>(store.values());
        docs.sort(Comparator.comparing(UploadedDocument::getUploadedAt,
                Comparator.nullsLast(Comparator.reverseOrder())));
        return docs;
    }

    @Override
    public void deleteById(String documentId) {
        store.remove(documentId);
    }

    @Override
    public long count() {
        return store.size();
    }
}
