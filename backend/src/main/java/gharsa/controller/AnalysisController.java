package gharsa.controller;

import gharsa.analysis.AnalysisService;
import gharsa.analysis.AnalysisService.PlotAnalysis;
import gharsa.analysis.Level;
import gharsa.service.PlotService;
import io.javalin.Javalin;
import io.javalin.http.BadRequestResponse;
import io.javalin.http.Context;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class AnalysisController {

    private final PlotService plots;
    private final AnalysisService analysis;

    public AnalysisController(PlotService plots, AnalysisService analysis) {
        this.plots = plots;
        this.analysis = analysis;
    }

    public record AlertStatusRequest(String status) {}

    public void register(Javalin app) {
        app.get("/api/v1/plots/{id}/analysis", this::analysis);
        app.get("/api/v1/plots/{id}/alerts", this::alerts);
        app.get("/api/v1/plots/{id}/alerts/history", this::alertHistory);
        app.patch("/api/v1/plots/{id}/alerts/{alertId}", this::updateAlertStatus);
        app.get("/api/v1/plots/{id}/recommendations", this::recommendations);
    }

    /** Renvoie l'id de la parcelle si elle appartient à l'utilisateur, sinon répond 404 et renvoie null. */
    private Long ownedPlot(Context ctx) {
        long id;
        try {
            id = Long.parseLong(ctx.pathParam("id"));
        } catch (NumberFormatException e) {
            throw new BadRequestResponse("Identifiant invalide");
        }
        long userId = ctx.<Long>attribute("userId");
        if (plots.get(id, userId).isEmpty()) {
            ctx.status(404).json(Map.of("error", "Parcelle introuvable"));
            return null;
        }
        return id;
    }

    private void analysis(Context ctx) {
        Long id = ownedPlot(ctx);
        if (id == null) return;
        ctx.json(analysis.analyze(id));
    }

    private void alerts(Context ctx) {
        Long id = ownedPlot(ctx);
        if (id == null) return;
        String status = ctx.queryParam("status");
        if (status != null) {
            status = status.toUpperCase();
            if (!status.equals("OPEN") && !status.equals("CLOSED")) {
                throw new BadRequestResponse("status doit valoir OPEN ou CLOSED");
            }
        }
        ctx.json(analysis.alerts(id, status));
    }

    private void alertHistory(Context ctx) {
        Long id = ownedPlot(ctx);
        if (id == null) return;

        String status = normalizeEnum(ctx.queryParam("status"), "CLOSED", Set.of("OPEN", "CLOSED", "ALL"),
                "status doit valoir OPEN, CLOSED ou ALL");
        String level = normalizeEnum(ctx.queryParam("level"), "ALL", Set.of("WARNING", "CRITICAL", "ALL"),
                "level doit valoir WARNING, CRITICAL ou ALL");
        String sensorType = normalizeEnum(ctx.queryParam("sensorType"), "ALL",
                Set.of("SOIL_MOISTURE", "SOIL_TEMPERATURE", "AIR_HUMIDITY", "LIGHT_INTENSITY", "ALL"),
                "sensorType invalide");

        String from = normalizeBound(ctx.queryParam("from"), false);
        String to = normalizeBound(ctx.queryParam("to"), true);

        int page = parseIntParam(ctx.queryParam("page"), 1, 1, 100_000, "page invalide");
        int size = parseIntParam(ctx.queryParam("size"), 10, 1, 50, "size doit être entre 1 et 50");

        ctx.json(analysis.alertHistory(id, status, level, sensorType, from, to, page, size));
    }

    private static String normalizeEnum(String raw, String fallback, Set<String> allowed, String err) {
        if (raw == null || raw.isBlank()) return fallback;
        String val = raw.trim().toUpperCase();
        if (!allowed.contains(val)) throw new BadRequestResponse(err);
        return val;
    }

    private static String normalizeBound(String raw, boolean endOfDay) {
        if (raw == null || raw.isBlank()) return null;
        String trimmed = raw.trim();
        try {
            if (trimmed.length() == 10) {
                LocalDate d = LocalDate.parse(trimmed);
                return endOfDay ? d.atTime(23, 59, 59).toString() : d.atStartOfDay().toString();
            }
            return LocalDateTime.parse(trimmed).withNano(0).toString();
        } catch (DateTimeParseException e) {
            throw new BadRequestResponse("Format de date invalide (attendu : AAAA-MM-JJ)");
        }
    }

    private static int parseIntParam(String raw, int fallback, int min, int max, String err) {
        if (raw == null || raw.isBlank()) return fallback;
        try {
            int val = Integer.parseInt(raw.trim());
            if (val < min || val > max) throw new BadRequestResponse(err);
            return val;
        } catch (NumberFormatException e) {
            throw new BadRequestResponse(err);
        }
    }

    private void updateAlertStatus(Context ctx) {
        Long plotId = ownedPlot(ctx);
        if (plotId == null) return;
        long alertId;
        try {
            alertId = Long.parseLong(ctx.pathParam("alertId"));
        } catch (NumberFormatException e) {
            throw new BadRequestResponse("Identifiant d'alerte invalide");
        }
        AlertStatusRequest body;
        try {
            body = ctx.bodyAsClass(AlertStatusRequest.class);
        } catch (Exception e) {
            throw new BadRequestResponse("Corps JSON invalide");
        }
        String targetStatus = body == null || body.status() == null
                ? ""
                : body.status().trim().toUpperCase();
        if (!targetStatus.equals("OPEN") && !targetStatus.equals("CLOSED")) {
            throw new BadRequestResponse("status doit valoir OPEN ou CLOSED");
        }
        try {
            analysis.updateAlertStatus(plotId, alertId, targetStatus)
                    .ifPresentOrElse(
                            ctx::json,
                            () -> ctx.status(404).json(Map.of("error", "Alerte introuvable")));
        } catch (IllegalStateException e) {
            ctx.status(409).json(Map.of("error", e.getMessage()));
        }
    }

    private void recommendations(Context ctx) {
        Long id = ownedPlot(ctx);
        if (id == null) return;
        PlotAnalysis a = analysis.analyze(id);
        List<Map<String, Object>> items = a.sensors().stream()
                .filter(s -> s.level() == Level.WARNING || s.level() == Level.CRITICAL)
                .map(s -> Map.<String, Object>of(
                        "sensorType", s.sensorType(),
                        "level", s.level(),
                        "recommendation", s.recommendation()))
                .toList();
        ctx.json(Map.of("plotId", id, "status", a.status(), "recommendations", items));
    }
}
