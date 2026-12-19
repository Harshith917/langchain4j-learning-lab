(function () {
    const sessionInput = document.getElementById("mem-session-id");
    const messageInput = document.getElementById("mem-message");
    const sendBtn = document.getElementById("mem-send-btn");
    const clearBtn = document.getElementById("mem-clear-btn");
    const refreshBtn = document.getElementById("mem-refresh-btn");
    const thread = document.getElementById("mem-thread");
    const sessionsBody = document.getElementById("sessions-table-body");

    document.getElementById("preset-alpha-btn").addEventListener("click", () => {
        sessionInput.value = "session-alpha";
        loadSessionHistory("session-alpha");
    });

    document.getElementById("preset-beta-btn").addEventListener("click", () => {
        sessionInput.value = "session-beta";
        loadSessionHistory("session-beta");
    });

    async function loadSessions() {
        try {
            const list = await LabUI.fetchJson("/api/chat/sessions");
            sessionsBody.replaceChildren();
            if (!list || list.length === 0) {
                const tr = document.createElement("tr");
                const td = document.createElement("td");
                td.colSpan = 3;
                td.className = "card-subtitle";
                td.textContent = "No active chat sessions yet.";
                tr.appendChild(td);
                sessionsBody.appendChild(tr);
                return;
            }

            for (const s of list) {
                const tr = document.createElement("tr");

                const tdId = document.createElement("td");
                const code = document.createElement("code");
                code.textContent = s.sessionId;
                tdId.appendChild(code);

                const tdCount = document.createElement("td");
                tdCount.textContent = s.memoryWindowMessages + " in window (" + s.totalMessages + " total)";

                const tdAct = document.createElement("td");
                const viewBtn = document.createElement("button");
                viewBtn.type = "button";
                viewBtn.className = "btn btn-secondary btn-sm";
                viewBtn.textContent = "Inspect";
                viewBtn.addEventListener("click", () => {
                    sessionInput.value = s.sessionId;
                    loadSessionHistory(s.sessionId);
                });

                const delBtn = document.createElement("button");
                delBtn.type = "button";
                delBtn.className = "btn btn-danger btn-sm";
                delBtn.style.marginLeft = "0.4rem";
                delBtn.textContent = "Clear";
                delBtn.addEventListener("click", () => clearSession(s.sessionId));

                tdAct.appendChild(viewBtn);
                tdAct.appendChild(delBtn);
                tr.appendChild(tdId);
                tr.appendChild(tdCount);
                tr.appendChild(tdAct);
                sessionsBody.appendChild(tr);
            }
        } catch (err) {
            LabUI.showAlert("memory-alert", err.message, "danger");
        }
    }

    async function loadSessionHistory(sid) {
        LabUI.hideAlert("memory-alert");
        try {
            const data = await LabUI.fetchJson("/api/chat/" + encodeURIComponent(sid) + "/history");
            LabUI.renderChatMessages(thread, data.history || []);
        } catch (err) {
            LabUI.renderChatMessages(thread, []);
        }
    }

    async function clearSession(sid) {
        LabUI.hideAlert("memory-alert");
        try {
            const res = await LabUI.fetchJson("/api/chat/" + encodeURIComponent(sid), { method: "DELETE" });
            LabUI.showAlert("memory-alert", res.message, "success");
            if (sessionInput.value.trim() === sid) {
                LabUI.renderChatMessages(thread, []);
            }
            await loadSessions();
        } catch (err) {
            LabUI.showAlert("memory-alert", err.message, "warning");
        }
    }

    sendBtn.addEventListener("click", async () => {
        LabUI.hideAlert("memory-alert");
        const sid = sessionInput.value.trim();
        const msg = messageInput.value.trim();
        if (!sid || !msg) {
            LabUI.showAlert("memory-alert", "Both session ID and message are required.", "warning");
            return;
        }
        LabUI.setLoading(sendBtn, "Sending...", true, "Send to Session");
        try {
            const data = await LabUI.fetchJson("/api/chat", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({
                    sessionId: sid,
                    message: msg,
                    memoryEnabled: true
                })
            });
            messageInput.value = "";
            LabUI.renderChatMessages(thread, data.history || []);
            await loadSessions();
        } catch (err) {
            LabUI.showAlert("memory-alert", err.message, "danger");
        } finally {
            LabUI.setLoading(sendBtn, "Sending...", false, "Send to Session");
        }
    });

    clearBtn.addEventListener("click", () => {
        const sid = sessionInput.value.trim();
        if (!sid) {
            LabUI.showAlert("memory-alert", "Enter a session ID to clear.", "warning");
            return;
        }
        clearSession(sid);
    });

    refreshBtn.addEventListener("click", loadSessions);

    document.getElementById("test-invalid-session-btn").addEventListener("click", async () => {
        try {
            await LabUI.fetchJson("/api/chat/expired-nonexistent-session/history");
        } catch (err) {
            LabUI.showAlert("memory-alert", "Safe error handling verified: " + err.message, "info");
        }
    });

    loadSessions();
})();
