package com.example.langchain4jlab.controller;

import com.example.langchain4jlab.config.AppProperties;
import com.example.langchain4jlab.dto.ChatResponse;
import com.example.langchain4jlab.exception.ApiException;
import com.example.langchain4jlab.exception.GlobalExceptionHandler;
import com.example.langchain4jlab.model.TokenUsageInfo;
import com.example.langchain4jlab.service.ChatMemoryService;
import com.example.langchain4jlab.service.ChatService;
import com.example.langchain4jlab.service.DocumentIngestionService;
import com.example.langchain4jlab.service.EmbeddingService;
import com.example.langchain4jlab.service.GeminiService;
import com.example.langchain4jlab.service.RagService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = {
        DashboardController.class,
        ChatController.class,
        DocumentController.class,
        RagController.class
})
@Import(GlobalExceptionHandler.class)
class ApiControllersWebTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private GeminiService geminiService;

    @MockitoBean
    private ChatService chatService;

    @MockitoBean
    private ChatMemoryService chatMemoryService;

    @MockitoBean
    private DocumentIngestionService documentIngestionService;

    @MockitoBean
    private EmbeddingService embeddingService;

    @MockitoBean
    private RagService ragService;

    @Test
    void healthAndInfoEndpointsNeverExposeSecrets() throws Exception {
        when(geminiService.isConfigured()).thenReturn(true);
        when(geminiService.getDefaultChatModelName()).thenReturn("gemini-3.8-flash");
        when(geminiService.getEmbeddingModelName()).thenReturn("gemini-embedding-001");

        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.geminiConfigured").value(true));

        mockMvc.perform(get("/api/info"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.appName").value("LangChain4j Learning Lab"))
                .andExpect(jsonPath("$.chatModel").value("gemini-3.8-flash"))
                .andExpect(jsonPath("$.embeddingModel").value("gemini-embedding-001"));
    }

    @Test
    void validatesChatRequestParameters() throws Exception {
        String invalidBody = """
                {
                  "sessionId": "bad/session",
                  "message": "",
                  "temperature": 3.5,
                  "maxOutputTokens": 0
                }
                """;

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors.message").exists())
                .andExpect(jsonPath("$.validationErrors.temperature").exists())
                .andExpect(jsonPath("$.validationErrors.maxOutputTokens").exists());
    }

    @Test
    void handlesChatAndClearMemoryEndpoints() throws Exception {
        ChatResponse mockRes = new ChatResponse();
        mockRes.setSessionId("s-1");
        mockRes.setAnswer("Hello from Gemini");
        mockRes.setTokenUsage(TokenUsageInfo.unavailable());
        mockRes.setMessageRoles(List.of());
        mockRes.setHistory(List.of());
        mockRes.setTimestamp(Instant.now());

        when(chatService.chat(any())).thenReturn(mockRes);
        doNothing().when(chatMemoryService).clearSession("s-1");

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "sessionId": "s-1",
                                  "message": "Explain LangChain4j",
                                  "temperature": 0.2,
                                  "maxOutputTokens": 512,
                                  "memoryEnabled": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sessionId").value("s-1"))
                .andExpect(jsonPath("$.answer").value("Hello from Gemini"));

        mockMvc.perform(delete("/api/chat/s-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cleared").value(true));
    }

    @Test
    void handlesApiExceptionsSafely() throws Exception {
        doThrow(new ApiException(HttpStatus.NOT_FOUND, "Document 'missing' was not found."))
                .when(documentIngestionService).deleteDocument("missing");

        mockMvc.perform(delete("/api/documents/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Document 'missing' was not found."))
                .andExpect(jsonPath("$.status").value(404));
    }
}
