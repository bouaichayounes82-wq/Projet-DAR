package escapenet.common;

import java.io.Serializable;

/** Resultat simple d'un appel RMI : succes ou echec + message a afficher. */
public class ActionResult implements Serializable {
    private static final long serialVersionUID = 1L;

    public final boolean ok;
    public final String message;

    public ActionResult(boolean ok, String message) {
        this.ok = ok;
        this.message = message;
    }
}
