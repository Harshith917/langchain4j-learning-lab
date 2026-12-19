(function () {
    const uploadForm = document.getElementById("upload-form");
    const fileInput = document.getElementById("doc-file-input");
    const uploadBtn = document.getElementById("upload-btn");
    const uploadProgress = document.getElementById("upload-progress");

    const ragForm = document.getElementById("rag-form");
    const questionInput = document.getElementById("rag-question");
    const topKInput = document.getElementById("rag-topk");
    const askBtn = document.getElementById("rag-ask-btn");
    const ragLoading = document.getElementById("rag-loading");

    const resultSection = document.getElementById("rag-result-section");
    const contextBadge = document.getElementById("rag-context-badge");
    const tokenBadge = document.getElementById("rag-token-badge");
    const answerBox = document.getElementById("rag-answer-box");
    const sourcesList = document.getElementById("rag-sources-list");

    const docsBody = document.getElementById("documents-table-body");
    const refreshDocsBtn = document.getElementById("refresh-docs-btn");

    function statusBadge(status) {
        const span = document.createElement("span");
        span.className = "badge ";
        if (status === "INDEXED") span.className += "badge-success";
        else if (status === "FAILED") span.className += "badge-danger";
        else if (status === "PROCESSING") span.className += "badge-warning";
        else span.className += "badge-neutral";
        span.textContent = status;
        return span;
    }

    async function loadDocuments() {
        try {
            const docs = await LabUI.fetchJson("/api/documents");
            docsBody.replaceChildren();
            if (!docs || docs.length === 0) {
                const tr = document.createElement("tr");
                const td = document.createElement("td");
                td.colSpan = 6;
                td.className = "card-subtitle";
                td.textContent = "No documents uploaded yet. Upload a PDF, TXT, or MD file above.";
                tr.appendChild(td);
                docsBody.appendChild(tr);
                return;
            }

            for (const doc of docs) {
                const tr = document.createElement("tr");

                const tdName = document.createElement("td");
                const nameStrong = document.createElement("strong");
                nameStrong.textContent = doc.fileName;
                tdName.appendChild(nameStrong);
                if (doc.errorMessage) {
                    const errNote = document.createElement("div");
                    errNote.style.fontSize = "0.78rem";
                    errNote.style.color = "#dc2626";
                    errNote.textContent = doc.errorMessage;
                    tdName.appendChild(errNote);
                }

                const tdType = document.createElement("td");
                tdType.textContent = doc.contentType || "";

                const tdSize = document.createElement("td");
                tdSize.textContent = LabUI.formatBytes(doc.sizeBytes || 0);

                const tdStatus = document.createElement("td");
                tdStatus.appendChild(statusBadge(doc.status));

                const tdChunks = document.createElement("td");
                tdChunks.textContent = String(doc.chunkCount != null ? doc.chunkCount : 0);

                const tdAct = document.createElement("td");
                const delBtn = document.createElement("button");
                delBtn.type = "button";
                delBtn.className = "btn btn-danger btn-sm";
                delBtn.textContent = "Delete";
                delBtn.addEventListener("click", () => deleteDocument(doc.documentId, doc.fileName));
                tdAct.appendChild(delBtn);

                tr.appendChild(tdName);
                tr.appendChild(tdType);
                tr.appendChild(tdSize);
                tr.appendChild(tdStatus);
                tr.appendChild(tdChunks);
                tr.appendChild(tdAct);
                docsBody.appendChild(tr);
            }
        } catch (err) {
            LabUI.showAlert("rag-alert", err.message, "danger");
        }
    }

    async function deleteDocument(documentId, fileName) {
        LabUI.hideAlert("rag-alert");
        try {
            await LabUI.fetchJson("/api/documents/" + encodeURIComponent(documentId), { method: "DELETE" });
            LabUI.showAlert("rag-alert", "Deleted '" + fileName + "' and removed its vectors from InMemoryEmbeddingStore.", "success");
            await loadDocuments();
        } catch (err) {
            LabUI.showAlert("rag-alert", err.message, "danger");
        }
    }

    uploadForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        LabUI.hideAlert("rag-alert");

        const file = fileInput.files && fileInput.files[0];
        if (!file) {
            LabUI.showAlert("rag-alert", "Please select a .pdf, .txt, or .md file first.", "warning");
            return;
        }
        if (file.size > 10 * 1024 * 1024) {
            LabUI.showAlert("rag-alert", "Selected file exceeds the 10 MB upload limit.", "danger");
            return;
        }

        const formData = new FormData();
        formData.append("file", file);

        uploadProgress.classList.remove("hidden");
        LabUI.setLoading(uploadBtn, "Uploading & Indexing...", true, "Upload & Index Document");

        try {
            const doc = await LabUI.fetchJson("/api/documents", {
                method: "POST",
                body: formData
            });
            fileInput.value = "";
            LabUI.showAlert("rag-alert", "Indexed '" + doc.fileName + "' (" + doc.chunkCount + " chunks).", "success");
        } catch (err) {
            LabUI.showAlert("rag-alert", err.message, "danger");
        } finally {
            uploadProgress.classList.add("hidden");
            LabUI.setLoading(uploadBtn, "Uploading & Indexing...", false, "Upload & Index Document");
            await loadDocuments();
        }
    });

    function renderSources(sources) {
        sourcesList.replaceChildren();
        if (!sources || sources.length === 0) {
            const empty = document.createElement("div");
            empty.className = "card-subtitle";
            empty.textContent = "No matching document chunks met the similarity threshold.";
            sourcesList.appendChild(empty);
            return;
        }

        for (const src of sources) {
            const card = document.createElement("div");
            card.className = "source-card";

            const header = document.createElement("div");
            header.className = "source-card-header";

            const title = document.createElement("span");
            let metaText = src.fileName || "unknown";
            if (src.chunkIndex != null) {
                metaText += " • Chunk " + src.chunkIndex;
            }
            if (src.pageNumber != null) {
                metaText += " • Page " + src.pageNumber;
            }
            title.textContent = metaText;

            const scoreBadge = document.createElement("span");
            scoreBadge.className = "badge badge-primary";
            scoreBadge.textContent = "Similarity: " + Number(src.score).toFixed(4);

            header.appendChild(title);
            header.appendChild(scoreBadge);

            const excerpt = document.createElement("div");
            excerpt.className = "source-excerpt collapsed";
            excerpt.textContent = src.excerpt || "";

            card.appendChild(header);
            card.appendChild(excerpt);
            card.addEventListener("click", () => {
                excerpt.classList.toggle("collapsed");
            });
            sourcesList.appendChild(card);
        }
    }

    ragForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        LabUI.hideAlert("rag-alert");

        const question = questionInput.value.trim();
        if (!question) {
            LabUI.showAlert("rag-alert", "Please enter a question to ask about your documents.", "warning");
            return;
        }

        const topK = parseInt(topKInput.value, 10) || 5;
        ragLoading.classList.remove("hidden");
        LabUI.setLoading(askBtn, "Searching & Answering...", true, "Ask Document Assistant");

        try {
            const res = await LabUI.fetchJson("/api/rag/ask", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({ question, topK })
            });

            resultSection.classList.remove("hidden");
            answerBox.textContent = res.answer || "";
            tokenBadge.textContent = LabUI.formatTokenUsage(res.tokenUsage);

            if (res.sufficientContext) {
                contextBadge.className = "badge badge-success";
                contextBadge.textContent = "Grounded (" + (res.sources ? res.sources.length : 0) + " sources)";
            } else {
                contextBadge.className = "badge badge-warning";
                contextBadge.textContent = "Insufficient Context";
            }

            renderSources(res.sources || []);
        } catch (err) {
            LabUI.showAlert("rag-alert", err.message, "danger");
        } finally {
            ragLoading.classList.add("hidden");
            LabUI.setLoading(askBtn, "Searching & Answering...", false, "Ask Document Assistant");
        }
    });

    refreshDocsBtn.addEventListener("click", loadDocuments);
    loadDocuments();
})();
