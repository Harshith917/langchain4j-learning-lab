package com.example.langchain4jlab.controller;

import com.example.langchain4jlab.dto.RagRequest;
import com.example.langchain4jlab.dto.RagResponse;
import com.example.langchain4jlab.service.RagService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST endpoint for Retrieval-Augmented Generation (RAG) question answering.
 */
@RestController
@RequestMapping("/api/rag")
@Tag(name = "RAG Assistant", description = "Ask grounded questions over uploaded documents and inspect retrieved source references")
public class RagController {

    private final RagService ragService;

    public RagController(RagService ragService) {
        this.ragService = ragService;
    }

    @PostMapping("/ask")
    @Operation(summary = "Ask a RAG question", description = "Embeds the question, retrieves top-K relevant document chunks, constructs a prompt-injection-safe prompt, and returns a grounded Gemini answer with source references.")
    public RagResponse ask(@Valid @RequestBody RagRequest request) {
        return ragService.ask(request);
    }
}
