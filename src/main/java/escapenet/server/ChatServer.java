package escapenet.server;

import escapenet.common.Config;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArraySet;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Serveur Socket TCP : chat d'équipe temps reel + diffusion du chronometre.
 *
 * Protocole (une ligne texte par message, champs separes par '|') :
 *   client -> serveur : JOIN|équipe|joueur    puis    MSG|texte
 *   serveur -> client : CHAT|joueur|texte     TICK|secondes     SYS|texte     ERR|texte
 */
public class ChatServer {

    private final GameServiceImpl service;
    private final Map<String, Set<Handler>> rooms = new ConcurrentHashMap<>();
    private final ExecutorService pool = Executors.newCachedThreadPool();
    private ServerSocket serverSocket;

    public ChatServer(GameServiceImpl service) {
        this.service = service;
    }

    public void start() throws IOException {
        serverSocket = new ServerSocket(Config.chatPort());
        pool.submit(new Runnable() {
            @Override
            public void run() {
                while (!serverSocket.isClosed()) {
                    try {
                        Socket s = serverSocket.accept();
                        pool.submit(new Handler(s));   // un thread par client connecte
                    } catch (IOException e) {
                        // socket fermee a l'arret du serveur
                    }
                }
            }
        });
    }

    public void stop() {
        try {
            serverSocket.close();
        } catch (IOException ignored) {
            // arret
        }
        pool.shutdownNow();
    }

    /** Envoie une ligne a tous les membres connectes d'une équipe. */
    public void broadcast(String team, String line) {
        Set<Handler> room = rooms.get(team);
        if (room != null) {
            for (Handler h : room) {
                h.send(line);
            }
        }
    }

    private class Handler implements Runnable {
        private final Socket socket;
        private PrintWriter out;
        private String team;
        private String player;

        Handler(Socket socket) {
            this.socket = socket;
        }

        synchronized void send(String line) {
            if (out != null) {
                out.println(line);
            }
        }

        @Override
        public void run() {
            try (BufferedReader in = new BufferedReader(
                    new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);

                // 1) Premier message obligatoire : JOIN|équipe|joueur (verifie aupres du service RMI)
                String[] first = readParts(in.readLine());
                if (first == null || first.length < 3 || !"JOIN".equals(first[0])
                        || !service.isMember(first[1], first[2])) {
                    send("ERR|Connexion refusée : rejoignez d'abord l'équipe.");
                    return;
                }
                team = first[1];
                player = first[2];
                Set<Handler> room = rooms.get(team);
                if (room == null) {
                    rooms.putIfAbsent(team, new CopyOnWriteArraySet<Handler>());
                    room = rooms.get(team);
                }
                room.add(this);
                broadcast(team, "SYS|" + player + " est connecté au chat.");

                // 2) Boucle de lecture : chaque MSG est rediffuse a l'équipe
                String line;
                while ((line = in.readLine()) != null) {
                    String[] p = readParts(line);
                    if (p != null && p.length >= 2 && "MSG".equals(p[0]) && !p[1].trim().isEmpty()) {
                        broadcast(team, "CHAT|" + player + "|" + p[1].trim());
                    }
                }
            } catch (IOException e) {
                // le client a ferme sa connexion
            } finally {
                if (team != null) {
                    Set<Handler> room = rooms.get(team);
                    if (room != null) {
                        room.remove(this);
                    }
                    broadcast(team, "SYS|" + player + " s'est déconnecté du chat.");
                }
                try {
                    socket.close();
                } catch (IOException ignored) {
                    // déjà ferme
                }
            }
        }

        private String[] readParts(String line) {
            return line == null ? null : line.split("\\|", 3);
        }
    }
}
