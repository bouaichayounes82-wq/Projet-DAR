package escapenet.server;

import escapenet.common.Config;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Etat d'une équipe. Toutes les methodes sont synchronized : plusieurs joueurs (plusieurs threads RMI)
 * et le chronometre (thread du scheduler) y accedent en meme temps.
 */
public class TeamGame {

    public enum Status { WAITING, PLAYING, WON, LOST }

    public enum SubmitOutcome { NOT_PLAYING, WRONG, STAGE_SOLVED, GAME_WON }

    /** Resultat d'une demande d'indice. */
    public static class Hint {
        public final String text;
        public final boolean charged;   // true si la pénalité vient d'etre appliquee

        Hint(String text, boolean charged) {
            this.text = text;
            this.charged = charged;
        }
    }

    private final String name;
    private final List<String> players = new ArrayList<>();
    private final Set<Integer> hintedStages = new HashSet<>();
    private Status status = Status.WAITING;
    private List<Stage> stages;
    private int stageIndex;
    private long deadline;          // instant (ms) ou le temps est écoulé
    private int hintsUsed;
    private int usedSeconds;        // temps total utilise (calcule a la victoire)

    public TeamGame(String name) {
        this.name = name;
    }

    public String getName() { return name; }

    public synchronized Status getStatus()   { return status; }
    public synchronized int getHintsUsed()   { return hintsUsed; }
    public synchronized int getUsedSeconds() { return usedSeconds; }
    public synchronized int getStageIndex()  { return stageIndex; }
    public synchronized int getStageCount()  { return stages == null ? 0 : stages.size(); }
    public synchronized List<String> getPlayers() { return new ArrayList<>(players); }
    public synchronized boolean hasPlayer(String p) { return players.contains(p); }
    public synchronized int playerIndex(String p) { return players.indexOf(p); }
    public synchronized Stage currentStage() { return stages == null ? null : stages.get(Math.min(stageIndex, stages.size() - 1)); }

    public synchronized void addPlayer(String p) {
        players.add(p);
    }

    /** Demarre la partie : chrono lance, enigmes chargees. */
    public synchronized void start(List<Stage> stageList) {
        this.stages = stageList;
        this.stageIndex = 0;
        this.status = Status.PLAYING;
        this.deadline = System.currentTimeMillis() + Config.gameSeconds() * 1000L;
    }

    public synchronized int remainingSeconds() {
        switch (status) {
            case PLAYING:
                return (int) Math.max(0, (deadline - System.currentTimeMillis() + 999) / 1000);
            case WON:
                return Math.max(0, Config.gameSeconds() - usedSeconds);
            case LOST:
                return 0;
            default:
                return Config.gameSeconds();
        }
    }

    /** Passe en LOST si le temps est écoulé. Renvoie true uniquement au moment du basculement. */
    public synchronized boolean expireIfNeeded() {
        if (status == Status.PLAYING && remainingSeconds() <= 0) {
            status = Status.LOST;
            return true;
        }
        return false;
    }

    public synchronized SubmitOutcome submit(String proposal) {
        if (status != Status.PLAYING || remainingSeconds() <= 0) {
            return SubmitOutcome.NOT_PLAYING;
        }
        if (!stages.get(stageIndex).accepts(proposal)) {
            return SubmitOutcome.WRONG;
        }
        stageIndex++;
        if (stageIndex >= stages.size()) {
            usedSeconds = Config.gameSeconds() - remainingSeconds();
            status = Status.WON;
            return SubmitOutcome.GAME_WON;
        }
        return SubmitOutcome.STAGE_SOLVED;
    }

    /** Un indice par enigme est penalise ; le redemander ensuite est gratuit. */
    public synchronized Hint useHint() {
        if (status != Status.PLAYING) {
            return null;
        }
        String text = stages.get(stageIndex).getHint();
        boolean first = hintedStages.add(stageIndex);
        if (first) {
            hintsUsed++;
            deadline -= Config.HINT_PENALTY_SECONDS * 1000L;
        }
        return new Hint(text, first);
    }
}
