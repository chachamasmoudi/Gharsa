package gharsa.controller;

import gharsa.repository.SensorRepository;
import gharsa.service.PlotService;
import io.javalin.Javalin;
import io.javalin.http.BadRequestResponse;
import io.javalin.http.Context;

import java.util.Map;

public class SensorController {

    private final PlotService plots;
    private final SensorRepository sensors;

    public SensorController(PlotService plots, SensorRepository sensors) {
        this.plots = plots;
        this.sensors = sensors;
    }

    public void register(Javalin app) {
        app.get("/api/v1/plots/{id}/sensors", this::listSensors);
        app.get("/api/v1/plots/{id}/readings", this::listReadings);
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
}