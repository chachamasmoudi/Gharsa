package gharsa.controller;

import io.javalin.Javalin;
import io.javalin.http.BadRequestResponse;
import io.javalin.http.Context;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class WeatherController {
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    public void register(Javalin app) { app.get("/api/v1/weather", this::weather); }
    private void weather(Context ctx) {
        String lat = ctx.queryParam("latitude"), lon = ctx.queryParam("longitude");
        try {
            double la = Double.parseDouble(lat), lo = Double.parseDouble(lon);
            if (la < -90 || la > 90 || lo < -180 || lo > 180) throw new NumberFormatException();
        } catch (Exception e) { throw new BadRequestResponse("Coordonnées latitude/longitude invalides"); }
        String url = "https://api.open-meteo.com/v1/forecast?latitude=" + lat + "&longitude=" + lon
                + "&current=temperature_2m,relative_humidity_2m,apparent_temperature,precipitation,weather_code,wind_speed_10m"
                + "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max&timezone=auto&forecast_days=7";
        try {
            HttpResponse<String> response = client.send(HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(15)).GET().build(), HttpResponse.BodyHandlers.ofString());
            ctx.status(response.statusCode()).contentType("application/json").result(response.body());
        } catch (Exception e) { ctx.status(503).json(java.util.Map.of("error", "Le service météo est temporairement indisponible")); }
    }
}
