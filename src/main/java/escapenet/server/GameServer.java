package escapenet.server;

import escapenet.common.Config;
import escapenet.common.GameService;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.apache.activemq.broker.BrokerService;

/** Assemble les 3 technologies cote serveur : broker JMS, registre RMI, serveur de chat TCP. */
public class GameServer {

    private BrokerService broker;
    private EventPublisher publisher;
    private GameServiceImpl service;
    private ChatServer chat;
    private Registry registry;
    private ScheduledExecutorService clock;

    public void start() throws Exception {
        // 1) JMS : broker ActiveMQ embarque dans cette JVM (rien d'autre a installer)
        broker = new BrokerService();
        broker.setBrokerName("escapenet");
        broker.setPersistent(false);
        broker.setUseJmx(false);
        // Limites memoire modestes : suffisant pour le jeu et leger sur un Mac 8 Go
        broker.getSystemUsage().getMemoryUsage().setLimit(64L * 1024 * 1024);
        broker.getSystemUsage().getTempUsage().setLimit(64L * 1024 * 1024);
        broker.addConnector("tcp://0.0.0.0:" + Config.brokerPort());
        broker.start();
        broker.waitUntilStarted();
        System.out.println("[JMS ] Broker démarré sur le port " + Config.brokerPort()
                + " (Topic : " + Config.TOPIC_PHYSICAL_NAME + ")");

        // Le publisher passe par JNDI, comme les clients
        publisher = new EventPublisher("localhost");
        service = new GameServiceImpl(publisher);

        // 2) RMI : registre + objet distant exportes sur le meme port
        GameService stub = (GameService) UnicastRemoteObject.exportObject(service, Config.rmiPort());
        registry = LocateRegistry.createRegistry(Config.rmiPort());
        registry.rebind(Config.RMI_NAME, stub);
        System.out.println("[RMI ] Service '" + Config.RMI_NAME + "' publié sur le port " + Config.rmiPort());

        // 3) Socket TCP : chat d'équipe
        chat = new ChatServer(service);
        chat.start();
        System.out.println("[TCP ] Serveur de chat en écoute sur le port " + Config.chatPort());

        // Chronometre : chaque seconde, expiration des parties + TICK envoye aux équipes
        clock = Executors.newSingleThreadScheduledExecutor();
        clock.scheduleAtFixedRate(new Runnable() {
            @Override
            public void run() {
                try {
                    for (Map.Entry<String, Integer> e : service.tick().entrySet()) {
                        chat.broadcast(e.getKey(), "TICK|" + e.getValue());
                    }
                } catch (Exception ex) {
                    ex.printStackTrace();
                }
            }
        }, 1, 1, TimeUnit.SECONDS);
    }

    public void stop() {
        try {
            clock.shutdownNow();
            chat.stop();
            registry.unbind(Config.RMI_NAME);
            UnicastRemoteObject.unexportObject(service, true);
            UnicastRemoteObject.unexportObject(registry, true);
            publisher.close();
            broker.stop();
        } catch (Exception ignored) {
            // arret du serveur
        }
    }
}
