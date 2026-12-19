(function () {
    const systemInput = document.getElementById("insp-system");
    const userInput = document.getElementById("insp-user");
    const runBtn = document.getElementById("inspect-run-btn");
    const tbody = document.getElementById("inspector-table-body");

    function badgeForRole(role) {
        const span = document.createElement("span");
        if (role === "SYSTEM") {
            span.className = "badge badge-primary";
        } else if (role === "USER") {
            span.className = "badge badge-success";
        } else {
            span.className = "badge badge-neutral";
        }
        span.textContent = role;
        return span;
    }

    function typeNameForRole(role) {
        if (role === "SYSTEM") return "SystemMessage";
        if (role === "USER") return "UserMessage";
        return "AiMessage";
    }

    runBtn.addEventListener("click", async () => {
        LabUI.hideAlert("inspector-alert");
        const message = userInput.value.trim();
        if (!message) {
            LabUI.showAlert("inspector-alert", "Please enter a UserMessage prompt.", "warning");
            return;
        }

        LabUI.setLoading(runBtn, "Inspecting...", true, "Send & Inspect Message Flow");
        try {
            const data = await LabUI.fetchJson("/api/chat", {
                method: "POST",
                headers: { "Content-Type": "application/json" },
                body: JSON.stringify({
                    message: message,
                    systemPrompt: systemInput.value.trim(),
                    memoryEnabled: false
                })
            });

            tbody.replaceChildren();
            const roles = data.messageRoles || [];
            for (const item of roles) {
                const tr = document.createElement("tr");

                const tdType = document.createElement("td");
                const code = document.createElement("code");
                code.textContent = typeNameForRole(item.role);
                tdType.appendChild(code);

                const tdRole = document.createElement("td");
                tdRole.appendChild(badgeForRole(item.role));

                const tdContent = document.createElement("td");
                tdContent.style.whiteSpace = "pre-wrap";
                tdContent.textContent = item.content || "";

                tr.appendChild(tdType);
                tr.appendChild(tdRole);
                tr.appendChild(tdContent);
                tbody.appendChild(tr);
            }
            LabUI.showAlert("inspector-alert", "Inspected live ChatRequest -> ChatResponse (" + LabUI.formatTokenUsage(data.tokenUsage) + ")", "success");
        } catch (err) {
            LabUI.showAlert("inspector-alert", err.message, "danger");
        } finally {
            LabUI.setLoading(runBtn, "Inspecting...", false, "Send & Inspect Message Flow");
        }
    });
})();
