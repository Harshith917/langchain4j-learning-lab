package com.example.langchain4jlab.dto;

/**
 * Grounded citation reference returned alongside a RAG answer.
 */
public class SourceReference {

    private String documentId;
    private String fileName;
    private Integer chunkIndex;
    private Integer pageNumber;
    private String excerpt;
    private double score;

    public SourceReference() {
    }

    public SourceReference(String documentId, String fileName, Integer chunkIndex, Integer pageNumber, String excerpt, double score) {
        this.documentId = documentId;
        this.fileName = fileName;
        this.chunkIndex = chunkIndex;
        this.pageNumber = pageNumber;
        this.excerpt = excerpt;
        this.score = score;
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

    public Integer getChunkIndex() {
        return chunkIndex;
    }

    public void setChunkIndex(Integer chunkIndex) {
        this.chunkIndex = chunkIndex;
    }

    public Integer getPageNumber() {
        return pageNumber;
    }

    public void setPageNumber(Integer pageNumber) {
        this.pageNumber = pageNumber;
    }

    public String getExcerpt() {
        return excerpt;
    }

    public void setExcerpt(String excerpt) {
        this.excerpt = excerpt;
    }

    public double getScore() {
        return score;
    }

    public void setScore(double score) {
        this.score = score;
    }
}
