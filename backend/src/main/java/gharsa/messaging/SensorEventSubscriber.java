package gharsa.messaging;

import jakarta.jms.*;

import java.util.concurrent.CountDownLatch;

public class SensorEventSubscriber {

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
                    ctx.setExceptionListener(e -> lost.countDown());
                    JMSConsumer consumer = ctx.createConsumer(topic);
                    consumer.setMessageListener(this::onMessage);
                    System.out.println("Abonné JMS actif sur " + JmsResources.SENSOR_EVENTS);
                    lost.await();
                }
            } catch (InterruptedException e) {
                return;
            } catch (Exception e) {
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
                System.out.println("[JMS " + JmsResources.SENSOR_EVENTS + "] " + tm.getText());
            }
        } catch (JMSException e) {
            System.err.println("Abonné JMS : message illisible : " + e.getMessage());
        }
    }
}