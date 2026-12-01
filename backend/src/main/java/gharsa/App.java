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

import java.util.Map;

public class App {

    public static void main(String[] args) {
        Database.init();
        String pw = System.getenv("GHARSA_BROKER_PASSWORD");
        String usr = System.getenv("GHARSA_BROKER_USER");
        System.out.println("Diagnostic JMS : utilisateur=[" + usr + "] longueur du mot de passe="
                + (pw == null ? "absent" : pw.length()));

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

        SensorRepository sensorRepository = new SensorRepository();
        new SensorController(plotService, sensorRepository).register(app);
        SensorEventPublisher publisher = new SensorEventPublisher();
        new SensorEventSubscriber().start();
        new SensorTcpServer(9090, new ReadingService(sensorRepository, publisher)).start();

        app.start(7070);
    }
}