package escapenet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import escapenet.server.Stage;
import escapenet.server.StageBank;
import escapenet.server.TeamGame;
import escapenet.server.TeamGame.Status;
import escapenet.server.TeamGame.SubmitOutcome;
import escapenet.server.TriviaApi;
import java.util.List;
import org.junit.Test;

/** Tests unitaires de la logique du jeu (sans reseau). */
public class GameLogicTest {

    private TeamGame startedTeam() {
        TeamGame g = new TeamGame("T");
        g.addPlayer("a");
        g.addPlayer("b");
        g.addPlayer("c");
        g.start(StageBank.build(TriviaApi.fetchOrFallback()));
        return g;
    }

    @Test
    public void normalisationIgnoreAccentsCasseEtEspaces() {
        assertEquals("reseau", Stage.normalize(" RÉSEAU "));
        assertEquals("4826", Stage.normalize("4 8 2 6"));
    }

    @Test
    public void chaqueJoueurRecoitDesIndicesDifferents() {
        Stage s = StageBank.build(TriviaApi.fetchOrFallback()).get(0);
        String a = s.cluesFor(0, 3);
        String b = s.cluesFor(1, 3);
        String c = s.cluesFor(2, 3);
        assertFalse(a.equals(b));
        assertFalse(b.equals(c));
    }

    @Test
    public void partieCompleteVictoire() {
        TeamGame g = startedTeam();
        assertEquals(Status.PLAYING, g.getStatus());
        assertEquals(SubmitOutcome.WRONG, g.submit("0000"));
        assertEquals(SubmitOutcome.STAGE_SOLVED, g.submit("4826"));
        assertEquals(SubmitOutcome.STAGE_SOLVED, g.submit("Réseau"));
        assertEquals(SubmitOutcome.STAGE_SOLVED, g.submit("1024"));
        // salle finale : une des 4 options est la bonne
        SubmitOutcome last = SubmitOutcome.WRONG;
        for (int i = 1; i <= 4 && last == SubmitOutcome.WRONG; i++) {
            last = g.submit(String.valueOf(i));
        }
        assertEquals(SubmitOutcome.GAME_WON, last);
        assertEquals(Status.WON, g.getStatus());
    }

    @Test
    public void indicePenaliseUneSeuleFoisParEnigme() {
        TeamGame g = startedTeam();
        TeamGame.Hint h1 = g.useHint();
        TeamGame.Hint h2 = g.useHint();
        assertTrue(h1.charged);
        assertFalse(h2.charged);
        assertEquals(1, g.getHintsUsed());
    }

    @Test
    public void questionLocaleValide() {
        TriviaApi.Question q = TriviaApi.fetchOrFallback();
        assertNotNull(q.text);
        assertEquals(4, q.options.size());
        List<Stage> stages = StageBank.build(q);
        assertEquals(4, stages.size());
    }

    @Test
    public void parseReponseApiOpenTrivia() {
        String json = "{\"response_code\":0,\"results\":[{\"type\":\"multiple\",\"difficulty\":\"easy\","
                + "\"category\":\"Science%3A%20Computers\",\"question\":\"What%20does%20CPU%20stand%20for%3F\","
                + "\"correct_answer\":\"Central%20Processing%20Unit\","
                + "\"incorrect_answers\":[\"Central%20Process%20Unit\",\"Computer%20Personal%20Unit\",\"Central%20Processor%20Utility\"]}]}";
        TriviaApi.Question q = TriviaApi.parse(json);
        assertNotNull(q);
        assertEquals("What does CPU stand for?", q.text);
        assertEquals("Science: Computers", q.category);
        assertEquals(4, q.options.size());
        assertEquals("Central Processing Unit", q.options.get(q.correct));
    }
}
