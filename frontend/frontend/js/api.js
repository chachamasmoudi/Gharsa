const BASE_URL = window.GHARSA_API_BASE_URL || "http://localhost:7070/api/v1";
function getToken() { return sessionStorage.getItem("gharsa_token"); }
function getUser() { try { return JSON.parse(sessionStorage.getItem("gharsa_user") || "null"); } catch { return null; } }
function logout() { sessionStorage.removeItem("gharsa_token"); sessionStorage.removeItem("gharsa_user"); window.location.href = "index.html"; }
async function request(endpoint, options = {}) {
    const token = getToken(); if (!token) { logout(); throw new Error("Session requise."); }
    const headers = { Accept: "application/json", ...(options.headers || {}), Authorization: `Bearer ${token}` };
    if (options.body && !(options.body instanceof FormData)) headers["Content-Type"] = "application/json";
    let response; try { response = await fetch(`${BASE_URL}${endpoint}`, { ...options, headers }); } catch { throw new Error("Impossible de contacter le serveur Gharsa."); }
    if (response.status === 401) { logout(); throw new Error("Session expirée, veuillez vous reconnecter."); }
    if (response.status === 204) return null;
    const text = await response.text(); let data = null; try { data = text ? JSON.parse(text) : null; } catch { throw new Error("Réponse invalide du serveur."); }
    if (!response.ok) throw new Error(data?.error || data?.detail || `Erreur serveur (${response.status})`); return data;
}
const getPlots = () => request("/plots");
const getPlot = id => request(`/plots/${encodeURIComponent(id)}`);
const createPlot = data => request("/plots", { method: "POST", body: JSON.stringify(data) });
const updatePlot = (id, data) => request(`/plots/${encodeURIComponent(id)}`, { method: "PUT", body: JSON.stringify(data) });
const deletePlot = id => request(`/plots/${encodeURIComponent(id)}`, { method: "DELETE" });
const getSensors = id => request(`/plots/${encodeURIComponent(id)}/sensors`);
const getReadings = (id, options = {}) => { const p = new URLSearchParams({ limit: options.limit ?? 100 }); if (options.sensorType) p.set("sensorType", options.sensorType); return request(`/plots/${encodeURIComponent(id)}/readings?${p}`); };
const getReadingHistory = (id, options = {}) => {
    const p = new URLSearchParams();
    if (options.sensorType) p.set("sensorType", options.sensorType);
    if (options.page) p.set("page", options.page);
    if (options.size) p.set("size", options.size);
    return request(`/plots/${encodeURIComponent(id)}/readings/history?${p}`);
};
const getAnalysis = id => request(`/plots/${encodeURIComponent(id)}/analysis`);
const getAlerts = (id, status) => request(`/plots/${encodeURIComponent(id)}/alerts${status ? `?status=${encodeURIComponent(status)}` : ""}`);
const getAlertHistory = (id, options = {}) => {
    const p = new URLSearchParams();
    if (options.status) p.set("status", options.status);
    if (options.level && options.level !== "ALL") p.set("level", options.level);
    if (options.sensorType && options.sensorType !== "ALL") p.set("sensorType", options.sensorType);
    if (options.from) p.set("from", options.from);
    if (options.to) p.set("to", options.to);
    if (options.page) p.set("page", options.page);
    if (options.size) p.set("size", options.size);
    return request(`/plots/${encodeURIComponent(id)}/alerts/history?${p}`);
};
const updateAlertStatus = (plotId, alertId, status) => request(`/plots/${encodeURIComponent(plotId)}/alerts/${encodeURIComponent(alertId)}`, { method: "PATCH", body: JSON.stringify({ status }) });
const getRecommendations = id => request(`/plots/${encodeURIComponent(id)}/recommendations`);
const diagnose = (plotId, specialist, file) => { const form = new FormData(); form.append("image", file); return request(`/plots/${encodeURIComponent(plotId)}/diagnosis/${specialist}`, { method: "POST", body: form }); };
window.GharsaAPI = { BASE_URL, getToken, getUser, logout, request, getPlots, getPlot, createPlot, updatePlot, deletePlot, getSensors, getReadings, getReadingHistory, getAnalysis, getAlerts, getAlertHistory, updateAlertStatus, getRecommendations, diagnose };
