document.addEventListener("DOMContentLoaded", () => {
    const API = window.GharsaAPI;

    if (!API || !API.request || !API.getToken()) {
        window.location.href = "index.html";
        return;
    }

    const $ = id => document.getElementById(id);

    const SENSOR_LABELS = {
        SOIL_MOISTURE: "Humidité du sol",
        SOIL_TEMPERATURE: "Température du sol",
        AIR_HUMIDITY: "Humidité de l'air",
        LIGHT_INTENSITY: "Luminosité"
    };

    const SENSOR_ICONS = {
        SOIL_MOISTURE: "💧",
        SOIL_TEMPERATURE: "🌡",
        AIR_HUMIDITY: "☁",
        LIGHT_INTENSITY: "☀"
    };

    let plots = [];
    let sensors = [];
    let latestAnalysis = null;
    let readingsPage = 1;
    let readingsTotalPages = 1;
    let activePlotLoadToken = 0;

    $("logoutButton").addEventListener("click", () => API.logout());

    function showMessage(text) {
        $("sensorMessage").textContent = text;
        $("sensorMessage").hidden = false;
    }

    function hideMessage() {
        $("sensorMessage").hidden = true;
    }

    function escapeHTML(value) {
        return String(value ?? "").replace(/[&<>"']/g, c => ({
            "&": "&amp;",
            "<": "&lt;",
            ">": "&gt;",
            '"': "&quot;",
            "'": "&#039;"
        })[c]);
    }

    function formatDate(value) {
        if (!value) return "—";
        const date = new Date(value);
        if (Number.isNaN(date.getTime())) return String(value);
        return new Intl.DateTimeFormat("fr-FR", {
            dateStyle: "short",
            timeStyle: "medium"
        }).format(date);
    }

    function formatValue(value) {
        const num = Number(value);
        if (!Number.isFinite(num)) return "—";
        return num.toFixed(2);
    }

    function stateMeta(level, hasReading) {
        if (!hasReading) {
            return {
                badgeClass: "sensor-state-missing",
                cardClass: "is-missing",
                label: "Aucune mesure disponible"
            };
        }
        switch (String(level || "").toUpperCase()) {
            case "CRITICAL":
                return { badgeClass: "level-critical", cardClass: "is-critical", label: "CRITICAL" };
            case "WARNING":
                return { badgeClass: "level-warning", cardClass: "is-warning", label: "WARNING" };
            case "INSUFFICIENT_DATA":
                return { badgeClass: "sensor-state-stale", cardClass: "is-stale", label: "Données non actualisées" };
            case "HEALTHY":
                return { badgeClass: "level-info", cardClass: "is-healthy", label: "Normal" };
            default:
                return { badgeClass: "sensor-state-missing", cardClass: "is-missing", label: "État inconnu" };
        }
    }

    async function init() {
        try {
            plots = await API.getPlots();
            $("plotCount").textContent = String(plots.length);
            $("plotSelect").innerHTML = plots.length
                ? plots.map(p => `<option value="${escapeHTML(p.id)}">${escapeHTML(p.name)}</option>`).join("")
                : `<option value="">Aucune parcelle</option>`;

            const requestedPlotId = new URLSearchParams(window.location.search).get("plotId");
            if (requestedPlotId && plots.some(p => String(p.id) === String(requestedPlotId))) {
                $("plotSelect").value = String(requestedPlotId);
            }

            if (plots.length) {
                await loadSelectedPlot(true);
            } else {
                $("sensorLoading").hidden = true;
                $("readingsLoading").hidden = true;
                $("sensorEmpty").hidden = false;
                $("readingsEmpty").hidden = false;
            }
        } catch (error) {
            $("sensorLoading").hidden = true;
            $("readingsLoading").hidden = true;
            showMessage(error.message || "Impossible de charger les parcelles.");
        }
    }

    async function loadSelectedPlot(resetFilters = false) {
        const plotId = $("plotSelect").value;
        if (!plotId) return;

        const loadToken = ++activePlotLoadToken;
        if (resetFilters) {
            readingsPage = 1;
            $("sensorTypeSelect").value = "";
        }

        const refreshBtn = $("refreshButton");
        refreshBtn.disabled = true;
        refreshBtn.textContent = "Actualisation…";

        hideMessage();
        $("sensorLoading").hidden = false;
        $("sensorEmpty").hidden = true;
        $("sensorGrid").innerHTML = "";
        $("readingsLoading").hidden = false;
        $("readingsTableWrap").hidden = true;
        $("readingsEmpty").hidden = true;
        $("readingsPagination").hidden = true;
        $("readingsBody").innerHTML = "";

        try {
            const [sensorList, analysisData] = await Promise.all([
                API.getSensors(plotId),
                API.getAnalysis(plotId)
            ]);

            if (loadToken !== activePlotLoadToken) return;

            if (!Array.isArray(sensorList)) {
                throw new Error("Format de données des capteurs invalide.");
            }

            sensors = sensorList;
            latestAnalysis = analysisData;

            $("sensorCount").textContent = String(sensors.length);
            $("activeCount").textContent = String(sensors.filter(s => s.active === true).length);

            if (analysisData?.freshnessMinutes) {
                $("overviewSubtitle").textContent =
                    `Dernière mesure enregistrée et état d'analyse (fenêtre de fraîcheur : ${analysisData.freshnessMinutes} min).`;
            }

            const prevType = resetFilters ? "" : $("sensorTypeSelect").value;
            $("sensorTypeSelect").innerHTML =
                `<option value="">Tous les capteurs</option>` +
                [...new Set(sensors.map(s => s.sensorType).filter(Boolean))]
                    .map(type => `<option value="${escapeHTML(type)}">${escapeHTML(SENSOR_LABELS[type] || type)}</option>`)
                    .join("");
            if (prevType && sensors.some(s => s.sensorType === prevType)) {
                $("sensorTypeSelect").value = prevType;
            }

            renderSensors();
            await loadReadings(loadToken);
        } catch (error) {
            if (loadToken !== activePlotLoadToken) return;
            $("sensorLoading").hidden = true;
            $("readingsLoading").hidden = true;
            showMessage(error.message || "Impossible de charger les capteurs.");
        } finally {
            if (loadToken === activePlotLoadToken) {
                refreshBtn.disabled = false;
                refreshBtn.textContent = "↻ Actualiser";
            }
        }
    }

    function renderSensors() {
        $("sensorLoading").hidden = true;

        if (!sensors.length) {
            $("sensorEmpty").hidden = false;
            return;
        }

        const analysisByType = new Map(
            Array.isArray(latestAnalysis?.sensors)
                ? latestAnalysis.sensors.map(item => [item.sensorType, item])
                : []
        );

        $("sensorGrid").innerHTML = sensors.map(sensor => {
            const latest = analysisByType.get(sensor.sensorType);
            const hasReading = Boolean(latest);
            const meta = stateMeta(latest?.level, hasReading);
            const label = SENSOR_LABELS[sensor.sensorType] || sensor.sensorType || "Capteur";
            const icon = SENSOR_ICONS[sensor.sensorType] || "⌁";

            const valueDisplay = hasReading
                ? `<strong>${escapeHTML(formatValue(latest.value))}</strong><span>${escapeHTML(latest.unit || sensor.unit || "")}</span>`
                : `<strong class="is-empty-val">—</strong><span>${escapeHTML(sensor.unit || "")}</span>`;

            const timestampDisplay = hasReading
                ? `Dernière mesure : ${escapeHTML(formatDate(latest.measuredAt))}`
                : "Aucune mesure transmise pour ce capteur.";

            const detailMessage = hasReading && latest.message
                ? `<div class="sensor-eval-msg">${escapeHTML(latest.message)}</div>`
                : "";

            return `
                <article class="sensor-card ${meta.cardClass}">
                    <div class="sensor-card-top">
                        <span class="sensor-symbol" aria-hidden="true">${icon}</span>
                        <div class="sensor-badges-group">
                            <span class="alert-badge ${meta.badgeClass}">${escapeHTML(meta.label)}</span>
                            <span class="status-pill ${sensor.active ? "status-active" : "status-inactive"}">
                                ${sensor.active ? "Actif" : "Inactif"}
                            </span>
                        </div>
                    </div>
                    <h3>${escapeHTML(label)}</h3>
                    <p class="sensor-code-line">${escapeHTML(sensor.sensorType)} · Capteur #${escapeHTML(sensor.id)}</p>
                    <div class="sensor-reading-value">${valueDisplay}</div>
                    ${detailMessage}
                    <div class="sensor-unit">${timestampDisplay}</div>
                </article>
            `;
        }).join("");
    }

    async function loadReadings(expectedToken = activePlotLoadToken) {
        const plotId = $("plotSelect").value;
        if (!plotId) return;

        $("readingsLoading").hidden = false;
        $("readingsTableWrap").hidden = true;
        $("readingsEmpty").hidden = true;
        $("readingsPagination").hidden = true;
        $("readingsBody").innerHTML = "";

        try {
            const sensorType = $("sensorTypeSelect").value;
            const size = Number($("readingPageSize").value) || 10;
            const pageData = await API.getReadingHistory(plotId, {
                sensorType,
                page: readingsPage,
                size
            });

            if (expectedToken !== activePlotLoadToken) return;

            $("readingsLoading").hidden = true;

            const items = Array.isArray(pageData?.items) ? pageData.items : [];
            readingsPage = Number(pageData?.page ?? 1);
            readingsTotalPages = Number(pageData?.totalPages ?? 1);
            const pageSize = Number(pageData?.size ?? size);
            const totalItems = Number(pageData?.totalItems ?? 0);

            if (!items.length) {
                $("readingsEmpty").hidden = false;
                return;
            }

            $("readingsBody").innerHTML = items.map(reading => {
                const label = SENSOR_LABELS[reading.sensorType] || reading.sensorType || "—";
                const meta = stateMeta(reading.level, true);
                return `
                    <tr>
                        <td>${escapeHTML(formatDate(reading.measuredAt))}</td>
                        <td>
                            <div class="alert-sensor-name">${escapeHTML(label)}</div>
                            <div class="alert-sensor-meta">${escapeHTML(reading.sensorType || "")}</div>
                        </td>
                        <td><strong>${escapeHTML(formatValue(reading.value))}</strong></td>
                        <td>${escapeHTML(reading.unit || "—")}</td>
                        <td class="reading-interp-cell">
                            <span class="alert-badge ${meta.badgeClass}">${escapeHTML(meta.label)}</span>
                            <span class="reading-interp-text">${escapeHTML(reading.interpretation || "")}</span>
                        </td>
                    </tr>
                `;
            }).join("");

            $("readingsTableWrap").hidden = false;
            $("readingsPagination").hidden = totalItems === 0;
            $("readingsPrevBtn").disabled = readingsPage <= 1;
            $("readingsNextBtn").disabled = readingsPage >= readingsTotalPages;
            $("readingsPaginationInfo").textContent =
                `Page ${readingsPage} sur ${readingsTotalPages} — ${pageSize} mesures par page (${totalItems} au total)`;
        } catch (error) {
            if (expectedToken !== activePlotLoadToken) return;
            $("readingsLoading").hidden = true;
            $("readingsEmpty").hidden = false;
            $("readingsEmpty").querySelector("p").textContent =
                error.message || "Impossible de charger les mesures.";
        }
    }

    $("plotSelect").addEventListener("change", () => loadSelectedPlot(true));
    $("refreshButton").addEventListener("click", () => loadSelectedPlot(false));

    const onReadingsFilterChange = () => {
        readingsPage = 1;
        loadReadings();
    };

    $("sensorTypeSelect").addEventListener("change", onReadingsFilterChange);
    $("readingPageSize").addEventListener("change", onReadingsFilterChange);

    $("readingsPrevBtn").addEventListener("click", () => {
        if (readingsPage <= 1) return;
        readingsPage -= 1;
        loadReadings();
    });

    $("readingsNextBtn").addEventListener("click", () => {
        if (readingsPage >= readingsTotalPages) return;
        readingsPage += 1;
        loadReadings();
    });

    window.addEventListener("pageshow", event => {
        if (event.persisted && $("plotSelect").value) {
            loadSelectedPlot(false);
        }
    });

    init();
});
