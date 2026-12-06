package escapenet;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import escapenet.client.ChatClient;
import escapenet.client.EventSubscriber;
import escapenet.common.ActionResult;
import escapenet.common.Config;
import escapenet.common.GameService;
import escapenet.common.TeamView;
import escapenet.server.GameServer;
import java.rmi.registry.LocateRegistry;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.junit.Test;

/**
 * Test de bout en bout : demarre le VRAI serveur (broker JMS + RMI + chat TCP) et joue une partie
 * complete avec 3 joueurs simules.  Lancer :  mvn -Dtest=EndToEndIT test
 */
public class EndToEndIT {

    @Test
    public void partieComplete() throws Exception {
        System.setProperty("escapenet.rmiPort", "1199");
        System.setProperty("escapenet.chatPort", "5100");
        System.setProperty("escapenet.brokerPort", "61716");
        System.setProperty("java.rmi.server.hostname", "localhost");

        GameServer server = new GameServer();
        server.start();
        try {
            GameService svc = (GameService) LocateRegistry.getRegistry("localhost", 1199).lookup(Config.RMI_NAME);

            // JMS : un abonne ecoute les evenements de l'equipe T1
            final List<String> types = new CopyOnWriteArrayList<>();
            final CountDownLatch won = new CountDownLatch(1);
            EventSubscriber sub = new EventSubscriber("localhost", "T1", new EventSubscriber.Listener() {
                public void onEvent(String type, String text) {
                    types.add(type);
                    if ("GAME_WON".equals(type)) {
                        won.countDown();
                    }
                }
            });

            // TCP : deux joueurs connectes au chat
            final List<String> chatB = new CopyOnWriteArrayList<>();
            final CountDownLatch tick = new CountDownLatch(1);
            assertTrue(svc.join("T1", "alice").ok);
            assertTrue(svc.join("T1", "bob").ok);
            ChatClient chatA = new ChatClient("localhost", "T1", "alice", silent());
            ChatClient cb = new ChatClient("localhost", "T1", "bob", new ChatClient.Listener() {
                public void onChat(String p, String t) { chatB.add(p + ":" + t); }
                public void onTick(int s) { tick.countDown(); }
                public void onSystem(String t) { }
                public void onClosed() { }
            });
            Thread.sleep(300);
            assertTrue(svc.join("T1", "chloe").ok);     // equipe complete -> la partie demarre

            // RMI : chaque joueur a un indice different
            TeamView va = svc.getState("T1", "alice");
            TeamView vb = svc.getState("T1", "bob");
            assertEquals("PLAYING", va.status);
            assertTrue(!va.myClue.equals(vb.myClue));

            chatA.send("salut");
            assertTrue("TICK recu", tick.await(5, TimeUnit.SECONDS));
            Thread.sleep(300);
            assertTrue("chat recu", chatB.contains("alice:salut"));

            // Joue la partie
            assertTrue(!svc.submitAnswer("T1", "alice", "0000").ok);
            assertTrue(svc.requestHint("T1", "bob").ok);
            assertTrue(svc.submitAnswer("T1", "alice", "4826").ok);
            assertTrue(svc.submitAnswer("T1", "bob", "reseau").ok);
            assertTrue(svc.submitAnswer("T1", "chloe", "1024").ok);
            ActionResult r = new ActionResult(false, "");
            for (int i = 1; i <= 4 && !r.ok; i++) {
                r = svc.submitAnswer("T1", "alice", String.valueOf(i));
            }
            assertTrue("quiz final", r.ok);

            assertTrue("GAME_WON recu via JMS", won.await(5, TimeUnit.SECONDS));
            assertTrue(types.contains("GAME_STARTED"));
            assertTrue(types.contains("HINT_USED"));
            assertEquals(1, svc.getLeaderboard().size());
            System.out.println("Classement : " + svc.getLeaderboard());

            chatA.close();
            cb.close();
            sub.close();
        } finally {
            server.stop();
        }
    }

    private static ChatClient.Listener silent() {
        return new ChatClient.Listener() {
            public void onChat(String p, String t) { }
            public void onTick(int s) { }
            public void onSystem(String t) { }
            public void onClosed() { }
        };
    }
}
