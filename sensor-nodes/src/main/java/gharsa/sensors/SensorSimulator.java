package gharsa.sensors;

import java.io.*;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.concurrent.CountDownLatch;

/**
 * Simulateur des 4 capteurs virtuels d'une parcelle.
 * Usage : SensorSimulator <plotId> [intervalleSecondes=5] [vitesse=1] [mode=RANDOM]
 * Modes : NORMAL, WARNING, CRITICAL, RANDOM.
 * La vitesse accélère le cycle jour/nuit (60 = une journée en 24 minutes).
 */
public class SensorSimulator {

    public enum Mode {
        NORMAL, WARNING, CRITICAL, RANDOM;

        public static Mode parse(String raw) {
            if (raw == null || raw.isBlank()) return RANDOM;
            try {
                return Mode.valueOf(raw.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("Mode inconnu : " + raw + " (attendu : NORMAL, WARNING, CRITICAL ou RANDOM)");
            }
        }
    }

    private static final String HOST = "127.0.0.1";
    private static final int PORT = 9090;

    private static final String[][] SENSORS = {
            {"SOIL_MOISTURE", "%"},
            {"SOIL_TEMPERATURE", "\u00B0C"},
            {"AIR_HUMIDITY", "%"},
            {"LIGHT_INTENSITY", "lux"}
    };

    public static void main(String[] args) throws InterruptedException {
        List<String> positional = new ArrayList<>();
        Mode mode = Mode.parse(System.getProperty("gharsa.sim.mode", "RANDOM"));
        for (String arg : args) {
            if (arg.startsWith("--mode=")) {
                mode = Mode.parse(arg.substring("--mode=".length()));
            } else {
                positional.add(arg);
            }
        }
        if (positional.isEmpty()) {
            System.out.println("Usage : SensorSimulator <plotId> [intervalleSecondes=5] [vitesse=1] [mode=RANDOM|NORMAL|WARNING|CRITICAL]");
            return;
        }
        long plotId = Long.parseLong(positional.get(0));
        int intervalSec = positional.size() > 1 ? Integer.parseInt(positional.get(1)) : 5;
        double speed = positional.size() > 2 ? Double.parseDouble(positional.get(2)) : 1.0;
        if (positional.size() > 3) {
            mode = Mode.parse(positional.get(3));
        }
        if (intervalSec < 1 || intervalSec > 100) {
            System.out.println("L'intervalle doit être entre 1 et 100 secondes");
            return;
        }
        System.out.println("Simulation de la parcelle " + plotId + " : une mesure toutes les "
                + intervalSec + " s, vitesse x" + speed + ", mode=" + mode + " (Ctrl+C pour arrêter)");

        for (String[] s : SENSORS) {
            Thread t = new Thread(new Node(plotId, s[0], s[1], intervalSec, speed, mode), "node-" + s[0]);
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
        private final Mode mode;
        private final Random rnd = new Random();

        private double noise = 0;
        private double moisture = 55 + new Random().nextDouble() * 10;
        private Mode randomRegime = Mode.NORMAL;
        private int regimeTicksRemaining = 0;
        private int tickCount = 0;

        Node(long plotId, String type, String unit, int intervalSec, double speed, Mode mode) {
            this.plotId = plotId;
            this.type = type;
            this.unit = unit;
            this.intervalSec = intervalSec;
            this.speed = speed;
            this.mode = mode;
        }

        private static double clamp(double v, double min, double max) {
            return Math.max(min, Math.min(max, v));
        }

        private double between(double min, double max) {
            return min + rnd.nextDouble() * (max - min);
        }

        // Heure simulée (0 à 24) : égale à l'heure réelle quand la vitesse vaut 1
        private double simHour() {
            double secOfDay = LocalTime.now().toSecondOfDay();
            return ((secOfDay * speed) % 86400) / 3600.0;
        }

        private Mode effectiveMode() {
            if (mode != Mode.RANDOM) return mode;
            if (regimeTicksRemaining <= 0) {
                double p = rnd.nextDouble();
                if (p < 0.60) {
                    randomRegime = Mode.NORMAL;
                    regimeTicksRemaining = 4 + rnd.nextInt(5);
                } else if (p < 0.85) {
                    randomRegime = Mode.WARNING;
                    regimeTicksRemaining = 2 + rnd.nextInt(3);
                } else {
                    randomRegime = Mode.CRITICAL;
                    regimeTicksRemaining = 1 + rnd.nextInt(3);
                }
            }
            regimeTicksRemaining--;
            return randomRegime;
        }

        private double nextNormalValue(double h) {
            return switch (type) {
                case "LIGHT_INTENSITY" -> {
                    double s = Math.sin(Math.PI * (h - 6) / 12);
                    double base = s > 0 ? s * 80000 : 0;
                    yield clamp(base * (0.9 + rnd.nextDouble() * 0.2), 0, 95000);
                }
                case "SOIL_TEMPERATURE" -> {
                    double base = 18 + 6 * Math.sin(2 * Math.PI * (h - 9) / 24);
                    noise = clamp(noise + rnd.nextGaussian() * 0.25, -2, 2);
                    yield clamp(base + noise, 10.0, 29.0);
                }
                case "AIR_HUMIDITY" -> {
                    double base = 58 - 14 * Math.sin(2 * Math.PI * (h - 9) / 24);
                    noise = clamp(noise + rnd.nextGaussian() * 0.6, -4, 4);
                    yield clamp(base + noise, 34.0, 80.0);
                }
                default -> { // SOIL_MOISTURE healthy range: (30, 75)
                    double simHours = intervalSec * speed / 3600.0;
                    moisture -= simHours * (0.8 + rnd.nextDouble() * 0.5);
                    if (moisture < 36.0) {
                        moisture = between(48.0, 68.0);
                    }
                    moisture = clamp(moisture, 34.0, 70.0);
                    yield moisture;
                }
            };
        }

        private double nextWarningValue() {
            boolean highSide = (tickCount % 2 == 1);
            return switch (type) {
                case "LIGHT_INTENSITY" -> between(112000, 127000); // warningHigh: 110000, criticalHigh: 130000
                case "SOIL_TEMPERATURE" -> highSide ? between(32.5, 37.2) : between(4.0, 7.6); // 8 / 32
                case "AIR_HUMIDITY" -> highSide ? between(85.5, 93.5) : between(21.5, 29.5); // 30 / 85
                default -> { // SOIL_MOISTURE: 30 / 75
                    moisture = highSide ? between(75.5, 83.5) : between(22.0, 29.5);
                    yield moisture;
                }
            };
        }

        private double nextCriticalValue() {
            boolean highSide = (tickCount % 2 == 1);
            return switch (type) {
                case "LIGHT_INTENSITY" -> between(132000, 155000); // criticalHigh: 130000
                case "SOIL_TEMPERATURE" -> highSide ? between(38.5, 45.5) : between(0.5, 2.7); // 3 / 38
                case "AIR_HUMIDITY" -> highSide ? between(95.5, 99.0) : between(10.0, 19.0); // 20 / 95
                default -> { // SOIL_MOISTURE: 20 / 85
                    moisture = highSide ? between(86.0, 96.0) : between(8.0, 19.0);
                    yield moisture;
                }
            };
        }

        private double nextValue() {
            tickCount++;
            double h = simHour();
            Mode active = effectiveMode();
            double v = switch (active) {
                case NORMAL -> nextNormalValue(h);
                case WARNING -> nextWarningValue();
                case CRITICAL -> nextCriticalValue();
                case RANDOM -> nextNormalValue(h);
            };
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
