package gharsa.messaging;

import jakarta.jms.ConnectionFactory;
import jakarta.jms.Topic;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;

public class JmsResources {

    public static final String SENSOR_EVENTS = "topic/sensor-events";
    public static final String AGRI_ALERTS = "topic/agri-alerts";

    public static String user() {
        String u = System.getenv("GHARSA_BROKER_USER");
        return (u == null || u.isBlank()) ? "admin" : u;
    }

    public static String password() {
        String p = System.getenv("GHARSA_BROKER_PASSWORD");
        return (p == null || p.isBlank()) ? null : p;
    }

    public static ConnectionFactory connectionFactory() throws NamingException {
        Context ctx = new InitialContext();
        try {
            return (ConnectionFactory) ctx.lookup("ConnectionFactory");
        } finally {
            ctx.close();
        }
    }

    public static Topic topic(String jndiName) throws NamingException {
        Context ctx = new InitialContext();
        try {
            return (Topic) ctx.lookup(jndiName);
        } finally {
            ctx.close();
        }
    }
}