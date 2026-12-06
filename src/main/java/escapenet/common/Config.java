package escapenet.common;

/**
 * Parametres communs au serveur et aux clients.
 * Chaque valeur peut etre modifiee avec -Dnom=valeur au lancement (utile pour les tests et Docker).
 */
public final class Config {

    private Config() { }

    /** Nom de l'objet distant dans le registre RMI. */
    public static final String RMI_NAME = "GameService";
    /** Noms JNDI (resolus par ActiveMQInitialContextFactory). */
    public static final String JNDI_CONNECTION_FACTORY = "ConnectionFactory";
    public static final String JNDI_TOPIC = "EventsTopic";
    /** Nom physique du Topic dans le broker. */
    public static final String TOPIC_PHYSICAL_NAME = "escapenet.events";

    /** Pénalité (en secondes) quand une équipe demande un indice. */
    public static final int HINT_PENALTY_SECONDS = 30;

    public static int rmiPort()    { return Integer.getInteger("escapenet.rmiPort", 1099); }
    public static int chatPort()   { return Integer.getInteger("escapenet.chatPort", 5050); }
    public static int brokerPort() { return Integer.getInteger("escapenet.brokerPort", 61616); }
    /** Nombre de joueurs par équipe (la partie démarre quand l'équipe est complete). */
    public static int teamSize()   { return Integer.getInteger("escapenet.teamSize", 3); }
    /** Duree d'une partie en secondes (8 minutes par defaut). */
    public static int gameSeconds() { return Integer.getInteger("escapenet.gameSeconds", 480); }
}
