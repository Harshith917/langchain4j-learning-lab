package com.example.langchain4jlab.controller;

import com.example.langchain4jlab.dto.DocumentDto;
import com.example.langchain4jlab.model.UploadedDocument;
import com.example.langchain4jlab.service.DocumentIngestionService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * REST endpoints for uploading, listing, and deleting RAG documents.
 */
@RestController
@RequestMapping("/api/documents")
@Tag(name = "Documents", description = "Upload PDF/TXT/MD documents, inspect indexing status, and delete documents from the vector index")
public class DocumentController {

    private final DocumentIngestionService documentIngestionService;

    public DocumentController(DocumentIngestionService documentIngestionService) {
        this.documentIngestionService = documentIngestionService;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Operation(summary = "Upload and index a document", description = "Accepts a PDF, TXT, or MD file (up to 10 MB), extracts text, splits into chunks, generates Gemini embeddings, and indexes in InMemoryEmbeddingStore.")
    public ResponseEntity<DocumentDto> uploadDocument(@RequestParam("file") MultipartFile file) {
        UploadedDocument ingested = documentIngestionService.ingest(file);
        return ResponseEntity.status(HttpStatus.CREATED).body(DocumentDto.from(ingested));
    }

    @GetMapping
    @Operation(summary = "List uploaded documents", description = "Returns all uploaded documents with their processing/indexing status and chunk counts.")
    public List<DocumentDto> listDocuments() {
        return documentIngestionService.listDocuments().stream()
                .map(DocumentDto::from)
                .toList();
    }

    @DeleteMapping("/{documentId}")
    @Operation(summary = "Delete a document", description = "Deletes the document, local file, and all associated vector entries from InMemoryEmbeddingStore.")
    public Map<String, Object> deleteDocument(@PathVariable String documentId) {
        documentIngestionService.deleteDocument(documentId);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("documentId", documentId);
        result.put("deleted", true);
        result.put("message", "Document and associated vector embeddings deleted.");
        return result;
    }
}
