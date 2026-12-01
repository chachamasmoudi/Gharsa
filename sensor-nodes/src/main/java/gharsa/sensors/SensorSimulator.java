package gharsa.sensors;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.CountDownLatch;

/**
 * Simulateur des 4 capteurs virtuels d'une parcelle.
 * Usage : SensorSimulator <plotId> [intervalleSecondes=5] [vitesse=1]
 * La vitesse accélère le cycle jour/nuit (60 = une journée en 24 minutes).
 */
public class SensorSimulator {

    private static final String HOST = "127.0.0.1";
    private static final int PORT = 9090;

    private static final String[][] SENSORS = {
            {"SOIL_MOISTURE", "%"},
            {"SOIL_TEMPERATURE", "\u00B0C"},
            {"AIR_HUMIDITY", "%"},
            {"LIGHT_INTENSITY", "lux"}
    };

    public static void main(String[] args) throws InterruptedException {
        if (args.length < 1) {
            System.out.println("Usage : SensorSimulator <plotId> [intervalleSecondes=5] [vitesse=1]");
            return;
        }
        long plotId = Long.parseLong(args[0]);
        int intervalSec = args.length > 1 ? Integer.parseInt(args[1]) : 5;
        double speed = args.length > 2 ? Double.parseDouble(args[2]) : 1.0;
        if (intervalSec < 1 || intervalSec > 100) {
            System.out.println("L'intervalle doit être entre 1 et 100 secondes");
            return;
        }
        System.out.println("Simulation de la parcelle " + plotId + " : une mesure toutes les "
                + intervalSec + " s, vitesse x" + speed + " (Ctrl+C pour arrêter)");

        for (String[] s : SENSORS) {
            Thread t = new Thread(new Node(plotId, s[0], s[1], intervalSec, speed), "node-" + s[0]);
            t.start();
        }
        new CountDownLatch(1).await();
    }

    static class Node implements Runnable {
        private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

        private final long plotId;
        private final String type;
        private final String unit;
        private final int intervalSec;
        private final double speed;
        private final Random rnd = new Random();

        private double noise = 0;
        private double moisture = 55 + new Random().nextDouble() * 10;

        Node(long plotId, String type, String unit, int intervalSec, double speed) {
            this.plotId = plotId;
            this.type = type;
            this.unit = unit;
            this.intervalSec = intervalSec;
            this.speed = speed;
        }

        private static double clamp(double v, double min, double max) {
            return Math.max(min, Math.min(max, v));
        }

        // Heure simulée (0 à 24) : égale à l'heure réelle quand la vitesse vaut 1
        private double simHour() {
            double secOfDay = LocalTime.now().toSecondOfDay();
            return ((secOfDay * speed) % 86400) / 3600.0;
        }

        private double nextValue() {
            double h = simHour();
            double v;
            switch (type) {
                case "LIGHT_INTENSITY" -> {
                    double s = Math.sin(Math.PI * (h - 6) / 12);
                    double base = s > 0 ? s * 80000 : 0;
                    v = clamp(base * (0.9 + rnd.nextDouble() * 0.2), 0, 200000);
                }
                case "SOIL_TEMPERATURE" -> {
                    double base = 18 + 6 * Math.sin(2 * Math.PI * (h - 9) / 24);
                    noise = clamp(noise + rnd.nextGaussian() * 0.1, -1, 1);
                    v = base + noise;
                }
                case "AIR_HUMIDITY" -> {
                    double base = 62 - 22 * Math.sin(2 * Math.PI * (h - 9) / 24);
                    noise = clamp(noise + rnd.nextGaussian() * 0.5, -4, 4);
                    v = clamp(base + noise, 5, 100);
                }
                default -> { // SOIL_MOISTURE
                    double simHours = intervalSec * speed / 3600.0;
                    moisture -= simHours * (1.0 + rnd.nextDouble() * 0.6); // séchage progressif
                    if (moisture < 30 && rnd.nextDouble() < 0.2) {
                        moisture += 30 + rnd.nextDouble() * 10; // irrigation ou pluie
                    }
                    moisture = clamp(moisture, 0, 100);
                    v = moisture;
                }
            }
            return Math.round(v * 100) / 100.0;
        }

        private void log(String msg) {
            System.out.println("[" + type + "] " + msg);
        }

        @Override
        public void run() {
            while (!Thread.currentThread().isInterrupted()) {
                try (Socket socket = new Socket(HOST, PORT);
                     BufferedWriter out = new BufferedWriter(
                             new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8));
                     BufferedReader in = new BufferedReader(
                             new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                    socket.setSoTimeout(10_000);
                    log("connecté au serveur TCP");
                    while (true) {
                        double v = nextValue();
                        String ts = ISO.format(LocalDateTime.now().withNano(0));
                        String json = String.format(Locale.ROOT,
                                "{\"plotId\":%d,\"sensorType\":\"%s\",\"value\":%.2f,\"unit\":\"%s\",\"timestamp\":\"%s\"}",
                                plotId, type, v, unit, ts);
                        out.write(json);
                        out.newLine();
                        out.flush();
                        String ack = in.readLine();
                        if (ack == null) {
                            throw new IOException("connexion fermée par le serveur");
                        }
                        log(String.format(Locale.ROOT, "%.2f -> %s", v, ack));
                        Thread.sleep(intervalSec * 1000L);
                    }
                } catch (InterruptedException e) {
                    return;
                } catch (IOException e) {
                    log("erreur : " + e.getMessage() + " (nouvelle tentative dans 5 s)");
                    try {
                        Thread.sleep(5000);
                    } catch (InterruptedException ie) {
                        return;
                    }
                }
            }
        }
    }
}