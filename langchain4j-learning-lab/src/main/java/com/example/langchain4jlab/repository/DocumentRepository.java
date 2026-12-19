package com.example.langchain4jlab.repository;

import com.example.langchain4jlab.model.UploadedDocument;

import java.util.List;
import java.util.Optional;

/**
 * Persistence contract for uploaded document metadata.
 */
public interface DocumentRepository {

    UploadedDocument save(UploadedDocument document);

    Optional<UploadedDocument> findById(String documentId);

    List<UploadedDocument> findAll();

    void deleteById(String documentId);

    long count();
}
