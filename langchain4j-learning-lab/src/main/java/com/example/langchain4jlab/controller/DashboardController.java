package com.example.langchain4jlab.controller;

import com.example.langchain4jlab.config.AppProperties;
import com.example.langchain4jlab.dto.AppInfoResponse;
import com.example.langchain4jlab.dto.HealthResponse;
import com.example.langchain4jlab.service.ChatMemoryService;
import com.example.langchain4jlab.service.DocumentIngestionService;
import com.example.langchain4jlab.service.EmbeddingService;
import com.example.langchain4jlab.service.GeminiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

import java.time.Instant;

/**
 * Serves Thymeleaf UI pages and public health/info REST endpoints.
 */
@Controller
@Tag(name = "Health & Info", description = "Public application health and configuration status (no secrets exposed)")
public class DashboardController {

    private final GeminiService geminiService;
    private final DocumentIngestionService documentIngestionService;
    private final EmbeddingService embeddingService;
    private final ChatMemoryService chatMemoryService;
    private final AppProperties properties;

    public DashboardController(
            GeminiService geminiService,
            DocumentIngestionService documentIngestionService,
            EmbeddingService embeddingService,
            ChatMemoryService chatMemoryService,
            AppProperties properties) {
        this.geminiService = geminiService;
        this.documentIngestionService = documentIngestionService;
        this.embeddingService = embeddingService;
        this.chatMemoryService = chatMemoryService;
        this.properties = properties;
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("activePage", "dashboard");
        model.addAttribute("info", buildAppInfo());
        return "dashboard";
    }

    @GetMapping("/chat")
    public String chatPage(Model model) {
        model.addAttribute("activePage", "chat");
        model.addAttribute("info", buildAppInfo());
        return "chat";
    }

    @GetMapping("/messages")
    public String messagesPage(Model model) {
        model.addAttribute("activePage", "messages");
        model.addAttribute("info", buildAppInfo());
        return "messages";
    }

    @GetMapping("/memory")
    public String memoryPage(Model model) {
        model.addAttribute("activePage", "memory");
        model.addAttribute("info", buildAppInfo());
        return "memory";
    }

    @GetMapping("/rag")
    public String ragPage(Model model) {
        model.addAttribute("activePage", "rag");
        model.addAttribute("info", buildAppInfo());
        return "rag";
    }

    @GetMapping("/concepts")
    public String conceptsPage(Model model) {
        model.addAttribute("activePage", "concepts");
        model.addAttribute("info", buildAppInfo());
        return "concepts";
    }

    @GetMapping("/api/health")
    @ResponseBody
    @Operation(summary = "Health check", description = "Returns application health and whether Gemini API key is configured.")
    public HealthResponse health() {
        return new HealthResponse("UP", geminiService.isConfigured(), Instant.now());
    }

    @GetMapping("/api/info")
    @ResponseBody
    @Operation(summary = "Public application info", description = "Returns active models, connection status, and runtime counts without exposing API keys.")
    public AppInfoResponse info() {
        return buildAppInfo();
    }

    private AppInfoResponse buildAppInfo() {
        boolean configured = geminiService.isConfigured();
        AppInfoResponse info = new AppInfoResponse();
        info.setAppName("LangChain4j Learning Lab");
        info.setGeminiConfigured(configured);
        info.setGeminiStatus(configured
                ? "Configured (GEMINI_AI_KEY detected)"
                : "Not Configured (set GEMINI_AI_KEY environment variable)");
        info.setChatModel(geminiService.getDefaultChatModelName());
        info.setEmbeddingModel(geminiService.getEmbeddingModelName());
        info.setUploadedDocumentsCount(documentIngestionService.countDocuments());
        info.setIndexedDocumentsCount(documentIngestionService.countIndexedDocuments());
        info.setIndexedChunksCount(embeddingService.getIndexedChunkCount());
        info.setChatSessionsCount(chatMemoryService.getActiveSessionCount());
        info.setDefaultTemperature(properties.getChat().getDefaultTemperature());
        info.setDefaultMaxOutputTokens(properties.getChat().getDefaultMaxOutputTokens());
        info.setMemoryWindowMaxMessages(chatMemoryService.getMaxMessagesWindow());
        info.setVectorStoreNote("InMemoryEmbeddingStore is active for learning; vectors are rebuilt from local files on restart.");
        return info;
    }
}
