package com.example.langchain4jlab.service;

import com.example.langchain4jlab.config.AppProperties;
import com.example.langchain4jlab.exception.ApiException;
import com.example.langchain4jlab.model.DocumentChunk;
import com.example.langchain4jlab.model.DocumentStatus;
import com.example.langchain4jlab.model.UploadedDocument;
import com.example.langchain4jlab.repository.DocumentRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.parser.TextDocumentParser;
import dev.langchain4j.data.document.parser.apache.pdfbox.ApachePdfBoxDocumentParser;
import dev.langchain4j.data.segment.TextSegment;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Handles secure document upload, validation, parsing (PDF/TXT/MD),
 * token-aware chunking, embedding indexing, deletion, and startup index rebuild.
 */
@Service
public class DocumentIngestionService {

    private static final Logger log = LoggerFactory.getLogger(DocumentIngestionService.class);

    public static final long MAX_FILE_SIZE_BYTES = 10L * 1024L * 1024L;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "txt", "md");
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of(
            "application/pdf",
            "text/plain",
            "text/markdown",
            "text/x-markdown",
            "application/octet-stream"
    );
    private static final Pattern SAFE_ID_PATTERN = Pattern.compile("^[A-Za-z0-9-]+$");

    private final AppProperties properties;
    private final DocumentRepository documentRepository;
    private final ApachePdfBoxDocumentParser pdfParser;
    private final TextDocumentParser textParser;
    private final DocumentSplitter documentSplitter;
    private final EmbeddingService embeddingService;
    private final GeminiService geminiService;
    private final ObjectMapper objectMapper;
    private final Path storageRoot;

    public DocumentIngestionService(
            AppProperties properties,
            DocumentRepository documentRepository,
            ApachePdfBoxDocumentParser pdfParser,
            TextDocumentParser textParser,
            DocumentSplitter documentSplitter,
            EmbeddingService embeddingService,
            GeminiService geminiService,
            ObjectMapper objectMapper) {
        this.properties = properties;
        this.documentRepository = documentRepository;
        this.pdfParser = pdfParser;
        this.textParser = textParser;
        this.documentSplitter = documentSplitter;
        this.embeddingService = embeddingService;
        this.geminiService = geminiService;
        this.objectMapper = objectMapper;
        this.storageRoot = Paths.get(properties.getRag().getStorageDir()).toAbsolutePath().normalize();
    }

    /**
     * Rebuilds the in-memory vector index from locally persisted uploaded files on application startup.
     */
    @EventListener(ApplicationReadyEvent.class)
    public void rebuildIndexOnStartup() {
        try {
            Files.createDirectories(storageRoot);
            List<Path> metaFiles = new ArrayList<>();
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(storageRoot, "*.meta.json")) {
                for (Path p : stream) {
                    metaFiles.add(p);
                }
            }
            if (metaFiles.isEmpty()) {
                return;
            }
            log.info("Found {} persisted document(s) in local storage; rebuilding index...", metaFiles.size());
            for (Path metaPath : metaFiles) {
                try {
                    UploadedDocument doc = objectMapper.readValue(metaPath.toFile(), UploadedDocument.class);
                    Path dataPath = resolveSafeStoragePath(doc.getStoredFileName());
                    if (!Files.exists(dataPath)) {
                        doc.setStatus(DocumentStatus.FAILED);
                        doc.setErrorMessage("Persisted document file is missing from local storage.");
                        documentRepository.save(doc);
                        continue;
                    }
                    doc.setStatus(DocumentStatus.UPLOADED);
                    doc.setErrorMessage(null);
                    documentRepository.save(doc);

                    if (!geminiService.isConfigured()) {
                        doc.setErrorMessage("Awaiting indexing: configure GEMINI_AI_KEY and re-upload or restart.");
                        documentRepository.save(doc);
                        continue;
                    }
                    parseChunkAndIndex(doc, dataPath);
                } catch (Exception ex) {
                    log.warn("Failed to restore persisted document from {}: {}", metaPath.getFileName(), ex.getMessage());
                }
            }
        } catch (IOException ex) {
            log.warn("Could not initialize document storage directory {}: {}", storageRoot, ex.getMessage());
        }
    }

    /**
     * Validates, persists, parses, chunks, and indexes a newly uploaded document.
     */
    public UploadedDocument ingest(MultipartFile file) {
        validateFile(file);

        String originalName = sanitizeFileName(file.getOriginalFilename());
        String extension = getExtension(originalName);
        String documentId = UUID.randomUUID().toString();
        String storedFileName = documentId + "__" + originalName;

        UploadedDocument doc = new UploadedDocument();
        doc.setDocumentId(documentId);
        doc.setFileName(originalName);
        doc.setStoredFileName(storedFileName);
        doc.setContentType(resolveSafeContentType(file.getContentType(), extension));
        doc.setSizeBytes(file.getSize());
        doc.setStatus(DocumentStatus.UPLOADED);
        doc.setUploadedAt(Instant.now());
        documentRepository.save(doc);

        Path targetPath;
        try {
            Files.createDirectories(storageRoot);
            targetPath = resolveSafeStoragePath(storedFileName);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, targetPath, StandardCopyOption.REPLACE_EXISTING);
            }
            validateStoredContent(targetPath, extension);
            persistMetadata(doc);
        } catch (ApiException ex) {
            cleanupFilesSilently(documentId, storedFileName);
            documentRepository.deleteById(documentId);
            throw ex;
        } catch (IOException ex) {
            cleanupFilesSilently(documentId, storedFileName);
            documentRepository.deleteById(documentId);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to store uploaded document safely.");
        }

        return parseChunkAndIndex(doc, targetPath);
    }

    public List<UploadedDocument> listDocuments() {
        return documentRepository.findAll();
    }

    public long countDocuments() {
        return documentRepository.count();
    }

    public long countIndexedDocuments() {
        return documentRepository.findAll().stream()
                .filter(d -> d.getStatus() == DocumentStatus.INDEXED)
                .count();
    }

    /**
     * Deletes a document from the vector index, repository, and local disk.
     */
    public void deleteDocument(String documentId) {
        if (documentId == null || !SAFE_ID_PATTERN.matcher(documentId.trim()).matches()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid document ID.");
        }
        String cleanId = documentId.trim();
        UploadedDocument doc = documentRepository.findById(cleanId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Document '" + cleanId + "' was not found."));

        embeddingService.removeByDocumentId(cleanId);
        cleanupFilesSilently(cleanId, doc.getStoredFileName());
        documentRepository.deleteById(cleanId);
    }

    /**
     * Parses a file with LangChain4j parsers, splits into chunks with metadata, and stores embeddings.
     */
    protected UploadedDocument parseChunkAndIndex(UploadedDocument doc, Path filePath) {
        doc.setStatus(DocumentStatus.PROCESSING);
        doc.setErrorMessage(null);
        documentRepository.save(doc);
        persistMetadataQuietly(doc);

        try {
            Document parsedDocument = parseDocument(filePath, getExtension(doc.getFileName()));
            String rawText = parsedDocument != null ? parsedDocument.text() : null;
            if (rawText == null || rawText.isBlank()) {
                throw new ApiException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "No readable text could be extracted from '" + doc.getFileName() + "'. Empty or image-only files are not supported."
                );
            }

            Map<String, String> docMetadata = extractSafeMetadata(parsedDocument.metadata());
            doc.setMetadata(docMetadata);

            List<DocumentChunk> chunks = splitDocumentWithMetadata(doc.getDocumentId(), doc.getFileName(), parsedDocument);
            if (chunks.isEmpty()) {
                throw new ApiException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "Document '" + doc.getFileName() + "' produced no indexable text chunks."
                );
            }

            List<TextSegment> segments = new ArrayList<>(chunks.size());
            for (DocumentChunk chunk : chunks) {
                Metadata segMeta = Metadata.from(chunk.getMetadata());
                segments.add(TextSegment.from(chunk.getText(), segMeta));
            }

            // Ensure old vectors for this document ID are removed before re-indexing
            embeddingService.removeByDocumentId(doc.getDocumentId());
            int indexedCount = embeddingService.indexSegments(segments);

            doc.setChunkCount(indexedCount);
            doc.setStatus(DocumentStatus.INDEXED);
            doc.setErrorMessage(null);
            documentRepository.save(doc);
            persistMetadataQuietly(doc);
            return doc;
        } catch (ApiException ex) {
            doc.setStatus(DocumentStatus.FAILED);
            doc.setChunkCount(0);
            doc.setErrorMessage(ex.getMessage());
            documentRepository.save(doc);
            persistMetadataQuietly(doc);
            throw ex;
        } catch (Exception ex) {
            String safeMessage = "Failed to parse or index document '" + doc.getFileName() + "'.";
            log.warn("Document indexing failed for {}: {}", doc.getDocumentId(), ex.getMessage());
            doc.setStatus(DocumentStatus.FAILED);
            doc.setChunkCount(0);
            doc.setErrorMessage(safeMessage);
            documentRepository.save(doc);
            persistMetadataQuietly(doc);
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, safeMessage);
        }
    }

    public List<DocumentChunk> splitDocumentWithMetadata(String documentId, String fileName, Document parsedDocument) {
        List<TextSegment> rawSegments = documentSplitter.split(parsedDocument);
        List<DocumentChunk> chunks = new ArrayList<>(rawSegments.size());
        for (int i = 0; i < rawSegments.size(); i++) {
            TextSegment segment = rawSegments.get(i);
            String text = segment.text() != null ? segment.text().trim() : "";
            if (text.isEmpty()) {
                continue;
            }
            Map<String, String> meta = extractSafeMetadata(segment.metadata());
            meta.put("documentId", documentId);
            meta.put("fileName", fileName);
            meta.put("chunkIndex", String.valueOf(i));

            Integer pageNumber = parseOptionalPageNumber(segment.metadata());
            if (pageNumber != null) {
                meta.put("pageNumber", String.valueOf(pageNumber));
            }

            chunks.add(new DocumentChunk(documentId, fileName, i, pageNumber, text, meta));
        }
        return chunks;
    }

    protected Document parseDocument(Path filePath, String extension) throws IOException {
        try (InputStream inputStream = Files.newInputStream(filePath)) {
            if ("pdf".equals(extension)) {
                return pdfParser.parse(inputStream);
            }
            return textParser.parse(inputStream);
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Please select a non-empty PDF, TXT, or MD file to upload.");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "File size exceeds the 10 MB limit.");
        }
        String sanitizedName = sanitizeFileName(file.getOriginalFilename());
        String extension = getExtension(sanitizedName);
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported file extension. Only .pdf, .txt, and .md files are allowed.");
        }
        String contentType = file.getContentType();
        if (contentType != null && !contentType.isBlank()) {
            String normalizedType = contentType.toLowerCase(Locale.ROOT).split(";")[0].trim();
            if (!ALLOWED_CONTENT_TYPES.contains(normalizedType)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Unsupported content type: " + normalizedType);
            }
        }
    }

    private void validateStoredContent(Path path, String extension) throws IOException {
        byte[] header = new byte[512];
        int read;
        try (InputStream in = Files.newInputStream(path)) {
            read = in.read(header);
        }
        if (read <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Uploaded file is empty.");
        }
        if ("pdf".equals(extension)) {
            String magic = new String(header, 0, Math.min(read, 5), StandardCharsets.US_ASCII);
            if (!"%PDF-".equals(magic)) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid PDF file signature. The file does not appear to be a valid PDF.");
            }
        } else {
            for (int i = 0; i < read; i++) {
                if (header[i] == 0) {
                    throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid text/markdown file: binary content detected.");
                }
            }
        }
    }

    /**
     * Strips path separators and unsafe characters to prevent path traversal attacks.
     */
    public String sanitizeFileName(String rawFilename) {
        if (rawFilename == null || rawFilename.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "File name must not be blank.");
        }
        if (rawFilename.contains("..")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid file name: path traversal sequences are not allowed.");
        }
        String baseName = Paths.get(rawFilename.replace('\\', '/')).getFileName().toString().trim();
        if (baseName.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid file name.");
        }
        String cleaned = baseName.replaceAll("[^A-Za-z0-9._-]", "_");
        if (cleaned.length() > 150) {
            String ext = getExtension(cleaned);
            String stem = cleaned.substring(0, Math.min(cleaned.length(), 140));
            cleaned = ext.isEmpty() ? stem : stem + "." + ext;
        }
        return cleaned;
    }

    private String getExtension(String fileName) {
        int lastDot = fileName.lastIndexOf('.');
        if (lastDot < 0 || lastDot == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(lastDot + 1).toLowerCase(Locale.ROOT);
    }

    private String resolveSafeContentType(String suppliedType, String extension) {
        if (suppliedType != null && !suppliedType.isBlank() && !"application/octet-stream".equalsIgnoreCase(suppliedType)) {
            return suppliedType.split(";")[0].trim();
        }
        return switch (extension) {
            case "pdf" -> "application/pdf";
            case "md" -> "text/markdown";
            default -> "text/plain";
        };
    }

    private Path resolveSafeStoragePath(String fileName) {
        Path resolved = storageRoot.resolve(fileName).normalize();
        if (!resolved.startsWith(storageRoot)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Blocked unsafe file path.");
        }
        return resolved;
    }

    private void persistMetadata(UploadedDocument doc) throws IOException {
        Path metaPath = resolveSafeStoragePath(doc.getDocumentId() + ".meta.json");
        objectMapper.writerWithDefaultPrettyPrinter().writeValue(metaPath.toFile(), doc);
    }

    private void persistMetadataQuietly(UploadedDocument doc) {
        try {
            persistMetadata(doc);
        } catch (IOException ex) {
            log.warn("Could not persist metadata for document {}: {}", doc.getDocumentId(), ex.getMessage());
        }
    }

    private void cleanupFilesSilently(String documentId, String storedFileName) {
        try {
            if (storedFileName != null && !storedFileName.isBlank()) {
                Files.deleteIfExists(resolveSafeStoragePath(storedFileName));
            }
            Files.deleteIfExists(resolveSafeStoragePath(documentId + ".meta.json"));
        } catch (IOException ex) {
            log.warn("Could not clean up stored files for {}: {}", documentId, ex.getMessage());
        }
    }

    private Map<String, String> extractSafeMetadata(Metadata metadata) {
        Map<String, String> map = new LinkedHashMap<>();
        if (metadata == null) {
            return map;
        }
        for (Map.Entry<String, Object> entry : metadata.toMap().entrySet()) {
            if (entry.getKey() != null && entry.getValue() != null) {
                map.put(entry.getKey(), String.valueOf(entry.getValue()));
            }
        }
        return map;
    }

    private Integer parseOptionalPageNumber(Metadata metadata) {
        if (metadata == null) {
            return null;
        }
        for (String key : List.of("page_number", "pageNumber", "page")) {
            Object val = metadata.toMap().get(key);
            if (val != null) {
                try {
                    int parsed = Integer.parseInt(String.valueOf(val).trim());
                    if (parsed > 0) {
                        return parsed;
                    }
                } catch (NumberFormatException ignored) {
                    // Do not invent page numbers when parser cannot provide a valid integer.
                }
            }
        }
        return null;
    }
}
