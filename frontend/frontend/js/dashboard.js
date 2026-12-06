
"use strict";

document.addEventListener("DOMContentLoaded", initializeDashboard);

const $ = (selector) => document.querySelector(selector);

let plots = [];
let plotAnalyses = new Map();
let plotAlerts = new Map();
let plotAlertSummaries = new Map();
let refreshInProgress = false;

async function initializeDashboard() {
    if (!window.GharsaAPI || !GharsaAPI.getToken()) {
        window.location.replace("index.html");
        return;
    }

    initializeUser();
    initializeDate();
    initializeEvents();

    await loadDashboard();
}

/* USER */

function initializeUser() {
    const user = GharsaAPI.getUser();

    const name =
        user.fullName ||
        user.name ||
        user.email ||
        "Agriculteur";

    const firstName = String(name).trim().split(/\s+/)[0] || "Agriculteur";

    $("#userName").textContent = name;
    $("#welcomeName").textContent = firstName;
    $("#userAvatar").textContent = firstName.charAt(0).toUpperCase();
}

/* DATE */

function initializeDate() {
    $("#currentDate").textContent = new Intl.DateTimeFormat("fr-FR", {
        weekday: "short",
        day: "numeric",
        month: "short",
        year: "numeric"
    }).format(new Date());
}

/* EVENTS */

function initializeEvents() {
    $("#logoutButton").addEventListener("click", () => {
        GharsaAPI.logout();
    });

    $("#refreshButton").addEventListener("click", refreshDashboard);

    window.addEventListener("pageshow", (event) => {
        if (event.persisted) {
            loadDashboard();
        }
    });
}

/* DASHBOARD */

async function loadDashboard() {
    if (refreshInProgress) return;

    refreshInProgress = true;
    setRefreshState(true);

    try {
        const result = await GharsaAPI.getPlots();

        if (!Array.isArray(result)) {
            throw new Error("Réponse inattendue lors du chargement des parcelles.");
        }

        plots = result;

        plotAnalyses.clear();
        plotAlerts.clear();
        plotAlertSummaries.clear();

        renderTotalPlots();

        // Load analysis and OPEN (Non lue) alerts + backend summary for every plot.
        await Promise.all(
            plots.map(async (plot) => {
                const [analysisResult, alertsResult] = await Promise.allSettled([
                    GharsaAPI.getAnalysis(plot.id),
                    GharsaAPI.getAlertHistory(plot.id, { status: "OPEN", page: 1, size: 50 })
                ]);

                if (analysisResult.status === "fulfilled") {
                    plotAnalyses.set(plot.id, analysisResult.value);
                } else {
                    console.error(
                        `Erreur d'analyse pour la parcelle ${plot.id}:`,
                        analysisResult.reason
                    );
                }

                if (alertsResult.status === "fulfilled" && alertsResult.value) {
                    const page = alertsResult.value;
                    plotAlerts.set(
                        plot.id,
                        Array.isArray(page.items) ? page.items : []
                    );
                    plotAlertSummaries.set(plot.id, {
                        openCount: Number(page.openCount ?? 0),
                        closedCount: Number(page.closedCount ?? 0),
                        criticalOpenCount: Number(page.criticalOpenCount ?? 0)
                    });
                } else {
                    console.error(
                        `Erreur d'alertes pour la parcelle ${plot.id}:`,
                        alertsResult.reason
                    );
                }
            })
        );

        renderParcelHealthStats();
        renderRecentAlerts();
        renderParcels();

        if (plots.length > 0) {
            await loadWeather(plots[0]);
        } else {
            showNoParcelWeather();
        }

    } catch (error) {
        console.error("Erreur du tableau de bord :", error);

        $("#parcelGrid").innerHTML = `
            <div class="empty-state">
                <strong>Impossible de charger vos parcelles</strong>
                <p>${escapeHTML(error.message)}</p>
            </div>
        `;

        showToast(error.message, "error");

    } finally {
        setRefreshState(false);
        refreshInProgress = false;
    }
}

async function refreshDashboard() {
    await loadDashboard();
    showToast("Tableau de bord actualisé.");
}

function setRefreshState(loading) {
    const button = $("#refreshButton");

    button.disabled = loading;
    button.textContent = loading
        ? "Actualisation…"
        : "↻ Actualiser les données";
}

/* PARCEL STATISTICS */

function renderTotalPlots() {
    $("#totalPlots").textContent = plots.length;
}

