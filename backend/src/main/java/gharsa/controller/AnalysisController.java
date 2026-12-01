package gharsa.controller;

import gharsa.analysis.AnalysisService;
import gharsa.analysis.AnalysisService.PlotAnalysis;
import gharsa.analysis.Level;
import gharsa.service.PlotService;
import io.javalin.Javalin;
import io.javalin.http.BadRequestResponse;
import io.javalin.http.Context;

import java.util.List;
import java.util.Map;

public class AnalysisController {

    private final PlotService plots;
    private final AnalysisService analysis;

    public AnalysisController(PlotService plots, AnalysisService analysis) {
        this.plots = plots;
        this.analysis = analysis;
    }

    public void register(Javalin app) {
        app.get("/api/v1/plots/{id}/analysis", this::analysis);
        app.get("/api/v1/plots/{id}/alerts", this::alerts);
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

    private void recommendations(Context ctx) {
        Long id = ownedPlot(ctx);
        if (id == null) return;
        PlotAnalysis a = analysis.analyze(id);
        List<Map<String, Object>> items = a.sensors().stream()
                .filter(s -> s.level() != Level.HEALTHY)
                .map(s -> Map.<String, Object>of(
                        "sensorType", s.sensorType(),
                        "level", s.level(),
                        "recommendation", s.recommendation()))
                .toList();
        ctx.json(Map.of("plotId", id, "status", a.status(), "recommendations", items));
    }
}