package escapenet.client;

import java.awt.Color;
import javax.swing.UIManager;

/** Petit utilitaire : couleur de texte du theme courant. */
final class UIColors {

    private UIColors() { }

    static Color normalText() {
        Color c = UIManager.getColor("Label.foreground");
        return c != null ? c : Color.BLACK;
    }
}
