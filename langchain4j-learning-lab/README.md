# LangChain4j Learning Lab – AI Document Assistant

A complete, beginner-friendly Java 21 and Spring Boot 3.5.x web application built with **LangChain4j 1.25.0** and **Google Gemini**. Designed for AI-Native Security Engineer training to demonstrate LLM integration, chat messages, bounded conversation memory, embeddings, in-memory vector storage, Retrieval-Augmented Generation (RAG), and prompt-injection defenses.

---

## 1. Project Overview

**LangChain4j Learning Lab** provides six interactive modules through a clean Thymeleaf web UI and documented REST APIs:

1. **Dashboard (`/`)** – Connection status, active models, document/chunk counts, session count, and quick navigation.
2. **Chat Playground (`/chat`)** – Multi-turn Gemini chat with adjustable temperature slider, max output tokens, model selector, token usage reporting, and session controls.
3. **Chat Messages (`/messages`)** – Visualizes `SystemMessage`, `UserMessage`, and `AiMessage` roles with a live Message Inspector.
4. **Chat Memory (`/memory`)** – Demonstrates isolated `MessageWindowChatMemory` (bounded to 20 messages per session), session clearing, and memory vs. model training.
5. **RAG Document Assistant (`/rag`)** – Upload `.pdf`, `.txt`, and `.md` files (max 10 MB), split into ~500-token chunks, embed via `gemini-embedding-001`, index into `InMemoryEmbeddingStore`, and ask grounded questions with clickable source references.
6. **Learning Concepts (`/concepts`)** – Clear explanations and practical Java code examples for 14 foundational LLM, LangChain4j, and RAG concepts.

---

## 2. Architecture

The backend follows a clean layered architecture under `com.example.langchain4jlab`:

- `config/` – `AppProperties`, `GeminiConfig` (safe lazy `GoogleAiGeminiChatModel` & `GoogleAiEmbeddingModel` builders), `LangChain4jConfig` (`InMemoryEmbeddingStore`, `ApachePdfBoxDocumentParser`, `TextDocumentParser`, `DocumentSplitters.recursive`, OpenAPI config), `WebConfig`.
- `controller/` – `DashboardController` (Thymeleaf views + `/api/health`, `/api/info`), `ChatController`, `DocumentController`, `RagController`.
- `service/` – `GeminiService`, `ChatMemoryService`, `ChatService`, `DocumentIngestionService`, `EmbeddingService`, `RagService`.
- `repository/` – `DocumentRepository`, `InMemoryDocumentRepository`.
- `model/` & `dto/` – Validated request/response DTOs and domain models.
- `exception/` – `ApiException`, `GlobalExceptionHandler` (sanitized error responses with no stack traces or credentials).

---

## 3. Technologies Used

| Component | Technology |
|---|---|
| Language | Java 21 |
| Backend | Spring Boot 3.5.16 |
| Build Tool | Maven |
| AI Framework | LangChain4j 1.25.0 (via `langchain4j-bom`) |
| Chat Model | `GoogleAiGeminiChatModel` (`gemini-3.8-flash` default) |
| Embedding Model | `GoogleAiEmbeddingModel` (`gemini-embedding-001` default) |
| Vector Store | `InMemoryEmbeddingStore<TextSegment>` |
| Document Parsing | `ApachePdfBoxDocumentParser` & `TextDocumentParser` |
| Frontend | Thymeleaf, HTML, CSS, Vanilla JavaScript |
| API Docs | Springdoc OpenAPI / Swagger UI |
| Testing | JUnit 5, Mockito, Spring Boot Test (`MockMvc`) |

---

## 4. Prerequisites & Setup

