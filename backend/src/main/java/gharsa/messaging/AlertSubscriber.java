package gharsa.messaging;

import gharsa.analysis.AlertPublisher;
import jakarta.jms.*;

import java.util.concurrent.CountDownLatch;

public class AlertSubscriber {

    public void start() {
        Thread t = new Thread(this::run, "jms-alert-subscriber");
        t.setDaemon(true);
        t.start();
    }

    private void run() {
        String password = JmsResources.password();
        if (password == null) return;
        while (true) {
            try {
                Topic topic = JmsResources.topic(AlertPublisher.AGRI_ALERTS);
                CountDownLatch lost = new CountDownLatch(1);
                try (JMSContext ctx = JmsResources.connectionFactory().createContext(JmsResources.user(), password)) {
                    ctx.setExceptionListener(e -> lost.countDown());
                    ctx.createConsumer(topic).setMessageListener(m -> {
                        try {
                            if (m instanceof TextMessage tm) {
                                System.out.println("[JMS " + AlertPublisher.AGRI_ALERTS + "] " + tm.getText());
                            }
                        } catch (JMSException e) {
                            System.err.println("Alerte illisible : " + e.getMessage());
                        }
                    });
                    System.out.println("Abonné JMS actif sur " + AlertPublisher.AGRI_ALERTS);
                    lost.await();
                }
            } catch (InterruptedException e) {
                return;
            } catch (Exception e) {
                System.err.println("Abonné alertes : " + e.getMessage() + " (nouvelle tentative dans 10 s)");
            }
            try { Thread.sleep(10_000); } catch (InterruptedException e) { return; }
        }
    }
}