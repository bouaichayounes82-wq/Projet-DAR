package escapenet.server;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * API externe : Open Trivia DB (gratuite, sans cle).
 * Fournit la question de la salle finale. Si l'API est indisponible (pas d'internet, quota...),
 * on utilise une question locale : la demo ne plante jamais.
 */
public class TriviaApi {

    private static final String URL_API = "https://opentdb.com/api.php?amount=1&type=multiple&encode=url3986";
    private static final Random RANDOM = new Random();

    /** Une question a choix multiples. {@code correct} est l'indice (0..3) de la bonne option. */
    public static class Question {
        public final String category;
        public final String text;
        public final List<String> options;
        public final int correct;

        public Question(String category, String text, List<String> options, int correct) {
            this.category = category;
            this.text = text;
            this.options = options;
            this.correct = correct;
        }
    }

    /** Essaie l'API (timeout 2 s), sinon renvoie une question locale. */
    public static Question fetchOrFallback() {
        try {
            HttpURLConnection c = (HttpURLConnection) new URL(URL_API).openConnection();
            c.setConnectTimeout(2000);
            c.setReadTimeout(2000);
            if (c.getResponseCode() == 200) {
                StringBuilder sb = new StringBuilder();
                try (BufferedReader r = new BufferedReader(
                        new InputStreamReader(c.getInputStream(), StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = r.readLine()) != null) {
                        sb.append(line);
                    }
                }
                Question q = parse(sb.toString());
                if (q != null) {
                    System.out.println("[API] Question reçue depuis Open Trivia DB");
                    return q;
                }
            }
        } catch (Exception e) {
            // pas d'internet ou API indisponible : on bascule sur la banque locale
        }
        System.out.println("[API] Indisponible -> question locale utilisée");
        return fallback();
    }

    /** Extrait la question du JSON (format url3986 : pas de guillemets dans les textes). */
    public static Question parse(String json) {
        try {
            String category = decode(find(json, "\"category\":\"(.*?)\""));
            String question = decode(find(json, "\"question\":\"(.*?)\""));
            String correct = decode(find(json, "\"correct_answer\":\"(.*?)\""));
            String wrongs = find(json, "\"incorrect_answers\":\\[(.*?)\\]");
            List<String> options = new ArrayList<>();
            for (String w : wrongs.split("\",\"")) {
                options.add(decode(w.replace("\"", "")));
            }
            options.add(correct);
            Collections.shuffle(options, RANDOM);
            return new Question(category, question, options, options.indexOf(correct));
        } catch (Exception e) {
            return null;
        }
    }

    private static String find(String text, String regex) {
        Matcher m = Pattern.compile(regex).matcher(text);
        if (!m.find()) {
            throw new IllegalArgumentException("champ absent : " + regex);
        }
        return m.group(1);
    }

    private static String decode(String s) throws java.io.UnsupportedEncodingException {
        return URLDecoder.decode(s, "UTF-8");
    }

    /** Banque locale (sujets du cours). */
    static Question fallback() {
        Object[][] bank = {
            {"Quel protocole de transport est orienté connexion ?", "TCP", "UDP", "ICMP", "ARP"},
            {"Que signifie RMI en Java ?", "Remote Method Invocation", "Remote Message Interface",
                    "Real Memory Instance", "Runtime Method Injection"},
            {"Quel est le port par défaut du registre RMI ?", "1099", "80", "8080", "22"},
            {"Que signifie JMS ?", "Java Message Service", "Java Memory System",
                    "Java Method Server", "Java Module Scheduler"},
            {"Quelle API permet de retrouver une ressource par son nom en Java ?", "JNDI", "JDBC", "JAXB", "JPA"}
        };
        Object[] row = bank[RANDOM.nextInt(bank.length)];
        List<String> options = new ArrayList<>();
        for (int i = 1; i < row.length; i++) {
            options.add((String) row[i]);
        }
        String correct = options.get(0);
        Collections.shuffle(options, RANDOM);
        return new Question("Informatique", (String) row[0], options, options.indexOf(correct));
    }
}
