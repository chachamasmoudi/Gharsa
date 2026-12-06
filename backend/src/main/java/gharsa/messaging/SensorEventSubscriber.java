package gharsa.messaging;

import com.fasterxml.jackson.databind.ObjectMapper;
import gharsa.analysis.AnalysisService;
import jakarta.jms.*;

import java.util.concurrent.CountDownLatch;

public class SensorEventSubscriber {

    private final ObjectMapper mapper = new ObjectMapper();
    private final AnalysisService analysis;
    private volatile boolean subscribed = false;

    public SensorEventSubscriber(AnalysisService analysis) {
        this.analysis = analysis;
    }

    public boolean isSubscribed() {
        return subscribed;
    }

    public void start() {
        Thread t = new Thread(this::run, "jms-subscriber");
        t.setDaemon(true);
        t.start();
    }

    private void run() {
        String password = JmsResources.password();
        if (password == null) {
            System.err.println("Abonné JMS désactivé : variable GHARSA_BROKER_PASSWORD non définie");
            return;
        }
        while (true) {
            try {
                ConnectionFactory cf = JmsResources.connectionFactory();
                Topic topic = JmsResources.topic(JmsResources.SENSOR_EVENTS);
                CountDownLatch lost = new CountDownLatch(1);
                try (JMSContext ctx = cf.createContext(JmsResources.user(), password)) {
                    ctx.setExceptionListener(e -> {
                        subscribed = false;
                        lost.countDown();
                    });
                    JMSConsumer consumer = ctx.createConsumer(topic);
                    consumer.setMessageListener(this::onMessage);
                    subscribed = true;
                    System.out.println("Abonné JMS actif sur " + JmsResources.SENSOR_EVENTS);
                    lost.await();
                } finally {
                    subscribed = false;
                }
            } catch (InterruptedException e) {
                subscribed = false;
                return;
            } catch (Exception e) {
                subscribed = false;
                System.err.println("Abonné JMS : " + e.getMessage() + " (nouvelle tentative dans 10 s)");
            }
            try {
                Thread.sleep(10_000);
            } catch (InterruptedException e) {
                return;
            }
        }
    }

    private void onMessage(Message message) {
        try {
            if (message instanceof TextMessage tm) {
                String text = tm.getText();
                System.out.println("[JMS " + JmsResources.SENSOR_EVENTS + "] " + text);
                analysis.onReading(mapper.readValue(text, ReadingEvent.class));
            }
        } catch (JMSException e) {
            System.err.println("Abonné JMS : message illisible : " + e.getMessage());
        } catch (Exception e) {
            // une erreur d'analyse ne doit pas arrêter l'abonné
            System.err.println("Analyse : échec sur un événement : " + e.getMessage());
        }
    }
}