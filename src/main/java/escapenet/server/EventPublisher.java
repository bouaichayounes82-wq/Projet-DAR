package escapenet.server;

import escapenet.common.Config;
import escapenet.common.JndiHelper;
import javax.jms.Connection;
import javax.jms.ConnectionFactory;
import javax.jms.JMSException;
import javax.jms.MessageProducer;
import javax.jms.Session;
import javax.jms.TextMessage;
import javax.jms.Topic;
import javax.naming.Context;
import javax.naming.NamingException;

/**
 * Cote JMS "Publisher" : publie les événements du jeu dans un Topic.
 * Chaque message porte deux proprietes (team, type) : les clients filtrent avec un selecteur JMS.
 */
public class EventPublisher {

    private final Connection connection;
    private final Session session;
    private final MessageProducer producer;

    public EventPublisher(String host) throws NamingException, JMSException {
        Context jndi = JndiHelper.context(host);
        ConnectionFactory factory = (ConnectionFactory) jndi.lookup(Config.JNDI_CONNECTION_FACTORY);
        Topic topic = (Topic) jndi.lookup(Config.JNDI_TOPIC);
        connection = factory.createConnection();
        connection.start();
        session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
        producer = session.createProducer(topic);
    }

    /** Une session JMS n'est pas thread-safe : on synchronise. */
    public synchronized void publish(String team, String type, String text) {
        try {
            TextMessage m = session.createTextMessage(text);
            m.setStringProperty("team", team);
            m.setStringProperty("type", type);
            producer.send(m);
        } catch (JMSException e) {
            System.err.println("[JMS] Échec de publication : " + e.getMessage());
        }
    }

    public void close() {
        try {
            connection.close();
        } catch (JMSException ignored) {
            // arret du serveur
        }
    }
}
