package gharsa.analysis;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;

public class AnalysisRules {

    private final Map<String, Rule> rules;

    private AnalysisRules(Map<String, Rule> rules) {
        this.rules = rules;
    }

    public static AnalysisRules load() {
        try (InputStream in = AnalysisRules.class.getResourceAsStream("/analysis-rules.json")) {
            if (in == null) {
                throw new IllegalStateException("analysis-rules.json introuvable dans resources");
            }
            Map<String, Rule> map = new ObjectMapper().readValue(in, new TypeReference<Map<String, Rule>>() {});
            return new AnalysisRules(map);
        } catch (IOException e) {
            throw new RuntimeException("Lecture de analysis-rules.json impossible", e);
        }
    }

    public Rule.Verdict evaluate(String sensorType, double value, String unit) {
        Rule rule = rules.get(sensorType);
        if (rule == null) {
            return new Rule.Verdict(Level.HEALTHY, "Aucune règle pour " + sensorType, "Aucune action requise");
        }
        return rule.evaluate(value, unit);
    }
}