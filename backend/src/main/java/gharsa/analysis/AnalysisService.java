package gharsa.analysis;

import gharsa.messaging.ReadingEvent;
import gharsa.repository.AnalysisRepository;
import gharsa.repository.AnalysisRepository.AlertPage;
import gharsa.repository.AnalysisRepository.AlertRecord;
import gharsa.repository.AnalysisRepository.AlertSummary;
import gharsa.repository.AnalysisRepository.ConditionState;

import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class AnalysisService {

    public static final int DEFAULT_FRESHNESS_MINUTES = 30;

    public record SensorStatus(String sensorType, double value, String unit, String measuredAt,
                               Level level, String message, String recommendation) {}

    public record PlotAnalysis(long plotId, Level status, String evaluatedAt,
                               int freshnessMinutes, List<SensorStatus> sensors) {}

    private final AnalysisRules rules;
    private final AnalysisRepository repo;
    private final AlertPublisher publisher;
    private final int freshnessMinutes;

    public AnalysisService(AnalysisRules rules, AnalysisRepository repo, AlertPublisher publisher) {
        this.rules = rules;
        this.repo = repo;
        this.publisher = publisher;
        this.freshnessMinutes = resolveFreshnessMinutes();
    }

    private static int resolveFreshnessMinutes() {
        String raw = System.getenv("GHARSA_READING_FRESHNESS_MINUTES");
        if (raw != null && !raw.isBlank()) {
            try {
                int parsed = Integer.parseInt(raw.trim());
                if (parsed > 0) return parsed;
            } catch (NumberFormatException ignored) {
                // fallback to default
            }
        }
        return DEFAULT_FRESHNESS_MINUTES;
    }

    private static int levelRank(String level) {
        if ("CRITICAL".equalsIgnoreCase(level)) return 2;
        if ("WARNING".equalsIgnoreCase(level)) return 1;
        return 0;
    }

    /**
     * Évalue chaque mesure reçue tout en séparant le cycle de vie de l'alerte (manuel)
     * du cycle de vie de la condition physique (récupération / escalade).
     */
    public synchronized void onReading(ReadingEvent e) {
        Rule.Verdict v = rules.evaluate(e.sensorType(), e.value(), e.unit());
        Optional<AlertRecord> open = repo.findOpen(e.plotId(), e.sensorType());
        Optional<ConditionState> cond = repo.findConditionState(e.plotId(), e.sensorType());

        if (v.level() == Level.HEALTHY) {
            // Ne jamais fermer automatiquement une alerte OPEN lors d'une amélioration capteur.
            // On enregistre uniquement la récupération de la condition environnementale.
            repo.upsertConditionState(e.plotId(), e.sensorType(), Level.HEALTHY.name(),
                    null, e.value(), e.measuredAt());
            return;
        }

        String incomingLevel = v.level().name();
        if (open.isPresent()) {
            AlertRecord existing = open.get();
            int existingRank = levelRank(existing.level());
            int incomingRank = levelRank(incomingLevel);

            if (incomingRank > existingRank) {
                // Escalade sur place : WARNING + OPEN -> CRITICAL + OPEN (même ID conservé)
                repo.updateOpen(existing.id(), incomingLevel, v.message(),
                        v.recommendation(), e.value(), e.measuredAt());
                AlertRecord escalated = repo.findById(existing.id()).orElse(existing);
                System.out.println("[ALERTE ESCALADÉE " + escalated.level() + "] parcelle "
                        + escalated.plotId() + " #" + escalated.id() + " : " + escalated.message());
                publisher.publish(escalated);
                repo.upsertConditionState(e.plotId(), e.sensorType(), incomingLevel,
                        null, e.value(), e.measuredAt());
            } else if (incomingRank == existingRank) {
                // Même condition toujours en cours : mettre à jour la dernière valeur sans dupliquer
                repo.updateOpen(existing.id(), existing.level(), v.message(),
                        v.recommendation(), e.value(), e.measuredAt());
                String handled = cond.map(ConditionState::handledLevel).orElse(null);
                repo.upsertConditionState(e.plotId(), e.sensorType(), incomingLevel,
                        handled, e.value(), e.measuredAt());
            } else {
                // Une alerte CRITICAL OPEN ne doit pas être dégradée ni refermée tant qu'elle n'est pas traitée
                String handled = cond.map(ConditionState::handledLevel).orElse(null);
                repo.upsertConditionState(e.plotId(), e.sensorType(), incomingLevel,
                        handled, e.value(), e.measuredAt());
            }
            return;
        }

        // Aucune alerte OPEN actuellement : vérifier si cette condition continue a déjà été traitée
        String handled = cond.map(ConditionState::handledLevel).orElse(null);
        boolean alreadyHandledOngoing = handled != null && levelRank(handled) >= levelRank(incomingLevel);
        if (alreadyHandledOngoing) {
            repo.upsertConditionState(e.plotId(), e.sensorType(), incomingLevel,
                    handled, e.value(), e.measuredAt());
            return;
        }

        // Nouvel événement (première détection, retour après récupération HEALTHY, ou escalade après WARNING traité)
        AlertRecord alert = repo.open(e.plotId(), e.sensorType(), incomingLevel,
                v.message(), v.recommendation(), e.value(), e.measuredAt());
        System.out.println("[ALERTE " + alert.level() + "] parcelle " + alert.plotId() + " : " + alert.message());
        publisher.publish(alert);
        repo.upsertConditionState(e.plotId(), e.sensorType(), incomingLevel,
                null, e.value(), e.measuredAt());
    }

    /** État actuel d'une parcelle d'après les mesures récentes de ses capteurs actifs. */
    public PlotAnalysis analyze(long plotId) {
        int activeSensors = repo.countActiveSensors(plotId);
        LocalDateTime now = LocalDateTime.now().withNano(0);
        LocalDateTime cutoff = now.minusMinutes(freshnessMinutes);

        List<SensorStatus> sensors = new ArrayList<>();
        int freshCount = 0;
        boolean hasCritical = false;
        boolean hasWarning = false;
        boolean hasStale = false;

        for (AnalysisRepository.Latest l : repo.latestReadings(plotId)) {
            if (!isFresh(l.measuredAt(), cutoff)) {
                hasStale = true;
                sensors.add(new SensorStatus(l.sensorType(), l.value(), l.unit(), l.measuredAt(),
                        Level.INSUFFICIENT_DATA,
                        "Mesure obsolète (> " + freshnessMinutes + " min)",
                        "Vérifier la transmission du capteur"));
                continue;
            }
            freshCount++;
            Rule.Verdict v = rules.evaluate(l.sensorType(), l.value(), l.unit());
            if (v.level() == Level.CRITICAL) hasCritical = true;
            else if (v.level() == Level.WARNING) hasWarning = true;
            sensors.add(new SensorStatus(l.sensorType(), l.value(), l.unit(), l.measuredAt(),
                    v.level(), v.message(), v.recommendation()));
        }

        Level overall;
        if (hasCritical) {
            overall = Level.CRITICAL;
        } else if (hasWarning) {
            overall = Level.WARNING;
        } else if (activeSensors == 0 || freshCount == 0 || hasStale || freshCount < activeSensors) {
            overall = Level.INSUFFICIENT_DATA;
        } else {
            overall = Level.HEALTHY;
        }

        return new PlotAnalysis(plotId, overall, now.toString(), freshnessMinutes, sensors);
    }

    private static boolean isFresh(String measuredAt, LocalDateTime cutoff) {
        if (measuredAt == null || measuredAt.isBlank()) return false;
        try {
            return !LocalDateTime.parse(measuredAt).isBefore(cutoff);
        } catch (DateTimeParseException e) {
            return false;
        }
    }

    public List<AlertRecord> alerts(long plotId, String status) {
        return repo.list(plotId, status);
    }

    public AlertPage alertHistory(long plotId, String status, String level, String sensorType,
                                  String from, String to, int page, int size) {
        return repo.listFiltered(plotId, status, level, sensorType, from, to, page, size);
    }

    public AlertSummary alertSummary(long plotId) {
        return repo.summarize(plotId);
    }

    public synchronized Optional<AlertRecord> updateAlertStatus(long plotId, long alertId, String targetStatus) {
        if (!"OPEN".equals(targetStatus) && !"CLOSED".equals(targetStatus)) {
            throw new IllegalArgumentException("status doit valoir OPEN ou CLOSED");
        }
        Optional<AlertRecord> found = repo.findById(alertId);
        if (found.isEmpty() || found.get().plotId() != plotId) {
            return Optional.empty();
        }
        AlertRecord current = found.get();
        if (current.status().equals(targetStatus)) {
            return Optional.of(current);
        }
        String now = LocalDateTime.now().withNano(0).toString();
        if ("CLOSED".equals(targetStatus)) {
            repo.close(alertId, now);
            Optional<ConditionState> cond = repo.findConditionState(plotId, current.sensorType());
            if (cond.isPresent() && !Level.HEALTHY.name().equals(cond.get().activeLevel())) {
                ConditionState cs = cond.get();
                String prevHandled = cs.handledLevel();
                String newHandled = (prevHandled == null || levelRank(current.level()) > levelRank(prevHandled))
                        ? current.level()
                        : prevHandled;
                repo.upsertConditionState(plotId, current.sensorType(), cs.activeLevel(),
                        newHandled, cs.lastValue(), cs.lastMeasuredAt());
            }
        } else {
            Optional<AlertRecord> existingOpen = repo.findOpen(plotId, current.sensorType());
            if (existingOpen.isPresent() && existingOpen.get().id() != alertId) {
                throw new IllegalStateException(
                        "Une alerte ouverte existe déjà pour ce capteur sur cette parcelle");
            }
            repo.reopen(alertId, now);
            Optional<ConditionState> cond = repo.findConditionState(plotId, current.sensorType());
            if (cond.isPresent()) {
                ConditionState cs = cond.get();
                repo.upsertConditionState(plotId, current.sensorType(), cs.activeLevel(),
                        null, cs.lastValue(), cs.lastMeasuredAt());
            }
        }
        return repo.findById(alertId);
    }
}
