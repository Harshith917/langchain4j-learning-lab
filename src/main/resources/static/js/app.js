/**
 * Shared safe DOM and API helpers for LangChain4j Learning Lab.
 * All dynamic AI responses and document text are rendered with textContent (never innerHTML)
 * to prevent XSS from untrusted document content or model outputs.
 */
window.LabUI = (function () {
    function toggleSidebar() {
        const sidebar = document.getElementById("sidebar");
        if (sidebar) {
            sidebar.classList.toggle("open");
        }
    }

    function showAlert(containerId, message, type) {
        const el = document.getElementById(containerId);
        if (!el) return;
        el.className = "alert alert-" + (type || "info");
        el.textContent = message;
        el.classList.remove("hidden");
    }

    function hideAlert(containerId) {
        const el = document.getElementById(containerId);
        if (!el) return;
        el.classList.add("hidden");
        el.textContent = "";
    }

    function setLoading(buttonEl, loadingText, isLoading, defaultText) {
        if (!buttonEl) return;
        buttonEl.disabled = isLoading;
        buttonEl.textContent = isLoading ? loadingText : defaultText;
    }

    async function fetchJson(url, options) {
        const response = await fetch(url, options);
        const contentType = response.headers.get("content-type") || "";
        let data = null;
        if (contentType.includes("application/json")) {
            data = await response.json();
        } else {
            const text = await response.text();
            data = { message: text || ("HTTP " + response.status) };
        }
        if (!response.ok) {
            let msg = (data && data.message) ? data.message : ("Request failed (" + response.status + ")");
            if (data && data.validationErrors) {
                const details = Object.entries(data.validationErrors)
                    .map(([k, v]) => k + ": " + v)
                    .join("; ");
                if (details) {
                    msg = msg + " — " + details;
                }
            }
            throw new Error(msg);
        }
        return data;
    }

    function renderChatMessages(container, messages) {
        container.replaceChildren();
        if (!messages || messages.length === 0) {
            const empty = document.createElement("div");
            empty.className = "card-subtitle";
            empty.textContent = "No messages yet. Start a conversation below.";
            container.appendChild(empty);
            return;
        }
        for (const msg of messages) {
            const role = (msg.role || "AI").toLowerCase();
            const bubble = document.createElement("div");
            bubble.className = "chat-bubble " + (role === "user" ? "user" : "ai");

            const roleLabel = document.createElement("div");
            roleLabel.className = "chat-bubble-role";
            roleLabel.textContent = role === "user" ? "UserMessage" : (role === "system" ? "SystemMessage" : "AiMessage");

            const body = document.createElement("div");
            body.textContent = msg.content || "";

            bubble.appendChild(roleLabel);
            bubble.appendChild(body);
            container.appendChild(bubble);
        }
        container.scrollTop = container.scrollHeight;
    }

    function formatTokenUsage(usage) {
        if (!usage || !usage.available) {
            return "Token usage: Unavailable (not returned by provider)";
        }
        const inTok = usage.inputTokens != null ? usage.inputTokens : "N/A";
        const outTok = usage.outputTokens != null ? usage.outputTokens : "N/A";
        const totalTok = usage.totalTokens != null ? usage.totalTokens : "N/A";
        return "Input: " + inTok + " | Output: " + outTok + " | Total: " + totalTok;
    }

    function formatBytes(bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + " KB";
        return (bytes / (1024 * 1024)).toFixed(2) + " MB";
    }

    return {
        toggleSidebar,
        showAlert,
        hideAlert,
        setLoading,
        fetchJson,
        renderChatMessages,
        formatTokenUsage,
        formatBytes
    };
})();