function renderParcelHealthStats() {
    let healthy = 0;
    let warning = 0;
    let critical = 0;
    let insufficient = 0;

    plots.forEach((plot) => {
        const analysis = plotAnalyses.get(plot.id);
        const status = analysis?.status;
        if (status === "CRITICAL") {
            critical += 1;
        } else if (status === "WARNING") {
            warning += 1;
        } else if (status === "HEALTHY") {
            healthy += 1;
        } else {
            insufficient += 1;
        }
    });

    const total = plots.length;
    const updates = [
        ["#healthyCount", "#healthyNote", healthy, "Mesures normales récentes"],
        ["#warningCount", "#warningNote", warning, "Surveillance requise"],
        ["#criticalCount", "#criticalNote", critical, "Action immédiate requise"],
        ["#insufficientCount", "#insufficientNote", insufficient, "Absentes ou obsolètes (> 30 min)"]
    ];

    updates.forEach(([valueSel, noteSel, count, activeNote]) => {
        const valueEl = $(valueSel);
        const noteEl = $(noteSel);
        if (!valueEl) return;
        if (total === 0) {
            valueEl.textContent = "—";
            valueEl.classList.add("unavailable");
            if (noteEl) noteEl.textContent = "Aucune parcelle enregistrée";
        } else {
            valueEl.textContent = String(count);
            valueEl.classList.toggle("unavailable", valueSel === "#insufficientCount" && count === 0);
            if (noteEl) noteEl.textContent = activeNote;
        }
    });
}

function renderRecentAlerts() {
    const container = $("#dashboardAlertsContainer");
    const openEl = $("#dashboardOpenAlerts");
    const criticalEl = $("#dashboardCriticalAlerts");
    if (!container) return;

    const plotNameById = new Map(plots.map((p) => [p.id, p.name || `Parcelle #${p.id}`]));
    const unreadAlerts = [];
    plotAlerts.forEach((alerts, plotId) => {
        alerts.forEach((alert) => {
            if (alert.status === "OPEN") {
                unreadAlerts.push({ ...alert, plotName: plotNameById.get(plotId) || `Parcelle #${plotId}` });
            }
        });
    });

    let openTotal = 0;
    let criticalOpenTotal = 0;
    plotAlertSummaries.forEach((summary) => {
        openTotal += summary.openCount;
        criticalOpenTotal += summary.criticalOpenCount;
    });

    if (openEl) openEl.textContent = String(openTotal);
    if (criticalEl) criticalEl.textContent = String(criticalOpenTotal);

    if (unreadAlerts.length === 0) {
        container.innerHTML = `
            <div class="empty-content">
                <div class="empty-content-icon">✓</div>
                <strong>Aucune nouvelle alerte. Votre exploitation est à jour.</strong>
                <p>Consultez l'historique dans le Centre des alertes pour revoir les alertes traitées.</p>
            </div>
        `;
        return;
    }

    const levelRank = (level) => (level === "CRITICAL" ? 2 : level === "WARNING" ? 1 : 0);
    const sorted = [...unreadAlerts].sort((a, b) => {
        const sevDiff = levelRank(b.level) - levelRank(a.level);
        if (sevDiff !== 0) return sevDiff;
        return (b.id || 0) - (a.id || 0);
    });

    const SENSOR_NAMES = {
        SOIL_MOISTURE: "Humidité du sol",
        SOIL_TEMPERATURE: "Température du sol",
        AIR_HUMIDITY: "Humidité de l'air",
        LIGHT_INTENSITY: "Intensité lumineuse"
    };

    const LEVEL_LABELS = {
        CRITICAL: "Critique",
        WARNING: "Avertissement",
        INFO: "Information"
    };

    const recent = sorted.slice(0, 5);
    container.innerHTML = recent.map((a) => {
        const level = String(a.level || "INFO").toUpperCase();
        const levelClass = level === "CRITICAL" ? "is-critical" : level === "WARNING" ? "is-warning" : "is-info";
        const levelLabel = LEVEL_LABELS[level] || level;
        const sensorLabel = SENSOR_NAMES[a.sensorType] || a.sensorType;

        return `
            <div class="dashboard-alert-item">
                <div class="dashboard-alert-top">
                    <div class="dashboard-alert-badges">
                        <span class="dash-badge ${levelClass}">${escapeHTML(levelLabel)}</span>
                        <span class="dash-badge is-unread">Non lue</span>
                    </div>
                    <span class="dashboard-alert-date">${escapeHTML(formatAlertDate(a.openedAt))}</span>
                </div>
                <div class="dashboard-alert-msg">${escapeHTML(a.message)}</div>
                <div class="dashboard-alert-meta">
                    <span>${escapeHTML(a.plotName)}</span>
                    <span>·</span>
                    <span>${escapeHTML(sensorLabel)}</span>
                </div>
            </div>
        `;
    }).join("");
}

