package com.example.langchain4jlab.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request payload for POST /api/rag/ask.
 */
public class RagRequest {

    @NotBlank(message = "Question must not be blank.")
    @Size(max = 4000, message = "Question must not exceed 4000 characters.")
    private String question;

    @Min(value = 1, message = "topK must be between 1 and 20.")
    @Max(value = 20, message = "topK must be between 1 and 20.")
    private Integer topK;

    public String getQuestion() {
        return question;
    }

    public void setQuestion(String question) {
        this.question = question;
    }

    public Integer getTopK() {
        return topK;
    }

    public void setTopK(Integer topK) {
        this.topK = topK;
    }
}
