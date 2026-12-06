package gharsa.controller;

import gharsa.analysis.AnalysisRules;
import gharsa.analysis.Rule;
import gharsa.repository.SensorRepository;
import gharsa.repository.SensorRepository.RawReadingPage;
import gharsa.service.PlotService;
import io.javalin.Javalin;
import io.javalin.http.BadRequestResponse;
import io.javalin.http.Context;

import java.util.List;
import java.util.Map;

public class SensorController {

    public record EvaluatedReading(long id, String sensorType, double value, String unit,
                                   String measuredAt, String level, String interpretation) {}

    public record EvaluatedReadingPage(List<EvaluatedReading> items, int page, int size,
                                       long totalItems, int totalPages) {}

    private final PlotService plots;
    private final SensorRepository sensors;
    private final AnalysisRules rules;

    public SensorController(PlotService plots, SensorRepository sensors, AnalysisRules rules) {
        this.plots = plots;
        this.sensors = sensors;
        this.rules = rules;
    }

    public void register(Javalin app) {
        app.get("/api/v1/plots/{id}/sensors", this::listSensors);
        app.get("/api/v1/plots/{id}/readings", this::listReadings);
        app.get("/api/v1/plots/{id}/readings/history", this::listReadingsHistory);
    }

    // Renvoie l'id de la parcelle si elle appartient à l'utilisateur, sinon répond 404 et renvoie -1
    private long ownedPlot(Context ctx) {
        long id;
        try {
            id = Long.parseLong(ctx.pathParam("id"));
        } catch (NumberFormatException e) {
            throw new BadRequestResponse("Identifiant invalide");
        }
        if (plots.get(id, ctx.<Long>attribute("userId")).isEmpty()) {
            ctx.status(404).json(Map.of("error", "Parcelle introuvable"));
            return -1;
        }
        return id;
    }

    private void listSensors(Context ctx) {
        long id = ownedPlot(ctx);
        if (id < 0) return;
        ctx.json(sensors.findByPlot(id));
    }

    private void listReadings(Context ctx) {
        long id = ownedPlot(ctx);
        if (id < 0) return;
        int limit = 100;
        String l = ctx.queryParam("limit");
        if (l != null) {
            try {
                limit = Math.min(Math.max(Integer.parseInt(l), 1), 1000);
            } catch (NumberFormatException e) {
                throw new BadRequestResponse("limit invalide");
            }
        }
        ctx.json(sensors.findReadings(id, ctx.queryParam("sensorType"), limit));
    }

    private void listReadingsHistory(Context ctx) {
        long id = ownedPlot(ctx);
        if (id < 0) return;

        String sensorType = ctx.queryParam("sensorType");
        int page = parseIntParam(ctx.queryParam("page"), 1, 1, 100_000, "page invalide");
        int size = parseIntParam(ctx.queryParam("size"), 10, 1, 50, "size doit être entre 1 et 50");

        RawReadingPage rawPage = sensors.findReadingsPage(id, sensorType, page, size);
        List<EvaluatedReading> items = rawPage.items().stream().map(r -> {
            Rule.Verdict v = rules.evaluate(r.sensorType(), r.value(), r.unit());
            return new EvaluatedReading(r.id(), r.sensorType(), r.value(), r.unit(),
                    r.measuredAt(), v.level().name(), v.message());
        }).toList();

        ctx.json(new EvaluatedReadingPage(items, rawPage.page(), rawPage.size(),
                rawPage.totalItems(), rawPage.totalPages()));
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
}