function formatAlertDate(value) {
    if (!value) return "—";
    const date = new Date(value);
    if (Number.isNaN(date.getTime())) return String(value);
    return new Intl.DateTimeFormat("fr-FR", {
        day: "numeric",
        month: "short",
        hour: "2-digit",
        minute: "2-digit"
    }).format(date);
}

/* PARCEL CARDS */

function renderParcels() {
    const container = $("#parcelGrid");

    if (plots.length === 0) {
        container.innerHTML = `
            <div class="empty-state">
                <strong>Aucune parcelle enregistrée</strong>
                <p>
                    Vous n'avez pas encore créé de parcelle agricole.
                    Commencez par ajouter votre première parcelle.
                </p>
                <a href="parcels.html" class="panel-link">
                    Créer ma première parcelle
                </a>
            </div>
        `;
        return;
    }

    const visiblePlots = plots.slice(0, 3);

    container.innerHTML = visiblePlots.map((plot, index) => {
        const analysis = plotAnalyses.get(plot.id);
        const summary = plotAlertSummaries.get(plot.id);
        const status = analysis?.status || null;

        return `
            <article class="parcel-card">
                <div class="parcel-card-top">
                    <h3>${escapeHTML(plot.name || "Parcelle sans nom")}</h3>
                    <span class="parcel-number">#${index + 1}</span>
                </div>

                <div class="parcel-details">
                    <div class="parcel-detail">
                        <small>Superficie</small>
                        <strong>${formatNumber(plot.area)}</strong>
                    </div>

                    <div class="parcel-detail">
                        <small>Type de culture</small>
                        <strong>${escapeHTML(plot.cropType || "—")}</strong>
                    </div>

                    <div class="parcel-detail">
                        <small>Type de sol</small>
                        <strong>${escapeHTML(plot.soilType || "—")}</strong>
                    </div>

                    <div class="parcel-detail">
                        <small>Stade de croissance</small>
                        <strong>${escapeHTML(plot.growthStage || "—")}</strong>
                    </div>
                </div>

                <div class="parcel-location">
                    ${
                        hasCoordinates(plot)
                            ? `Localisation : ${formatNumber(plot.latitude, 4)}, ${formatNumber(plot.longitude, 4)}`
                            : "Coordonnées non définies"
                    }
                </div>

                <div class="parcel-analysis-state ${getStatusClass(status)}">
                    <span class="status-indicator"></span>
                    ${getStatusLabel(status)}
                </div>

                <div class="parcel-card-footer">
                    <span>
                        ${summary ? `${summary.openCount} alerte(s) non lue(s)` : "Alertes indisponibles"}
                    </span>
                    <a href="sensors.html?plotId=${encodeURIComponent(plot.id)}"
                       class="panel-link">
                        Voir les détails
                    </a>
                </div>
            </article>
        `;
    }).join("");
}

function getStatusClass(status) {
    switch (status) {
        case "HEALTHY":
            return "status-healthy";
        case "WARNING":
            return "status-warning";
        case "CRITICAL":
            return "status-critical";
        default:
            return "status-unavailable";
    }
}

function getStatusLabel(status) {
    switch (status) {
        case "HEALTHY":
            return "Saine";
        case "WARNING":
            return "Avertissement";
        case "CRITICAL":
            return "Critique";
        case "INSUFFICIENT_DATA":
            return "Données insuffisantes";
        default:
            return "Analyse indisponible";
    }
}

/* WEATHER */

