package gharsa.service;

import gharsa.messaging.ReadingEvent;
import gharsa.messaging.SensorEventPublisher;
import gharsa.model.Sensor;
import gharsa.repository.SensorRepository;
import gharsa.tcp.SensorMessage;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public class ReadingService {

    private static final Map<String, double[]> RANGES = Map.of(
            "SOIL_MOISTURE", new double[]{0, 100},
            "SOIL_TEMPERATURE", new double[]{-20, 80},
            "AIR_HUMIDITY", new double[]{0, 100},
            "LIGHT_INTENSITY", new double[]{0, 200000});

    private final SensorRepository sensors;
    private final SensorEventPublisher publisher;
    private final BooleanSupplier jmsSubscriberActive;
    private final Consumer<ReadingEvent> localAnalysis;

    public ReadingService(SensorRepository sensors, SensorEventPublisher publisher) {
        this(sensors, publisher, () -> false, event -> {});
    }

    public ReadingService(SensorRepository sensors, SensorEventPublisher publisher,
                          Consumer<ReadingEvent> localAnalysis) {
        this(sensors, publisher, () -> false, localAnalysis);
    }

    public ReadingService(SensorRepository sensors, SensorEventPublisher publisher,
                          BooleanSupplier jmsSubscriberActive, Consumer<ReadingEvent> localAnalysis) {
        this.sensors = sensors;
        this.publisher = publisher;
        this.jmsSubscriberActive = jmsSubscriberActive;
        this.localAnalysis = localAnalysis;
    }

    public void ingest(SensorMessage m) {
        if (m == null || m.plotId() == null || m.sensorType() == null
                || m.value() == null || m.unit() == null) {
            throw new IllegalArgumentException("Champs requis : plotId, sensorType, value, unit");
        }
        double[] range = RANGES.get(m.sensorType());
        if (range == null) {
            throw new IllegalArgumentException("Type de capteur inconnu : " + m.sensorType());
        }
        double v = m.value();
        if (Double.isNaN(v) || v < range[0] || v > range[1]) {
            throw new IllegalArgumentException("Valeur hors limites pour " + m.sensorType());
        }
        Sensor s = sensors.findByPlotAndType(m.plotId(), m.sensorType())
                .orElseThrow(() -> new IllegalArgumentException("Capteur introuvable pour cette parcelle"));
        if (!s.active()) {
            throw new IllegalArgumentException("Capteur désactivé");
        }
        if (!s.unit().equals(m.unit())) {
            throw new IllegalArgumentException("Unité incorrecte (attendue : " + s.unit() + ")");
        }
        String ts;
        if (m.timestamp() == null || m.timestamp().isBlank()) {
            ts = DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(LocalDateTime.now().withNano(0));
        } else {
            try {
                ts = DateTimeFormatter.ISO_LOCAL_DATE_TIME.format(LocalDateTime.parse(m.timestamp()));
            } catch (DateTimeParseException e) {
                throw new IllegalArgumentException("timestamp invalide (format : 2026-11-25T10:30:00)");
            }
        }
        sensors.insertReading(s.id(), v, ts);
        ReadingEvent event = new ReadingEvent(m.plotId(), m.sensorType(), v, m.unit(), ts);
        boolean publishedToJms = publisher.publish(event);
        if (!(publishedToJms && jmsSubscriberActive.getAsBoolean())) {
            localAnalysis.accept(event);
        }
    }
}
