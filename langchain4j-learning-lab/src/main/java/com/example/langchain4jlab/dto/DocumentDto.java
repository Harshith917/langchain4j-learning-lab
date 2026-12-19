package com.example.langchain4jlab.dto;

import com.example.langchain4jlab.model.DocumentStatus;
import com.example.langchain4jlab.model.UploadedDocument;

import java.time.Instant;
import java.util.Map;

/**
 * Safe public representation of an uploaded document (excludes internal filesystem paths).
 */
public class DocumentDto {

    private String documentId;
    private String fileName;
    private String contentType;
    private long sizeBytes;
    private DocumentStatus status;
    private int chunkCount;
    private String errorMessage;
    private Instant uploadedAt;
    private Map<String, String> metadata;

    public static DocumentDto from(UploadedDocument doc) {
        DocumentDto dto = new DocumentDto();
        dto.setDocumentId(doc.getDocumentId());
        dto.setFileName(doc.getFileName());
        dto.setContentType(doc.getContentType());
        dto.setSizeBytes(doc.getSizeBytes());
        dto.setStatus(doc.getStatus());
        dto.setChunkCount(doc.getChunkCount());
        dto.setErrorMessage(doc.getErrorMessage());
        dto.setUploadedAt(doc.getUploadedAt());
        dto.setMetadata(doc.getMetadata());
        return dto;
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

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    public DocumentStatus getStatus() {
        return status;
    }

    public void setStatus(DocumentStatus status) {
        this.status = status;
    }

    public int getChunkCount() {
        return chunkCount;
    }

    public void setChunkCount(int chunkCount) {
        this.chunkCount = chunkCount;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Instant getUploadedAt() {
        return uploadedAt;
    }

    public void setUploadedAt(Instant uploadedAt) {
        this.uploadedAt = uploadedAt;
    }

    public Map<String, String> getMetadata() {
        return metadata;
    }

    public void setMetadata(Map<String, String> metadata) {
        this.metadata = metadata;
    }
}