async function loadWeather(plot) {
    if (!hasCoordinates(plot)) {
        showNoParcelWeather(
            `Coordonnées manquantes pour ${plot.name}.`
        );
        return;
    }

    $("#weatherLocation").textContent = `Météo pour ${plot.name}`;
    $("#weatherCondition").textContent = "Chargement de la météo…";

    try {
        const response = await fetch(`${GharsaAPI.BASE_URL}/weather?${new URLSearchParams({ latitude: plot.latitude, longitude: plot.longitude })}`, {
            headers: { Authorization: `Bearer ${GharsaAPI.getToken()}`, Accept: "application/json" }
        });

        if (!response.ok) {
            throw new Error("Le service météo est temporairement indisponible.");
        }

        const data = await response.json();
        const current = data.current;

        if (!current) {
            throw new Error("Les informations météo sont indisponibles.");
        }

        $("#weatherTemperature").textContent =
            `${formatNumber(current.temperature_2m, 1)}°`;

        $("#weatherCondition").textContent =
            weatherDescription(current.weather_code);

        $("#weatherHumidity").textContent =
            `${formatNumber(current.relative_humidity_2m, 0)}%`;

        $("#weatherRain").textContent =
            `${formatNumber(current.precipitation, 1)} mm`;

        $("#weatherWind").textContent =
            `${formatNumber(current.wind_speed_10m, 1)} km/h`;

        $("#weatherSymbol").textContent =
            weatherIcon(current.weather_code);

        $("#weatherFootnote").textContent =
            `Source : Open-Meteo · ${formatDate(current.time)}`;

    } catch (error) {
        console.error("Erreur météo :", error);

        $("#weatherTemperature").textContent = "—°";
        $("#weatherCondition").textContent = "Météo indisponible";
        $("#weatherHumidity").textContent = "—";
        $("#weatherRain").textContent = "—";
        $("#weatherWind").textContent = "—";
        $("#weatherSymbol").textContent = "☁";
        $("#weatherFootnote").textContent = error.message;
    }
}

function showNoParcelWeather(message = "Ajoutez une parcelle pour consulter sa météo locale.") {
    $("#weatherLocation").textContent = "Météo";
    $("#weatherTemperature").textContent = "—°";
    $("#weatherCondition").textContent = message;
    $("#weatherHumidity").textContent = "—";
    $("#weatherRain").textContent = "—";
    $("#weatherWind").textContent = "—";
    $("#weatherSymbol").textContent = "☁";
    $("#weatherFootnote").textContent = "";
}

/* UTILITIES */

function hasCoordinates(plot) {
    return (
        Number.isFinite(Number(plot.latitude)) &&
        Number.isFinite(Number(plot.longitude)) &&
        plot.latitude !== null &&
        plot.longitude !== null
    );
}

function formatNumber(value, decimals = 2) {
    const number = Number(value);

    if (!Number.isFinite(number)) {
        return "—";
    }

    return number.toLocaleString("fr-FR", {
        minimumFractionDigits: decimals,
        maximumFractionDigits: decimals
    });
}

function escapeHTML(value) {
    return String(value ?? "").replace(/[&<>"']/g, (character) => ({
        "&": "&amp;",
        "<": "&lt;",
        ">": "&gt;",
        '"': "&quot;",
        "'": "&#39;"
    })[character]);
}

function formatDate(value) {
    if (!value) return "—";

    const date = new Date(value);

    if (Number.isNaN(date.getTime())) {
        return value;
    }

    return new Intl.DateTimeFormat("fr-FR", {
        hour: "2-digit",
        minute: "2-digit"
    }).format(date);
}

function weatherDescription(code) {
    const descriptions = {
        0: "Ciel dégagé",
        1: "Principalement dégagé",
        2: "Partiellement nuageux",
        3: "Couvert",
        45: "Brouillard",
        48: "Brouillard givrant",
        51: "Bruine légère",
        53: "Bruine modérée",
        55: "Bruine dense",
        61: "Pluie faible",
        63: "Pluie modérée",
        65: "Pluie forte",
        71: "Neige faible",
        73: "Neige modérée",
        75: "Neige forte",
        80: "Averses faibles",
        81: "Averses modérées",
        82: "Averses fortes",
        95: "Orage",
        96: "Orage avec grêle",
        99: "Orage avec forte grêle"
    };

    return descriptions[code] || "Conditions indisponibles";
}

function weatherIcon(code) {
    if (code === 0) return "☀";
    if ([1, 2].includes(code)) return "🌤";
    if ([3, 45, 48].includes(code)) return "☁";
    if ([51, 53, 55, 61, 63, 65, 80, 81, 82].includes(code)) return "🌧";
    if ([71, 73, 75].includes(code)) return "❄";
    if ([95, 96, 99].includes(code)) return "⛈";

    return "🌤";
}

function showToast(message, type = "success") {
    let toast = document.getElementById("gharsa-toast");

    if (!toast) {
        toast = document.createElement("div");
        toast.id = "gharsa-toast";
        toast.setAttribute("role", "status");
        document.body.appendChild(toast);
    }

    toast.textContent = message;
    toast.className = `gharsa-toast gharsa-toast-${type}`;
    toast.classList.add("is-visible");

    clearTimeout(toast.hideTimer);
    toast.hideTimer = setTimeout(() => {
        toast.classList.remove("is-visible");
    }, 3500);
}
