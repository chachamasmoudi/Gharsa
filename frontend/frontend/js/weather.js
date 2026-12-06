document.addEventListener("DOMContentLoaded", () => {
    const API = window.GharsaAPI;

    if (!API || !API.request || !API.getToken()) {
        window.location.href = "index.html";
        return;
    }

    const $ = id => document.getElementById(id);
    let plots = [];

    $("logoutButton").addEventListener("click", () => API.logout());
    $("weatherPlot").addEventListener("change", loadWeather);
    $("refreshWeather").addEventListener("click", loadWeather);

    function escapeHTML(value) {
        return String(value ?? "").replace(/[&<>"']/g, c => ({
            "&": "&amp;", "<": "&lt;", ">": "&gt;",
            '"': "&quot;", "'": "&#039;"
        })[c]);
    }

    function showMessage(text) {
        $("weatherMessage").textContent = text;
        $("weatherMessage").hidden = false;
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

        return descriptions[code] || "Conditions non disponibles";
    }

    function weatherIcon(code) {
        if ([0, 1].includes(code)) return "☀";
        if ([2, 3, 45, 48].includes(code)) return "☁";
        if ([51, 53, 55, 61, 63, 65, 80, 81, 82].includes(code)) return "🌧";
        if ([95, 96, 99].includes(code)) return "⛈";
        if ([71, 73, 75].includes(code)) return "❄";
        return "🌤";
    }

    async function init() {
        try {
            plots = await API.request("/plots");

            const located = plots.filter(p =>
                Number.isFinite(Number(p.latitude)) &&
                Number.isFinite(Number(p.longitude))
            );

            $("weatherPlot").innerHTML = located.length
                ? located.map(p => `<option value="${escapeHTML(p.id)}">${escapeHTML(p.name)}</option>`).join("")
                : `<option value="">Aucune parcelle géolocalisée</option>`;

            if (!located.length) {
                $("weatherLoading").hidden = true;
                showMessage("Ajoutez une parcelle avec latitude et longitude pour consulter la météo.");
                return;
            }

            await loadWeather();

        } catch (error) {
            $("weatherLoading").hidden = true;
            showMessage(error.message || "Impossible de charger les parcelles.");
        }
    }

    async function loadWeather() {
        const plot = plots.find(p => String(p.id) === $("weatherPlot").value);
        if (!plot) return;

        $("weatherLoading").hidden = false;
        $("weatherContent").hidden = true;
        $("weatherMessage").hidden = true;

        try {
            const response = await fetch(`${API.BASE_URL}/weather?${new URLSearchParams({ latitude: plot.latitude, longitude: plot.longitude })}`, {
                headers: { Authorization: `Bearer ${API.getToken()}`, Accept: "application/json" }
            });

            if (!response.ok) {
                throw new Error("Le service météo ne répond pas correctement.");
            }

            const data = await response.json();
            const current = data.current;

            $("weatherLocation").textContent = plot.name;
            $("weatherDescription").textContent = weatherDescription(current.weather_code);
            $("weatherIcon").textContent = weatherIcon(current.weather_code);
            $("temperature").textContent = `${Math.round(current.temperature_2m)}°`;
            $("feelsLike").textContent = `${current.apparent_temperature} °C`;
            $("humidity").textContent = `${current.relative_humidity_2m} %`;
            $("wind").textContent = `${current.wind_speed_10m} km/h`;
            $("rain").textContent = `${current.precipitation} mm`;

            $("forecastGrid").innerHTML = data.daily.time.map((day, index) => {
                const date = new Intl.DateTimeFormat("fr-FR", {
                    weekday: "short",
                    day: "numeric",
                    month: "short"
                }).format(new Date(`${day}T12:00:00`));

                return `
                    <article class="forecast-card">
                        <span>${escapeHTML(date)}</span>
                        <strong>${weatherIcon(data.daily.weather_code[index])}</strong>
                        <b>${Math.round(data.daily.temperature_2m_max[index])}°</b>
                        <span>${Math.round(data.daily.temperature_2m_min[index])}° min</span>
                        <small>Pluie : ${data.daily.precipitation_probability_max[index] ?? "—"}%</small>
                    </article>
                `;
            }).join("");

            $("weatherLoading").hidden = true;
            $("weatherContent").hidden = false;

        } catch (error) {
            $("weatherLoading").hidden = true;
            showMessage(error.message || "Impossible de récupérer les données météo.");
        }
    }

    init();
});