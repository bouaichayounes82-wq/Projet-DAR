package escapenet.client;

import escapenet.client.ui.LoginDialog;
import escapenet.client.ui.Theme;
import escapenet.common.ActionResult;
import escapenet.common.Config;
import escapenet.common.GameService;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Point d'entree du client.
 *   java -cp target/escapenet.jar escapenet.client.ClientMain                    (fenetre de connexion)
 *   java -cp target/escapenet.jar escapenet.client.ClientMain localhost Alpha Sam (connexion directe)
 */
public class ClientMain {

    public static void main(final String[] args) {
        System.setProperty("apple.awt.application.name", "EscapeNet");
        Theme.install();
        SwingUtilities.invokeLater(new Runnable() {
            @Override
            public void run() {
                start(args);
            }
        });
    }

    private static void start(String[] args) {
        String host = "localhost";
        String team = "Alpha";
        String player = "Joueur1";
        if (args.length >= 3) {
            host = args[0];
            team = args[1];
            player = args[2];
        } else {
            String[] in = LoginDialog.ask(host, team, player);
            if (in == null) {
                System.exit(0);
            }
            host = in[0];
            team = in[1];
            player = in[2];
        }

        try {
            // RMI : on recupere l'objet distant dans le registre du serveur
            Registry registry = LocateRegistry.getRegistry(host, Config.rmiPort());
            GameService service = (GameService) registry.lookup(Config.RMI_NAME);
            ActionResult r = service.join(team, player);
            if (!r.ok) {
                JOptionPane.showMessageDialog(null, r.message, "Connexion refusée", JOptionPane.WARNING_MESSAGE);
                System.exit(1);
            }
            new GameFrame(service, host, team, player).setVisible(true);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(null,
                    "Impossible de joindre le serveur " + host + " :\n" + e,
                    "Erreur", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }
    }
}
