package gharsa.controller;
import java.sql.SQLException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import gharsa.config.Database;
import gharsa.model.Plot;
import gharsa.service.PlotService;
import io.javalin.Javalin;
import io.javalin.http.Context;
import io.javalin.http.UploadedFile;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;

/** Keeps the AI service private: browsers call Java, Java calls FastAPI. */
public class AiController {
    private final PlotService plots;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient client = HttpClient.newBuilder()
            .version(HttpClient.Version.HTTP_1_1)
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final String aiBase = System.getenv().getOrDefault("GHARSA_AI_URL", "http://localhost:8000");

    public AiController(PlotService plots) { this.plots = plots; }

    public void register(Javalin app) {
        app.post("/api/v1/plots/{id}/diagnosis/{specialist}", this::diagnose);
    }

    private void diagnose(Context ctx) {
        long id;
        try { id = Long.parseLong(ctx.pathParam("id")); }
        catch (NumberFormatException e) { ctx.status(400).json(Map.of("error", "Identifiant de parcelle invalide")); return; }
        String specialist = ctx.pathParam("specialist").toLowerCase();
        if (!specialist.equals("leaf") && !specialist.equals("branch")) {
            ctx.status(400).json(Map.of("error", "Spécialiste invalide: leaf ou branch attendu")); return;
        }
        Plot plot = plots.get(id, ctx.<Long>attribute("userId")).orElse(null);
        if (plot == null) { ctx.status(404).json(Map.of("error", "Parcelle introuvable")); return; }
        if (plot.cropType() == null || !plot.cropType().toLowerCase().contains("oliv")) {
            ctx.status(422).json(Map.of("error", "Le diagnostic IA est réservé aux parcelles d'oliviers")); return;
        }
        UploadedFile upload = ctx.uploadedFile("image");
        if (upload == null) { ctx.status(400).json(Map.of("error", "Une image est obligatoire")); return; }
        String contentType = upload.contentType();
        if (contentType == null || !(contentType.equals("image/jpeg") || contentType.equals("image/png") || contentType.equals("image/webp"))) {
            ctx.status(415).json(Map.of("error", "Format accepté: JPEG, PNG ou WebP")); return;
        }
        try {
            byte[] image = upload.content().readAllBytes();
            if (image.length == 0 || image.length > 10 * 1024 * 1024) throw new IllegalArgumentException("Image vide ou trop volumineuse (10 Mo maximum)");
            String boundary = "----Gharsa" + UUID.randomUUID();
            byte[] body = multipart(boundary, contentType, upload.filename(), image);
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(aiBase + "/api/v1/ai/olive-" + specialist + "/predict"))
                    .timeout(Duration.ofSeconds(90))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(body)).build();
            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            System.out.println("========== AI DEBUG ==========");
System.out.println("AI HTTP STATUS: " + response.statusCode());
System.out.println("AI RESPONSE BODY: " + response.body());
System.out.println("AI REQUEST URL: " + aiBase + "/api/v1/ai/olive-" + specialist + "/predict");
System.out.println("========== END AI DEBUG ==========");

JsonNode result = mapper.readTree(response.body());

if (response.statusCode() >= 400) {
    ctx.status(response.statusCode()).json(
        Map.of("error", response.body())
    );
    return;
}
            persist(id, ctx.<Long>attribute("userId"), specialist, image, result);
            ctx.json(result);
        } catch (IllegalArgumentException e) {
    ctx.status(400).json(Map.of("error", e.getMessage()));

} catch (SQLException e) {
    e.printStackTrace();
    ctx.status(500).json(Map.of("error", "Erreur lors de la sauvegarde du diagnostic"));

} catch (IOException e) {
    e.printStackTrace();
    ctx.status(503).json(Map.of("error", "Le service IA est indisponible"));

} catch (InterruptedException e) {
    Thread.currentThread().interrupt();
    ctx.status(503).json(Map.of("error", "La requête a été interrompue"));
}
    }

    private byte[] multipart(String boundary, String contentType, String filename, byte[] image) throws IOException {
        String safeName = (filename == null || filename.isBlank()) ? "image" : filename.replaceAll("[^A-Za-z0-9._-]", "_");
        var out = new java.io.ByteArrayOutputStream();
        out.write(("--" + boundary + "\r\nContent-Disposition: form-data; name=\"image\"; filename=\"" + safeName + "\"\r\nContent-Type: " + contentType + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
        out.write(image);
        out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));
        return out.toByteArray();
    }

    private void persist(long plotId, long userId, String specialist, byte[] image, JsonNode result)
        throws IOException, SQLException {
        Path uploadDir = Path.of(System.getenv().getOrDefault("GHARSA_UPLOAD_DIR", "uploads"));
        Files.createDirectories(uploadDir);
        Path destination = uploadDir.resolve(UUID.randomUUID() + "-" + specialist + ".image");
        Files.write(destination, image);
        try (var connection = Database.getConnection()) {
            connection.setAutoCommit(false);
            try (var imageInsert = connection.prepareStatement("INSERT INTO uploaded_images(plot_id,user_id,file_path,image_type) VALUES(?,?,?,?)", java.sql.Statement.RETURN_GENERATED_KEYS)) {
                imageInsert.setLong(1, plotId); imageInsert.setLong(2, userId);
                imageInsert.setString(3, destination.toString()); imageInsert.setString(4, specialist);
                imageInsert.executeUpdate();
                try (var keys = imageInsert.getGeneratedKeys(); var analysisInsert = connection.prepareStatement("INSERT INTO disease_analyses(image_id,model_name,predicted_class,confidence) VALUES(?,?,?,?)")) {
                    keys.next(); analysisInsert.setLong(1, keys.getLong(1));
                    analysisInsert.setString(2, result.path("model").asText());
                    analysisInsert.setString(3, result.path("predicted_class").asText());
                    analysisInsert.setDouble(4, result.path("confidence").asDouble());
                    analysisInsert.executeUpdate();
                }
            }
            connection.commit();
        }
    }
}
