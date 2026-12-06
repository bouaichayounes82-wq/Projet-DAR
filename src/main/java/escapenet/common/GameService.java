package escapenet.common;

import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

/**
 * Interface distante RMI : la logique du jeu s'execute sur le serveur,
 * les clients l'appellent comme s'il s'agissait d'un objet local.
 */
public interface GameService extends Remote {

    /** Rejoint (ou cree) une équipe. */
    ActionResult join(String team, String player) throws RemoteException;

    /** Etat courant de l'équipe, avec l'indice secret propre a ce joueur. */
    TeamView getState(String team, String player) throws RemoteException;

    /** Propose une réponse pour l'enigme en cours. */
    ActionResult submitAnswer(String team, String player, String answer) throws RemoteException;

    /** Demande un indice (coute 30 secondes). */
    ActionResult requestHint(String team, String player) throws RemoteException;

    /** Classement des équipes qui se sont échappées. */
    List<String> getLeaderboard() throws RemoteException;
}
