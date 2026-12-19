(function () {
    const sessionInput = document.getElementById("chat-session-id");
    const newSessionBtn = document.getElementById("new-session-btn");
    const modelInput = document.getElementById("chat-model-name");
    const tempSlider = document.getElementById("chat-temperature");
    const tempDisplay = document.getElementById("temp-display");
    const maxTokensInput = document.getElementById("chat-max-tokens");
    const memoryCheckbox = document.getElementById("chat-memory-enabled");
    const systemPromptInput = document.getElementById("chat-system-prompt");
    const clearBtn = document.getElementById("clear-history-btn");
    const chatForm = document.getElementById("chat-form");
    const userInput = document.getElementById("chat-user-input");
    const sendBtn = document.getElementById("chat-send-btn");
    const chatThread = document.getElementById("chat-thread");
    const loadingBox = document.getElementById("chat-loading");
    const activeBadge = document.getElementById("active-session-badge");
    const tokenBadge = document.getElementById("token-usage-badge");

    tempSlider.addEventListener("input", () => {
        tempDisplay.textContent = tempSlider.value;
    });

    sessionInput.addEventListener("change", () => {
        activeBadge.textContent = sessionInput.value.trim() || "auto-generated";
    });

    newSessionBtn.addEventListener("click", () => {
        const id = "session-" + Math.random().toString(36).substring(2, 8);
        sessionInput.value = id;
        activeBadge.textContent = id;
        LabUI.renderChatMessages(chatThread, []);
        tokenBadge.textContent = "Token usage: new session";
        LabUI.hideAlert("chat-alert");
    });

    clearBtn.addEventListener("click", async () => {
        const sid = sessionInput.value.trim();
        if (!sid) {
            LabUI.showAlert("chat-alert", "Enter a session ID to clear.", "warning");
            return;
        }
        LabUI.hideAlert("chat-alert");
        try {
            const res = await LabUI.fetchJson("/api/chat/" + encodeURIComponent(sid), { method: "DELETE" });
            LabUI.renderChatMessages(chatThread, []);
            LabUI.showAlert("chat-alert", res.message || "Conversation history cleared.", "success");
        } catch (err) {
            LabUI.showAlert("chat-alert", err.message, "warning");
        }
    });

    chatForm.addEventListener("submit", async (e) => {
        e.preventDefault();
        LabUI.hideAlert("chat-alert");

        const message = userInput.value.trim();
        if (!message) {
            LabUI.showAlert("chat-alert", "Please enter a prompt before sending.", "warning");
            return;
        }

        const payload = {
            sessionId: sessionInput.value.trim() || null,
            message: message,
            systemPrompt: systemPromptInput.value.trim() || null,
            modelName: modelInput.value.trim() || null,
            temperature: parseFloat(tempSlider.value),
            maxOutputTokens: parseInt(maxTokensInput.value, 10),
            memoryEnabled: memoryCheckbox.checked
        };

        loadingBox.classList.remove("hidden");
        LabUI.setLoading(sendBtn, "Sending...", true, "Send Prompt");

        try {
            const data = await LabUI.fetchJson("/api/chat", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify(payload)
            });

            if (data.sessionId) {
                sessionInput.value = data.sessionId;
                activeBadge.textContent = data.sessionId;
            }
            userInput.value = "";
            LabUI.renderChatMessages(chatThread, data.history || []);
            tokenBadge.textContent = LabUI.formatTokenUsage(data.tokenUsage);
        } catch (err) {
            LabUI.showAlert("chat-alert", err.message, "danger");
        } finally {
            loadingBox.classList.add("hidden");
            LabUI.setLoading(sendBtn, "Sending...", false, "Send Prompt");
        }
    });
})();
