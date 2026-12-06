package escapenet.common;

import java.util.Properties;
import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;

/**
 * JNDI : l'application ne connait ni la classe ni l'adresse du broker JMS.
 * Elle demande simplement "ConnectionFactory" et "EventsTopic" a l'annuaire.
 */
public final class JndiHelper {

    private JndiHelper() { }

    public static Context context(String host) throws NamingException {
        Properties env = new Properties();
        env.put(Context.INITIAL_CONTEXT_FACTORY, "org.apache.activemq.jndi.ActiveMQInitialContextFactory");
        env.put(Context.PROVIDER_URL, "tcp://" + host + ":" + Config.brokerPort());
        // topic.<nom JNDI> = <nom physique du Topic>
        env.put("topic." + Config.JNDI_TOPIC, Config.TOPIC_PHYSICAL_NAME);
        return new InitialContext(env);
    }
}
