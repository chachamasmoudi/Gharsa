document.addEventListener("DOMContentLoaded", async () => {
    const API = window.GharsaAPI;
    const $ = id => document.getElementById(id);
    if (!API?.getToken()) {
        location.href = "index.html";
        return;
    }

    $("logoutButton").onclick = API.logout;

    const SENSOR_LABELS = {
        SOIL_MOISTURE: "Humidité du sol",
        SOIL_TEMPERATURE: "Température du sol",
        AIR_HUMIDITY: "Humidité de l'air",
        LIGHT_INTENSITY: "Luminosité"
    };

    const SENSOR_UNITS = {
        SOIL_MOISTURE: "%",
        SOIL_TEMPERATURE: "°C",
        AIR_HUMIDITY: "%",
        LIGHT_INTENSITY: "lux"
    };

    let historyPage = 1;
    let historyTotalPages = 1;
    let pendingAlertId = null;

    const esc = v => String(v ?? "").replace(/[&<>"']/g, c => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    }[c]));

    const showMessage = (text, isError = true) => {
        const el = $("alertMessage");
        el.textContent = text;
        el.className = `module-message${isError ? "" : " is-success"}`;
        el.hidden = false;
    };

    const hideMessage = () => {
        $("alertMessage").hidden = true;
    };

    const formatDate = value => {
        if (!value) return "—";
        const date = new Date(value);
        if (Number.isNaN(date.getTime())) return String(value);
        return new Intl.DateTimeFormat("fr-FR", {
            dateStyle: "short",
            timeStyle: "medium"
        }).format(date);
    };

    const formatSensor = (sensorType, value) => {
        const label = SENSOR_LABELS[sensorType] || sensorType;
        const unit = SENSOR_UNITS[sensorType] || "";
        const valText = Number.isFinite(Number(value)) ? `${Number(value).toFixed(1)} ${unit}`.trim() : "";
        return { label, code: sensorType, valText };
    };

    // Severity badge (determined by backend analysis rules, never manually editable)
    const renderLevelBadge = level => {
        const norm = String(level || "").toUpperCase();
        if (norm === "CRITICAL") {
            return `<span class="alert-badge level-critical">CRITICAL</span>`;
        }
        if (norm === "WARNING") {
            return `<span class="alert-badge level-warning">WARNING</span>`;
        }
        return `<span class="alert-badge level-info">${esc(norm || "INFO")}</span>`;
    };

    // User-facing notification status (visually distinct from severity)
    const renderNotificationStatus = backendStatus => {
        if (backendStatus === "OPEN") {
            return `<span class="notif-status is-unread">Non lue</span>`;
        }
        return `<span class="notif-status is-handled">Traitée</span>`;
    };

    const updateSummaryCounters = summarySource => {
        const openCount = Number(summarySource?.openCount ?? 0);
        const closedCount = Number(summarySource?.closedCount ?? 0);
        const criticalOpenCount = Number(summarySource?.criticalOpenCount ?? 0);
        $("total").textContent = String(openCount + closedCount);
        $("open").textContent = String(openCount);
        $("criticalOpen").textContent = String(criticalOpenCount);
        $("closed").textContent = String(closedCount);
        $("unreadBadge").textContent = `${openCount} non lue${openCount > 1 ? "s" : ""}`;
        $("historyBadge").textContent = `${closedCount} traitée${closedCount > 1 ? "s" : ""}`;
    };

    const renderUnreadSection = unreadItems => {
        const rows = Array.isArray(unreadItems) ? unreadItems : [];
        $("unreadBody").innerHTML = rows.map(x => {
            const sensor = formatSensor(x.sensorType, x.value);
            const isBusy = pendingAlertId === x.id;
            const isCritical = String(x.level || "").toUpperCase() === "CRITICAL";
            const updatedLine = x.updatedAt && x.updatedAt !== x.openedAt
                ? `<div class="alert-date-sub">Mise à jour : ${esc(formatDate(x.updatedAt))}</div>`
                : "";

            return `<tr class="${isCritical ? "alert-row-critical" : "alert-row-warning"}">
                <td>${renderLevelBadge(x.level)}</td>
                <td>
                    <div class="alert-sensor-name">${esc(sensor.label)}</div>
                    <div class="alert-sensor-meta">${esc(sensor.code)}${sensor.valText ? ` · ${esc(sensor.valText)}` : ""}</div>
                </td>
                <td class="alert-message-cell">
                    <div class="alert-message-text">${esc(x.message)}</div>
                    ${x.recommendation ? `<div class="alert-recommendation">${esc(x.recommendation)}</div>` : ""}
                </td>
                <td>${renderNotificationStatus(x.status)}</td>
                <td class="alert-date-cell">
                    <div>${esc(formatDate(x.openedAt))}</div>
                    ${updatedLine}
                </td>
                <td>
                    <button
                        type="button"
                        class="module-button alert-btn-close"
                        data-alert-id="${x.id}"
                        ${isBusy ? "disabled" : ""}
                    >${isBusy ? "Traitement…" : "Marquer comme traitée"}</button>
                </td>
            </tr>`;
        }).join("");

        const empty = rows.length === 0;
        $("unreadTableWrap").hidden = empty;
        $("unreadEmpty").hidden = !empty;
    };

    const renderHistorySection = pageData => {
        const rows = Array.isArray(pageData?.items) ? pageData.items : [];
        historyPage = Number(pageData?.page ?? 1);
        historyTotalPages = Number(pageData?.totalPages ?? 1);
        const pageSize = Number(pageData?.size ?? 10);
        const totalItems = Number(pageData?.totalItems ?? 0);

        $("historyBody").innerHTML = rows.map(x => {
            const sensor = formatSensor(x.sensorType, x.value);
            return `<tr>
                <td>${renderLevelBadge(x.level)}</td>
                <td>
                    <div class="alert-sensor-name">${esc(sensor.label)}</div>
                    <div class="alert-sensor-meta">${esc(sensor.code)}${sensor.valText ? ` · ${esc(sensor.valText)}` : ""}</div>
                </td>
                <td class="alert-message-cell">
                    <div class="alert-message-text">${esc(x.message)}</div>
                    ${x.recommendation ? `<div class="alert-recommendation">${esc(x.recommendation)}</div>` : ""}
                </td>
                <td>${renderNotificationStatus(x.status)}</td>
                <td class="alert-date-cell">
                    <div>Ouverte : ${esc(formatDate(x.openedAt))}</div>
                    <div class="alert-date-sub">Traitée : ${esc(formatDate(x.closedAt))}</div>
                </td>
            </tr>`;
        }).join("");

        const empty = rows.length === 0;
        $("historyTableWrap").hidden = empty;
        $("historyEmpty").hidden = !empty;

        $("historyPagination").hidden = totalItems === 0;
        $("prevPageBtn").disabled = historyPage <= 1;
        $("nextPageBtn").disabled = historyPage >= historyTotalPages;
        $("paginationInfo").textContent =
            `Page ${historyPage} sur ${historyTotalPages} — ${pageSize} alertes par page (${totalItems} au total)`;
    };

    const getHistoryFilters = () => ({
        status: "CLOSED",
        level: $("levelFilter").value,
        sensorType: $("sensorFilter").value,
        from: $("fromFilter").value,
        to: $("toFilter").value,
        page: historyPage,
        size: Number($("pageSizeSelect").value) || 10
    });

    async function loadUnreadAndSummary(plotId) {
        const openPage = await API.getAlertHistory(plotId, { status: "OPEN", page: 1, size: 50 });
        updateSummaryCounters(openPage);
        renderUnreadSection(openPage.items);
    }

    async function loadHistory(plotId) {
        $("historyLoading").hidden = false;
        try {
            const pageData = await API.getAlertHistory(plotId, getHistoryFilters());
            updateSummaryCounters(pageData);
            renderHistorySection(pageData);
        } finally {
            $("historyLoading").hidden = true;
        }
    }

    async function loadAll() {
        const plotId = $("plotSelect").value;
        if (!plotId) {
            updateSummaryCounters({ openCount: 0, closedCount: 0, criticalOpenCount: 0 });
            renderUnreadSection([]);
            renderHistorySection({ items: [], page: 1, totalPages: 1, size: 10, totalItems: 0 });
            return;
        }

        hideMessage();
        $("unreadLoading").hidden = false;
        $("historyLoading").hidden = false;

        try {
            const [openPage, historyData] = await Promise.all([
                API.getAlertHistory(plotId, { status: "OPEN", page: 1, size: 50 }),
                API.getAlertHistory(plotId, getHistoryFilters())
            ]);
            updateSummaryCounters(historyData);
            renderUnreadSection(openPage.items);
            renderHistorySection(historyData);
        } catch (e) {
            showMessage(e.message || "Impossible de charger les alertes.");
        } finally {
            $("unreadLoading").hidden = true;
            $("historyLoading").hidden = true;
        }
    }

    // Explicit user handling action: OPEN -> CLOSED
    $("unreadBody").addEventListener("click", async e => {
        const button = e.target.closest("button[data-alert-id]");
        if (!button || pendingAlertId !== null) return;

        const plotId = $("plotSelect").value;
        const alertId = Number(button.dataset.alertId);
        if (!plotId || !alertId) return;

        pendingAlertId = alertId;
        button.disabled = true;
        button.textContent = "Traitement…";
        hideMessage();

        try {
            await API.updateAlertStatus(plotId, alertId, "CLOSED");
            await loadAll();
            showMessage("Alerte marquée comme traitée et déplacée dans l'historique.", false);
        } catch (err) {
            button.disabled = false;
            button.textContent = "Marquer comme traitée";
            showMessage(err.message || "Impossible de marquer l'alerte comme traitée.");
        } finally {
            pendingAlertId = null;
        }
    });

    // Filters reset history page to 1 and query backend
    const onFilterChange = async () => {
        const plotId = $("plotSelect").value;
        historyPage = 1;
        if (!plotId) return;
        hideMessage();
        try {
            await loadHistory(plotId);
        } catch (err) {
            showMessage(err.message || "Erreur lors du filtrage de l'historique.");
        }
    };

    $("levelFilter").onchange = onFilterChange;
    $("sensorFilter").onchange = onFilterChange;
    $("fromFilter").onchange = onFilterChange;
    $("toFilter").onchange = onFilterChange;
    $("pageSizeSelect").onchange = onFilterChange;

    $("resetFiltersBtn").onclick = async () => {
        $("levelFilter").value = "ALL";
        $("sensorFilter").value = "ALL";
        $("fromFilter").value = "";
        $("toFilter").value = "";
        $("pageSizeSelect").value = "10";
        await onFilterChange();
    };

    $("prevPageBtn").onclick = async () => {
        const plotId = $("plotSelect").value;
        if (!plotId || historyPage <= 1) return;
        historyPage -= 1;
        hideMessage();
        try {
            await loadHistory(plotId);
        } catch (err) {
            showMessage(err.message || "Impossible de charger la page précédente.");
        }
    };

    $("nextPageBtn").onclick = async () => {
        const plotId = $("plotSelect").value;
        if (!plotId || historyPage >= historyTotalPages) return;
        historyPage += 1;
        hideMessage();
        try {
            await loadHistory(plotId);
        } catch (err) {
            showMessage(err.message || "Impossible de charger la page suivante.");
        }
    };

    $("refreshAlertsBtn").onclick = loadAll;

    // Refresh when returning via browser Back/Forward cache
    window.addEventListener("pageshow", event => {
        if (event.persisted && $("plotSelect").value) {
            loadAll();
        }
    });

    try {
        const plots = await API.getPlots();
        $("plotSelect").innerHTML = plots.length
            ? plots.map(p => `<option value="${p.id}">${esc(p.name)}</option>`).join("")
            : "<option value=''>Aucune parcelle</option>";
        $("plotSelect").onchange = () => {
            historyPage = 1;
            loadAll();
        };
        if (plots.length) {
            await loadAll();
        } else {
            updateSummaryCounters({ openCount: 0, closedCount: 0, criticalOpenCount: 0 });
            renderUnreadSection([]);
            renderHistorySection({ items: [], page: 1, totalPages: 1, size: 10, totalItems: 0 });
        }
    } catch (e) {
        showMessage(e.message || "Impossible de charger les parcelles.");
    }
});
