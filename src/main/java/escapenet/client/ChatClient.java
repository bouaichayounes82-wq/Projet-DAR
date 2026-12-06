package escapenet.client;

import escapenet.common.Config;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/** Client Socket TCP : envoie les messages du chat et recoit CHAT / TICK / SYS du serveur. */
public class ChatClient {

    /** Callbacks appeles depuis le thread de lecture (pas depuis le thread Swing !). */
    public interface Listener {
        void onChat(String player, String text);
        void onTick(int remainingSeconds);
        void onSystem(String text);
        void onClosed();
    }

    private final Socket socket;
    private final PrintWriter out;
    private final BufferedReader in;

    public ChatClient(String host, String team, String player, final Listener listener) throws IOException {
        socket = new Socket(host, Config.chatPort());
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        out.println("JOIN|" + team + "|" + player);

        Thread reader = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String line;
                    while ((line = in.readLine()) != null) {
                        String[] p = line.split("\\|", 3);
                        if ("CHAT".equals(p[0]) && p.length == 3) {
                            listener.onChat(p[1], p[2]);
                        } else if ("TICK".equals(p[0]) && p.length >= 2) {
                            listener.onTick(Integer.parseInt(p[1]));
                        } else if (("SYS".equals(p[0]) || "ERR".equals(p[0])) && p.length >= 2) {
                            listener.onSystem(p[1]);
                        }
                    }
                } catch (IOException | NumberFormatException e) {
                    // connexion coupee
                }
                listener.onClosed();
            }
        }, "chat-reader");
        reader.setDaemon(true);
        reader.start();
    }

    public void send(String text) {
        out.println("MSG|" + text);
    }

    public void close() {
        try {
            socket.close();
        } catch (IOException ignored) {
            // déjà ferme
        }
    }
}
