package com.example.langchain4jlab.model;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Represents a split document chunk with preserved provenance metadata.
 */
public class DocumentChunk {

    private String documentId;
    private String fileName;
    private int chunkIndex;
    private Integer pageNumber;
    private String text;
    private Map<String, String> metadata = new LinkedHashMap<>();

    public DocumentChunk() {
    }

    public DocumentChunk(String documentId, String fileName, int chunkIndex, Integer pageNumber, String text, Map<String, String> metadata) {
        this.documentId = documentId;
        this.fileName = fileName;
        this.chunkIndex = chunkIndex;
        this.pageNumber = pageNumber;
        this.text = text;
        if (metadata != null) {
            this.metadata.putAll(metadata);
        }
    }

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }

    public String getFileName() {
        return fileName;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public int getChunkIndex() {
        return chunkIndex;
    }

    public void setChunkIndex(int chunkIndex) {
        this.chunkIndex = chunkIndex;
    }

    public Integer getPageNumber() {
        return pageNumber;
    }

    public void setPageNumber(Integer pageNumber) {
        this.pageNumber = pageNumber;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public Map<String, String> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, String> metadata) {
        this.metadata = metadata != null ? metadata : new LinkedHashMap<>();
    }
}
