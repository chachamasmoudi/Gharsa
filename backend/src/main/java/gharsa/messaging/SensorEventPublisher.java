package gharsa.messaging;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.jms.*;

import javax.naming.NamingException;

public class SensorEventPublisher {

    private final ObjectMapper mapper = new ObjectMapper();
    private JMSContext context;
    private JMSProducer producer;
    private Topic topic;
    private boolean warnedNoPassword = false;
    private long retryAfter = 0;

    // Synchronisé : plusieurs threads TCP peuvent publier en même temps
    public synchronized boolean publish(ReadingEvent event) {
        String password = JmsResources.password();
        if (password == null) {
            if (!warnedNoPassword) {
                System.err.println("JMS désactivé : variable GHARSA_BROKER_PASSWORD non définie");
                warnedNoPassword = true;
            }
            return false;
        }
        if (System.currentTimeMillis() < retryAfter) {
            return false;
        }
        try {
            if (context == null) {
                ConnectionFactory cf = JmsResources.connectionFactory();
                topic = JmsResources.topic(JmsResources.SENSOR_EVENTS);
                context = cf.createContext(JmsResources.user(), password);
                producer = context.createProducer();
                System.out.println("Producteur JMS connecté (" + JmsResources.SENSOR_EVENTS + ")");
            }
            producer.send(topic, mapper.writeValueAsString(event));
            return true;
        } catch (JsonProcessingException e) {
            System.err.println("JMS : événement non sérialisable : " + e.getMessage());
            return false;
        } catch (JMSRuntimeException | NamingException e) {
            System.err.println("JMS : publication impossible (" + e.getMessage() + "), nouvelle tentative dans 10 s");
            retryAfter = System.currentTimeMillis() + 10_000;
            closeQuietly();
            return false;
        }
    }

    private void closeQuietly() {
        try {
            if (context != null) context.close();
        } catch (RuntimeException ignored) {
            // rien à faire
        }
        context = null;
        producer = null;
    }
}