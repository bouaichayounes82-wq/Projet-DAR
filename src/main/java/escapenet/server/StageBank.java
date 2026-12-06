package escapenet.server;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Fabrique les enigmes d'une partie : 3 enigmes a indices repartis + 1 quiz final (API). */
public final class StageBank {

    private StageBank() { }

    public static List<Stage> build(TriviaApi.Question quiz) {
        List<Stage> stages = new ArrayList<>();

        stages.add(new Stage(
                "Salle 1 - La salle des serveurs",
                "Un cadenas à 4 chiffres bloque la porte. Reconstituez le code en combinant vos indices.",
                Arrays.asList(
                        "Le code a 4 chiffres, tous pairs et tous différents. Le premier chiffre est 4.",
                        "La somme des 4 chiffres vaut 20 et le dernier chiffre est 6.",
                        "Le deuxième chiffre est plus grand que le troisieme."),
                "4826",
                "Les deux chiffres du milieu sont 2 et 8."));

        stages.add(new Stage(
                "Salle 2 - Le terminal",
                "Le terminal demande un mot de passe de 6 lettres. Retrouvez-le !",
                Arrays.asList(
                        "Le mot de passe a 6 lettres et commence par la lettre R.",
                        "Il se termine par les lettres EAU.",
                        "C'est ce qui relie des ordinateurs entre eux."),
                "reseau",
                "Les deux lettres du milieu sont E et S."));

        stages.add(new Stage(
                "Salle 3 - Le coffre",
                "Le coffre s'ouvre avec un nombre. Quel est-il ?",
                Arrays.asList(
                        "C'est une puissance de 2.",
                        "Il a 4 chiffres : c'est le nombre d'octets contenus dans 1 Kio.",
                        "Il commence par 1 et se termine par 4."),
                "1024",
                "C'est 2 puissance 10."));

        // Salle finale : question de culture generale (API Open Trivia DB ou banque locale)
        StringBuilder statement = new StringBuilder();
        statement.append("Dernier verrou ! Catégorie : ").append(quiz.category).append("\n\n")
                .append(quiz.text).append("\n\n");
        for (int i = 0; i < quiz.options.size(); i++) {
            statement.append(i + 1).append(") ").append(quiz.options.get(i)).append("\n");
        }
        statement.append("\nTapez le NUMÉRO de la bonne réponse.");

        // Indice 50/50 : la bonne réponse + une mauvaise
        int wrong = (quiz.correct + 1) % quiz.options.size();
        List<Integer> two = new ArrayList<>(Arrays.asList(quiz.correct + 1, wrong + 1));
        Collections.sort(two);
        stages.add(new Stage(
                "Salle finale - Le quiz",
                statement.toString(),
                Collections.<String>emptyList(),
                String.valueOf(quiz.correct + 1),
                "La bonne réponse est la " + two.get(0) + " ou la " + two.get(1) + "."));
        return stages;
    }
}
