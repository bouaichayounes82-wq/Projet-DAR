package escapenet.server;

/** Point d'entree du serveur : java -cp target/escapenet.jar escapenet.server.ServerMain */
public class ServerMain {

    public static void main(String[] args) throws Exception {
        // Adresse annoncee aux clients RMI : "localhost" par defaut, l'IP du Mac pour jouer en reseau
        String host = System.getenv("RMI_HOST");
        if (System.getProperty("java.rmi.server.hostname") == null) {
            System.setProperty("java.rmi.server.hostname", host != null ? host : "localhost");
        }

        final GameServer server = new GameServer();
        server.start();
        Runtime.getRuntime().addShutdownHook(new Thread() {
            @Override
            public void run() {
                server.stop();
            }
        });
        System.out.println("=== EscapeNet : serveur prêt (Ctrl+C pour arrêter) ===");
        Thread.currentThread().join();
    }
}
