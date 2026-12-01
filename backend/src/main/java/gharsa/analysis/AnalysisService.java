package gharsa.analysis;

import gharsa.messaging.ReadingEvent;
import gharsa.repository.AnalysisRepository;
import gharsa.repository.AnalysisRepository.AlertRecord;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class AnalysisService {

    public record SensorStatus(String sensorType, double value, String unit, String measuredAt,
                               Level level, String message, String recommendation) {}

    public record PlotAnalysis(long plotId, Level status, String evaluatedAt, List<SensorStatus> sensors) {}

    private final AnalysisRules rules;
    private final AnalysisRepository repo;
    private final AlertPublisher publisher;

    public AnalysisService(AnalysisRules rules, AnalysisRepository repo, AlertPublisher publisher) {
        this.rules = rules;
        this.repo = repo;
        this.publisher = publisher;
    }

    /** Appelé pour chaque événement reçu sur topic/sensor-events. */
    public void onReading(ReadingEvent e) {
        Rule.Verdict v = rules.evaluate(e.sensorType(), e.value(), e.unit());
        Optional<AlertRecord> open = repo.findOpen(e.plotId(), e.sensorType());

        if (v.level() == Level.HEALTHY) {
            open.ifPresent(a -> repo.close(a.id(), e.measuredAt()));
            return;
        }
        if (open.isPresent()) {
            if (open.get().level().equals(v.level().name())) {
                return; // même alerte déjà ouverte : pas de doublon
            }
            repo.close(open.get().id(), e.measuredAt()); // le niveau a changé : on remplace
        }
        AlertRecord alert = repo.open(e.plotId(), e.sensorType(), v.level().name(),
                v.message(), v.recommendation(), e.value(), e.measuredAt());
        System.out.println("[ALERTE " + alert.level() + "] parcelle " + alert.plotId() + " : " + alert.message());
        publisher.publish(alert);
    }

    /** État actuel d'une parcelle d'après la dernière mesure de chaque capteur. */
    public PlotAnalysis analyze(long plotId) {
        List<SensorStatus> sensors = new ArrayList<>();
        for (AnalysisRepository.Latest l : repo.latestReadings(plotId)) {
            Rule.Verdict v = rules.evaluate(l.sensorType(), l.value(), l.unit());
            sensors.add(new SensorStatus(l.sensorType(), l.value(), l.unit(), l.measuredAt(),
                    v.level(), v.message(), v.recommendation()));
        }
        Level overall = sensors.stream().map(SensorStatus::level).max(Comparator.naturalOrder()).orElse(Level.HEALTHY);
        return new PlotAnalysis(plotId, overall, LocalDateTime.now().withNano(0).toString(), sensors);
    }

    public List<AlertRecord> alerts(long plotId, String status) {
        return repo.list(plotId, status);
    }
}