package escapenet.common;

import java.io.Serializable;
import java.util.List;

/**
 * Photo de l'etat d'une équipe, vue par UN joueur precis.
 * Le champ {@code myClue} est different pour chaque joueur : c'est le coeur du jeu.
 */
public class TeamView implements Serializable {
    private static final long serialVersionUID = 1L;

    /** WAITING (en attente de joueurs), PLAYING, WON ou LOST. */
    public String status;
    public String team;
    public List<String> players;
    public int teamSize;
    public int remainingSeconds;
    public int hintsUsed;

    public int stageNumber;      // 1..stageCount
    public int stageCount;
    public String stageTitle;
    public String statement;     // enonce commun a toute l'équipe
    public String myClue;        // indice secret de CE joueur
}
