package gharsa.analysis;

import java.util.Locale;

/** Règle à seuils pour un type de capteur (chargée depuis analysis-rules.json). Un seuil absent est ignoré. */
public record Rule(String label,
                   Double warningLow, Double criticalLow,
                   Double warningHigh, Double criticalHigh,
                   String lowAdvice, String highAdvice) {

    public record Verdict(Level level, String message, String recommendation) {}

    public Verdict evaluate(double v, String unit) {
        if (criticalLow != null && v <= criticalLow) return verdict(Level.CRITICAL, true, v, unit);
        if (criticalHigh != null && v >= criticalHigh) return verdict(Level.CRITICAL, false, v, unit);
        if (warningLow != null && v <= warningLow) return verdict(Level.WARNING, true, v, unit);
        if (warningHigh != null && v >= warningHigh) return verdict(Level.WARNING, false, v, unit);
        return new Verdict(Level.HEALTHY, label + " normale", "Aucune action requise");
    }

    private Verdict verdict(Level level, boolean low, double v, String unit) {
        String msg = String.format(Locale.ROOT, "%s trop %s : %.1f %s", label, low ? "basse" : "élevée", v, unit);
        return new Verdict(level, msg, low ? lowAdvice : highAdvice);
    }
}