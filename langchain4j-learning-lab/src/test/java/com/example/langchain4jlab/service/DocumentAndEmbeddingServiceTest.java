package com.example.langchain4jlab.service;

import com.example.langchain4jlab.config.AppProperties;
import com.example.langchain4jlab.config.LangChain4jConfig;
import com.example.langchain4jlab.exception.ApiException;
import com.example.langchain4jlab.model.DocumentStatus;
import com.example.langchain4jlab.model.UploadedDocument;
import com.example.langchain4jlab.repository.InMemoryDocumentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DocumentAndEmbeddingServiceTest {

    @TempDir
    Path tempDir;

    @Mock
    private GeminiService geminiService;

    private InMemoryEmbeddingStore<TextSegment> embeddingStore;
    private EmbeddingService embeddingService;
    private DocumentIngestionService ingestionService;

    @BeforeEach
    void setUp() {
        AppProperties props = new AppProperties();
        props.getRag().setStorageDir(tempDir.toString());
        props.getRag().setChunkSizeTokens(60);
        props.getRag().setChunkOverlapTokens(10);

        LangChain4jConfig lcConfig = new LangChain4jConfig();
        embeddingStore = lcConfig.embeddingStore();
        embeddingService = new EmbeddingService(geminiService, embeddingStore);

        ObjectMapper mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);

        ingestionService = new DocumentIngestionService(
                props,
                new InMemoryDocumentRepository(),
                lcConfig.pdfDocumentParser(),
                lcConfig.textDocumentParser(),
                lcConfig.documentSplitter(props, lcConfig.tokenCountEstimator()),
                embeddingService,
                geminiService,
                mapper
        );

        lenient().when(geminiService.embedSegments(anyList())).thenAnswer(invocation -> {
            List<TextSegment> segs = invocation.getArgument(0);
            return segs.stream()
                    .map(s -> deterministicVector(s.text()))
                    .toList();
        });
        lenient().when(geminiService.embedText(anyString())).thenAnswer(invocation ->
                deterministicVector(invocation.getArgument(0)));
    }

    @Test
    void rejectsInvalidExtensionsTraversalAndFakePdf() {
        MockMultipartFile exeFile = new MockMultipartFile("file", "payload.exe", "application/octet-stream", "MZ".getBytes());
        assertThatThrownBy(() -> ingestionService.ingest(exeFile))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getStatus()).isEqualTo(HttpStatus.BAD_REQUEST));

        MockMultipartFile traversal = new MockMultipartFile("file", "../../secret.txt", "text/plain", "hello".getBytes());
        assertThatThrownBy(() -> ingestionService.ingest(traversal))
                .isInstanceOf(ApiException.class);

        MockMultipartFile fakePdf = new MockMultipartFile("file", "fake.pdf", "application/pdf", "not a pdf".getBytes());
        assertThatThrownBy(() -> ingestionService.ingest(fakePdf))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).getMessage()).contains("Invalid PDF"));
    }

    @Test
    void parsesChunksIndexesRetrievesAndDeletesTextDocument() {
        String longContent = ("SQL Injection occurs when untrusted user input is concatenated directly into SQL queries. "
                + "Use parameterized PreparedStatements to prevent SQL injection vulnerabilities. ").repeat(8);
        MockMultipartFile txt = new MockMultipartFile(
                "file",
                "java-security.md",
                "text/markdown",
                longContent.getBytes(StandardCharsets.UTF_8)
        );

        UploadedDocument doc = ingestionService.ingest(txt);
        assertThat(doc.getStatus()).isEqualTo(DocumentStatus.INDEXED);
        assertThat(doc.getChunkCount()).isGreaterThan(1);
        assertThat(embeddingService.getIndexedChunkCount()).isEqualTo(doc.getChunkCount());

        List<EmbeddingMatch<TextSegment>> matches = embeddingService.search("SQL Injection", 3, 0.0);
        assertThat(matches).isNotEmpty();
        assertThat(matches.get(0).embedded().metadata().getString("fileName")).isEqualTo("java-security.md");
        assertThat(matches.get(0).embedded().metadata().getString("documentId")).isEqualTo(doc.getDocumentId());
        assertThat(matches.get(0).embedded().metadata().getString("chunkIndex")).isNotNull();

        ingestionService.deleteDocument(doc.getDocumentId());
        assertThat(embeddingService.getIndexedChunkCount()).isZero();
        assertThat(ingestionService.countDocuments()).isZero();
    }

    @Test
    void parsesAndIndexesRealPdfDocument() throws Exception {
        byte[] pdfBytes;
        try (PDDocument pdf = new PDDocument()) {
            PDPage page = new PDPage();
            pdf.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(pdf, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 12);
                cs.newLineAtOffset(50, 700);
                cs.showText("Cross-Site Scripting XSS happens when untrusted HTML is rendered in the browser.");
                cs.endText();
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            pdf.save(out);
            pdfBytes = out.toByteArray();
        }

        MockMultipartFile pdfFile = new MockMultipartFile("file", "owasp.pdf", "application/pdf", pdfBytes);
        UploadedDocument doc = ingestionService.ingest(pdfFile);

        assertThat(doc.getStatus()).isEqualTo(DocumentStatus.INDEXED);
        assertThat(doc.getChunkCount()).isEqualTo(1);
    }

    private Embedding deterministicVector(String text) {
        String lower = text == null ? "" : text.toLowerCase();
        float f0 = lower.contains("sql") ? 0.9f : 0.1f;
        float f1 = lower.contains("xss") ? 0.9f : 0.1f;
        float f2 = 0.2f;
        return Embedding.from(new float[]{f0, f1, f2});
    }
}
