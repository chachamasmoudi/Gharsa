package gharsa;

import gharsa.config.AuthFilter;
import gharsa.config.Database;
import gharsa.controller.AuthController;
import gharsa.controller.PlotController;
import gharsa.controller.SensorController;
import gharsa.repository.PlotRepository;
import gharsa.repository.SensorRepository;
import gharsa.repository.UserRepository;
import gharsa.service.AuthService;
import gharsa.service.PlotService;
import gharsa.service.ReadingService;
import gharsa.service.TokenService;
import gharsa.tcp.SensorTcpServer;
import io.javalin.Javalin;
import gharsa.messaging.SensorEventPublisher;
import gharsa.messaging.SensorEventSubscriber;
import gharsa.analysis.AlertPublisher;
import gharsa.analysis.AnalysisRules;
import gharsa.analysis.AnalysisService;
import gharsa.controller.AnalysisController;
import gharsa.controller.AiController;
import gharsa.controller.WeatherController;
import gharsa.repository.AnalysisRepository;

import java.util.Map;

public class App {

    public static void main(String[] args) {
        Database.init();
        Javalin app = Javalin.create(config -> {
            // Le frontend sera servi depuis une autre origine : on autorise CORS
            config.bundledPlugins.enableCors(cors ->
                    cors.addRule(rule -> rule.anyHost())
            );
        });

        TokenService tokens = new TokenService();
        AuthFilter.register(app, tokens);

        app.get("/api/v1/health", ctx -> ctx.json(Map.of("status", "ok", "service", "gharsa-backend")));
        new AuthController(new AuthService(new UserRepository()), tokens).register(app);

        PlotService plotService = new PlotService(new PlotRepository());
        new PlotController(plotService).register(app);
        new AiController(plotService).register(app);
        new WeatherController().register(app);

        AnalysisRules rules = AnalysisRules.load();
        SensorRepository sensorRepository = new SensorRepository();
        new SensorController(plotService, sensorRepository, rules).register(app);

        // Analyse agricole
        AnalysisService analysisService = new AnalysisService(
                rules, new AnalysisRepository(), new AlertPublisher());
        new AnalysisController(plotService, analysisService).register(app);

        SensorEventPublisher publisher = new SensorEventPublisher();
        SensorEventSubscriber subscriber = new SensorEventSubscriber(analysisService);
        subscriber.start();
        new gharsa.messaging.AlertSubscriber().start();
        new SensorTcpServer(9090, new ReadingService(
                sensorRepository, publisher, subscriber::isSubscribed, analysisService::onReading)).start();

        app.start(7070);
    }
}
