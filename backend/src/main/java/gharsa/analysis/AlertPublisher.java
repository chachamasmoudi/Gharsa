package gharsa.analysis;

import com.fasterxml.jackson.databind.ObjectMapper;
import gharsa.messaging.JmsResources;
import gharsa.repository.AnalysisRepository.AlertRecord;
import jakarta.jms.JMSContext;
import jakarta.jms.Topic;

/** Publie les alertes ouvertes sur topic/agri-alerts. Une erreur JMS ne doit jamais bloquer l'analyse. */
public class AlertPublisher {

    public static final String AGRI_ALERTS = "topic/agri-alerts";

    private final ObjectMapper mapper = new ObjectMapper();

    public void publish(AlertRecord alert) {
        String password = JmsResources.password();
        if (password == null) {
            return;
        }
        try (JMSContext ctx = JmsResources.connectionFactory().createContext(JmsResources.user(), password)) {
            Topic topic = JmsResources.topic(AGRI_ALERTS);
            ctx.createProducer().send(topic, mapper.writeValueAsString(alert));
        } catch (Exception e) {
            System.err.println("Publication de l'alerte impossible : " + e.getMessage());
        }
    }
}