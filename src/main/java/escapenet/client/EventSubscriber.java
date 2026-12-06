package escapenet.client;

import escapenet.common.Config;
import escapenet.common.JndiHelper;
import javax.jms.Connection;
import javax.jms.ConnectionFactory;
import javax.jms.JMSException;
import javax.jms.Message;
import javax.jms.MessageConsumer;
import javax.jms.MessageListener;
import javax.jms.Session;
import javax.jms.TextMessage;
import javax.jms.Topic;
import javax.naming.Context;
import javax.naming.NamingException;

/**
 * Cote JMS "Subscriber" : s'abonne au Topic des événements.
 * Le selecteur "team = 'X'" fait filtrer par le broker : on ne recoit que les événements de SON équipe.
 */
public class EventSubscriber {

    public interface Listener {
        void onEvent(String type, String text);
    }

    private final Connection connection;

    public EventSubscriber(String host, String team, final Listener listener) throws NamingException, JMSException {
        Context jndi = JndiHelper.context(host);                                           // JNDI
        ConnectionFactory factory = (ConnectionFactory) jndi.lookup(Config.JNDI_CONNECTION_FACTORY);
        Topic topic = (Topic) jndi.lookup(Config.JNDI_TOPIC);

        connection = factory.createConnection();
        Session session = connection.createSession(false, Session.AUTO_ACKNOWLEDGE);
        MessageConsumer consumer = session.createConsumer(topic, "team = '" + team + "'");
        consumer.setMessageListener(new MessageListener() {
            @Override
            public void onMessage(Message message) {
                try {
                    String type = message.getStringProperty("type");
                    String text = message instanceof TextMessage ? ((TextMessage) message).getText() : "";
                    listener.onEvent(type, text);
                } catch (JMSException e) {
                    // message illisible : on l'ignore
                }
            }
        });
        connection.start();
    }

    public void close() {
        try {
            connection.close();
        } catch (JMSException ignored) {
            // déjà ferme
        }
    }
}
