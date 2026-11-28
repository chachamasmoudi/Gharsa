package gharsa.tcp;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import gharsa.service.ReadingService;

import java.io.*;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SensorTcpServer {

    private final int port;
    private final ReadingService readings;
    private final ObjectMapper mapper = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);
    private final ExecutorService pool = Executors.newCachedThreadPool();

    public SensorTcpServer(int port, ReadingService readings) {
        this.port = port;
        this.readings = readings;
    }

    public void start() {
        Thread t = new Thread(this::acceptLoop, "tcp-sensor-server");
        t.setDaemon(true);
        t.start();
    }

    private void acceptLoop() {
        try (ServerSocket server = new ServerSocket(port, 50, InetAddress.getLoopbackAddress())) {
            System.out.println("Serveur TCP capteurs en écoute sur 127.0.0.1:" + port);
            while (true) {
                Socket client = server.accept();
                pool.submit(() -> handle(client));
            }
        } catch (IOException e) {
            System.err.println("Serveur TCP arrêté : " + e.getMessage());
        }
    }

    private void handle(Socket client) {
        try (client;
             BufferedReader in = new BufferedReader(
                     new InputStreamReader(client.getInputStream(), StandardCharsets.UTF_8));
             PrintWriter out = new PrintWriter(
                     new OutputStreamWriter(client.getOutputStream(), StandardCharsets.UTF_8), true)) {
            client.setSoTimeout(120_000);
            String line;
            while ((line = in.readLine()) != null) {
                if (!line.isBlank()) {
                    out.println(process(line));
                }
            }
        } catch (IOException e) {
            // connexion fermée ou délai dépassé : rien à faire
        }
    }

    private String process(String line) {
        try {
            SensorMessage m = mapper.readValue(line, SensorMessage.class);
            readings.ingest(m);
            return "{\"status\":\"OK\"}";
        } catch (IllegalArgumentException e) {
            return error(e.getMessage());
        } catch (JsonProcessingException e) {
            return error("JSON invalide");
        } catch (RuntimeException e) {
            e.printStackTrace();
            return error("Erreur interne");
        }
    }

    private String error(String msg) {
        try {
            return mapper.writeValueAsString(Map.of("status", "ERROR", "error", msg));
        } catch (JsonProcessingException e) {
            return "{\"status\":\"ERROR\"}";
        }
    }
}