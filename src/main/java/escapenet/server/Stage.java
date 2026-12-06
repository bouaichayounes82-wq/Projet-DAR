package escapenet.server;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.List;

/** Une enigme : un enonce commun, des indices a repartir entre les joueurs, une réponse. */
public class Stage {

    private final String title;
    private final String statement;
    private final List<String> clues;
    private final String answer;
    private final String hint;

    public Stage(String title, String statement, List<String> clues, String answer, String hint) {
        this.title = title;
        this.statement = statement;
        this.clues = clues;
        this.answer = normalize(answer);
        this.hint = hint;
    }

    public String getTitle()     { return title; }
    public String getStatement() { return statement; }
    public String getHint()      { return hint; }

    /**
     * Repartition des indices : le joueur n°p recoit les indices i tels que i % tailleÉquipe == p.
     * Aucun joueur ne peut donc resoudre seul l'enigme.
     */
    public String cluesFor(int playerIndex, int teamSize) {
        if (clues.isEmpty()) {
            return "Tous les joueurs voient la même question : discutez-en dans le chat avant de repondre !";
        }
        List<String> mine = new ArrayList<>();
        for (int i = 0; i < clues.size(); i++) {
            if (i % teamSize == playerIndex) {
                mine.add("- " + clues.get(i));
            }
        }
        if (mine.isEmpty()) {
            return "Vous n'avez pas d'indice ici : écoutez vos équipiers et aidez-les à recouper !";
        }
        return String.join("\n", mine);
    }

    public boolean accepts(String proposal) {
        return normalize(proposal).equals(answer);
    }

    /** Minuscules, sans accents, sans espaces ni ponctuation : "Réseau " == "reseau". */
    public static String normalize(String s) {
        if (s == null) {
            return "";
        }
        String t = Normalizer.normalize(s, Normalizer.Form.NFD).replaceAll("\\p{M}", "");
        return t.toLowerCase().replaceAll("[^a-z0-9]", "");
    }
}
