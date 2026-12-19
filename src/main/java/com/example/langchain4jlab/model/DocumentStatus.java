package com.example.langchain4jlab.model;

/**
 * Lifecycle status of an uploaded RAG document.
 */
public enum DocumentStatus {
    UPLOADED,
    PROCESSING,
    INDEXED,
    FAILED
}