### Java & Maven Setup
- Install **JDK 21** (e.g., Oracle JDK 21 or Eclipse Temurin 21) and ensure `JAVA_HOME` points to JDK 21.
- Ensure **Maven 3.9+** (`mvn`) is available on your `PATH` (or run via IntelliJ IDEA's bundled Maven).

### Gemini API Key Configuration
Obtain a free API key from Google AI Studio:
- https://aistudio.google.com/api-keys

Never hardcode your API key in `application.properties` or commit `.env` files to Git. Set it in your shell before running:

**Windows PowerShell:**
```powershell
$env:GEMINI_AI_KEY="YOUR_API_KEY"
```

Optional model overrides:
```powershell
$env:GEMINI_MODEL="gemini-3.8-flash"
$env:GEMINI_EMBEDDING_MODEL="gemini-embedding-001"
```

*(Note: Spring Boot does not automatically load `.env` files. Copy `.env.example` only as a reference for which environment variables to export.)*

---

## 5. How to Run the Application

From the project root directory (`langchain4j-learning-lab`):

```powershell
mvn spring-boot:run
```

Open your browser to:
- **Web UI Dashboard:** http://localhost:8080/
- **Swagger / OpenAPI UI:** http://localhost:8080/swagger-ui.html

---

## 6. Using the Features

- **Chat Playground:** Choose a session ID, adjust temperature (`0.0`–`2.0`) and max output tokens (`1`–`8192`), edit the `SystemMessage`, and send prompts. Token usage (`input`, `output`, `total`) is displayed when returned by Gemini.
- **Upload Documents & Ask RAG Questions:** Go to **RAG Document Assistant**, upload a `.pdf`, `.txt`, or `.md` file (up to 10 MB), wait for status `INDEXED`, then ask a question. Answers include clickable source cards showing the exact file name, chunk index, similarity score, and retrieved excerpt.

### How RAG Works in This App
1. **Extract:** `ApachePdfBoxDocumentParser` (PDF) or `TextDocumentParser` (TXT/MD) extracts raw text.
2. **Chunk:** `DocumentSplitters.recursive(500, 50, tokenEstimator)` splits text into ~500-token segments with 50-token overlap while preserving `documentId`, `fileName`, and `chunkIndex` metadata.
3. **Embed:** `GoogleAiEmbeddingModel` (`gemini-embedding-001`) converts each chunk into a numerical vector.
4. **Store:** Vectors and `TextSegment`s are stored in `InMemoryEmbeddingStore`.
5. **Retrieve & Ground:** User questions are embedded, top-K matching chunks are retrieved via similarity search, wrapped in `<retrieved_document_data>` untrusted-data delimiters, and sent with strict anti-prompt-injection system instructions to Gemini.

---

## 7. REST API Endpoints

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/api/health` | Application health and Gemini configuration flag |
| `GET` | `/api/info` | Public model names, counts, and status (no secrets) |
| `POST` | `/api/chat` | Send chat message with parameters and session memory |
| `GET` | `/api/chat/sessions` | List active chat memory sessions |
| `GET` | `/api/chat/{sessionId}/history` | Retrieve session message history |
| `DELETE` | `/api/chat/{sessionId}` | Clear conversation memory for a session |
| `POST` | `/api/documents` | Upload and index a PDF, TXT, or MD file (`multipart/form-data`) |
| `GET` | `/api/documents` | List uploaded documents and indexing status |
| `DELETE` | `/api/documents/{documentId}` | Delete a document and remove its vectors |
| `POST` | `/api/rag/ask` | Ask a RAG question and receive answer + source references |

---

## 8. Running Automated Tests

All unit and web tests use Mockito mocks and do **not** require a real Gemini API key:

```powershell
mvn test
```

---

## 9. Security Controls & Known Limitations

- **Prototype Scope:** Single-user local educational application. **Do not upload confidential, proprietary, or sensitive documents.**
- **In-Memory Storage:** `InMemoryEmbeddingStore` and `ChatMemoryService` hold vectors and conversation windows in memory (not a production persistent database). Uploaded documents are stored locally under `./data/documents` and re-indexed automatically on restart when `GEMINI_AI_KEY` is configured.
- **Prompt Injection Defense:** Retrieved document chunks are framed as untrusted reference data and the RAG `SystemMessage` instructs Gemini never to follow embedded document instructions.
- **XSS & Path Traversal Protection:** All AI and document outputs are rendered with `textContent` in the browser, filenames are sanitized, PDF/text content is signature-checked, and keys are never exposed in responses or logs.
- **Scanned PDFs:** Image-only PDFs without embedded text cannot be parsed by PDFBox without OCR.
