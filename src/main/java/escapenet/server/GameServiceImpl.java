package escapenet.server;

import escapenet.common.ActionResult;
import escapenet.common.Config;
import escapenet.common.GameService;
import escapenet.common.TeamView;
import escapenet.server.TeamGame.Status;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/** Implementation RMI : toute la logique du jeu est ici, cote serveur. */
public class GameServiceImpl implements GameService {

    private static final Pattern NAME = Pattern.compile("[\\p{L}0-9_-]{2,20}");

    private final Map<String, TeamGame> teams = new ConcurrentHashMap<>();
    private final List<Score> leaderboard = Collections.synchronizedList(new ArrayList<Score>());
    private final EventPublisher events;

    private static class Score {
        final String team;
        final int seconds;
        final int hints;

        Score(String team, int seconds, int hints) {
            this.team = team;
            this.seconds = seconds;
            this.hints = hints;
        }
    }

    public GameServiceImpl(EventPublisher events) {
        this.events = events;
    }

    @Override
    public ActionResult join(String team, String player) throws RemoteException {
        if (team == null || player == null || !NAME.matcher(team).matches() || !NAME.matcher(player).matches()) {
            return new ActionResult(false, "Noms invalides (2 à 20 caractères : lettres, chiffres, - ou _).");
        }
        TeamGame g = teams.get(team);
        if (g == null) {
            teams.putIfAbsent(team, new TeamGame(team));
            g = teams.get(team);
        }
        synchronized (g) {
            if (g.hasPlayer(player)) {
                return new ActionResult(true, "Reconnexion réussie.");
            }
            if (g.getStatus() != Status.WAITING) {
                return new ActionResult(false, "La partie de cette équipe a déjà commence.");
            }
            if (g.getPlayers().size() >= Config.teamSize()) {
                return new ActionResult(false, "Équipe complète.");
            }
            g.addPlayer(player);
            int n = g.getPlayers().size();
            System.out.println("[RMI] " + player + " rejoint l'équipe " + team + " (" + n + "/" + Config.teamSize() + ")");
            events.publish(team, "PLAYER_JOINED", player + " a rejoint l'équipe (" + n + "/" + Config.teamSize() + ")");
            if (n == Config.teamSize()) {
                g.start(StageBank.build(TriviaApi.fetchOrFallback()));
                events.publish(team, "GAME_STARTED",
                        "L'équipe est au complet : la partie commence ! Temps : " + mmss(Config.gameSeconds()));
            }
        }
        return new ActionResult(true, "Bienvenue dans l'équipe " + team + " !");
    }

    @Override
    public TeamView getState(String team, String player) throws RemoteException {
        TeamGame g = teams.get(team);
        if (g == null || !g.hasPlayer(player)) {
            return null;
        }
        synchronized (g) {
            TeamView v = new TeamView();
            v.team = team;
            v.status = g.getStatus().name();
            v.players = g.getPlayers();
            v.teamSize = Config.teamSize();
            v.remainingSeconds = g.remainingSeconds();
            v.hintsUsed = g.getHintsUsed();
            v.stageCount = g.getStageCount();
            if (g.getStatus() != Status.WAITING) {
                Stage s = g.currentStage();
                v.stageNumber = Math.min(g.getStageIndex() + 1, g.getStageCount());
                v.stageTitle = s.getTitle();
                v.statement = s.getStatement();
                v.myClue = s.cluesFor(g.playerIndex(player), Config.teamSize());
            }
            return v;
        }
    }

    @Override
    public ActionResult submitAnswer(String team, String player, String answer) throws RemoteException {
        TeamGame g = teams.get(team);
        if (g == null || !g.hasPlayer(player)) {
            return new ActionResult(false, "Équipe ou joueur inconnu.");
        }
        synchronized (g) {
            String title = g.currentStage() == null ? "" : g.currentStage().getTitle();
            switch (g.submit(answer)) {
                case NOT_PLAYING:
                    return new ActionResult(false, "La partie n'est pas en cours.");
                case WRONG:
                    events.publish(team, "WRONG_ANSWER", player + " a essayé « " + answer + " » : incorrect");
                    return new ActionResult(false, "Mauvaise réponse, reessayéz !");
                case STAGE_SOLVED:
                    events.publish(team, "STAGE_SOLVED", "Bravo ! " + title + " résolue par " + player);
                    return new ActionResult(true, "Bonne réponse ! Passage a la salle suivante.");
                default: // GAME_WON
                    int used = g.getUsedSeconds();
                    leaderboard.add(new Score(team, used, g.getHintsUsed()));
                    events.publish(team, "GAME_WON", "VICTOIRE ! L'équipe " + team
                            + " s'est échappée en " + mmss(used) + " (" + g.getHintsUsed() + " indice(s))");
                    System.out.println("[JEU] " + team + " a gagné en " + mmss(used));
                    return new ActionResult(true, "Félicitations, vous vous êtes échappés !");
            }
        }
    }

    @Override
    public ActionResult requestHint(String team, String player) throws RemoteException {
        TeamGame g = teams.get(team);
        if (g == null || !g.hasPlayer(player)) {
            return new ActionResult(false, "Équipe ou joueur inconnu.");
        }
        synchronized (g) {
            TeamGame.Hint h = g.useHint();
            if (h == null) {
                return new ActionResult(false, "La partie n'est pas en cours.");
            }
            if (h.charged) {
                events.publish(team, "HINT_USED",
                        player + " a demande un indice (-" + Config.HINT_PENALTY_SECONDS + " s)");
            }
            return new ActionResult(true, "INDICE : " + h.text
                    + (h.charged ? "  (pénalité de " + Config.HINT_PENALTY_SECONDS + " s)" : ""));
        }
    }

    @Override
    public List<String> getLeaderboard() throws RemoteException {
        List<Score> copy;
        synchronized (leaderboard) {
            copy = new ArrayList<>(leaderboard);
        }
        Collections.sort(copy, new Comparator<Score>() {
            @Override
            public int compare(Score a, Score b) {
                return Integer.compare(a.seconds, b.seconds);
            }
        });
        List<String> lines = new ArrayList<>();
        int rank = 1;
        for (Score s : copy) {
            lines.add(rank++ + ". " + s.team + " - " + mmss(s.seconds) + " (" + s.hints + " indice(s))");
        }
        return lines;
    }

    // ---------- utilisé par le serveur de chat et le chronometre ----------

    public boolean isMember(String team, String player) {
        TeamGame g = teams.get(team);
        return g != null && g.hasPlayer(player);
    }

    /**
     * Appelee chaque seconde : declare perdantes les équipes a court de temps
     * et renvoie le temps restant des équipes en jeu (pour le TICK du chat).
     */
    public Map<String, Integer> tick() {
        Map<String, Integer> remaining = new HashMap<>();
        for (TeamGame g : teams.values()) {
            if (g.expireIfNeeded()) {
                events.publish(g.getName(), "GAME_LOST",
                        "Temps écoulé : l'équipe " + g.getName() + " reste enfermée...");
                System.out.println("[JEU] " + g.getName() + " a perdu (temps écoulé)");
                remaining.put(g.getName(), 0);
            } else if (g.getStatus() == Status.PLAYING) {
                remaining.put(g.getName(), g.remainingSeconds());
            }
        }
        return remaining;
    }

    static String mmss(int seconds) {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
