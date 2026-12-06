package escapenet.client.ui;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.BoxLayout;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;

/** Ecran de connexion : serveur, equipe, pseudo. Renvoie {serveur, equipe, pseudo} ou null si annule. */
public final class LoginDialog {

    private LoginDialog() { }

    public static String[] ask(String host, String team, String player) {
        final String[] result = new String[1 + 2];
        final boolean[] ok = {false};
        final JDialog d = new JDialog((Frame) null, "EscapeNet", true);

        final JTextField hostField = new JTextField(host);
        final JTextField teamField = new JTextField(team);
        final JTextField playerField = new JTextField(player);
        Theme.styleField(hostField, "localhost ou adresse IP", 15f);
        Theme.styleField(teamField, "ex. Alpha", 15f);
        Theme.styleField(playerField, "votre pseudo", 15f);
        for (JTextField f : new JTextField[] {hostField, teamField, playerField}) {
            f.setAlignmentX(0.5f);
            f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        }

        final JLabel error = new JLabel(" ");
        error.setForeground(Theme.RED);
        error.setFont(Theme.font(12.5f));

        GradientButton join = new GradientButton("REJOINDRE LA PARTIE", GradientButton.Kind.PRIMARY);
        join.setFont(Theme.bold(14f));
        Runnable submit = () -> {
            String h = hostField.getText().trim();
            String t = teamField.getText().trim();
            String p = playerField.getText().trim();
            String rx = "[\\p{L}0-9_-]{2,20}";
            if (h.isEmpty()) {
                error.setText("Indiquez l'adresse du serveur.");
            } else if (!t.matches(rx) || !p.matches(rx)) {
                error.setText("Équipe et pseudo : 2 à 20 caractères (lettres, chiffres, - ou _).");
            } else {
                result[0] = h;
                result[1] = t;
                result[2] = p;
                ok[0] = true;
                d.dispose();
            }
        };
        join.addActionListener(e -> submit.run());
        hostField.addActionListener(e -> submit.run());
        teamField.addActionListener(e -> submit.run());
        playerField.addActionListener(e -> submit.run());

        // contenu de la carte
        Card card = new Card(new BorderLayout());
        card.setBorder(new EmptyBorder(30, 34, 28, 34));
        JPanel col = new JPanel();
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));

        JPanel logoRow = new JPanel(new java.awt.FlowLayout(java.awt.FlowLayout.CENTER, 0, 0));
        logoRow.setOpaque(false);
        logoRow.add(new Logo());
        col.add(logoRow);
        col.add(vgap(10));
        col.add(centered("Escape room coopérative distribuée", Theme.font(13.5f), Theme.MUTED));
        col.add(vgap(26));
        col.add(label("SERVEUR"));
        col.add(hostField);
        col.add(vgap(14));
        col.add(label("ÉQUIPE"));
        col.add(teamField);
        col.add(vgap(14));
        col.add(label("VOTRE PSEUDO"));
        col.add(playerField);
        col.add(vgap(8));
        error.setAlignmentX(0.5f);
        col.add(error);
        col.add(vgap(10));
        JPanel btnRow = new JPanel(new BorderLayout());
        btnRow.setOpaque(false);
        btnRow.add(join);
        btnRow.setAlignmentX(0.5f);
        btnRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        col.add(btnRow);
        col.add(vgap(18));
        col.add(centered("RMI  ·  Socket TCP  ·  JMS  ·  JNDI", Theme.semibold(11.5f), Theme.alpha(Theme.CYAN, 200)));
        card.add(col);

        Backdrop root = new Backdrop(new GridBagLayout());
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(24, 24, 24, 24);
        card.setPreferredSize(new Dimension(440, 520));
        root.add(card, gc);

        d.setContentPane(root);
        d.setSize(520, 620);
        d.setResizable(false);
        d.setLocationRelativeTo(null);
        d.addWindowListener(new WindowAdapter() {
            @Override
            public void windowOpened(WindowEvent e) {
                playerField.requestFocusInWindow();
            }
        });
        d.setVisible(true);
        return ok[0] ? result : null;
    }

    private static JPanel label(String s) {
        JLabel l = new JLabel(s);
        l.setFont(Theme.semibold(11f));
        l.setForeground(Theme.MUTED);
        l.setBorder(new EmptyBorder(0, 8, 5, 0));
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.add(l, BorderLayout.WEST);
        row.setAlignmentX(0.5f);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        return row;
    }

    private static JLabel centered(String s, java.awt.Font f, java.awt.Color c) {
        JLabel l = new JLabel(s, JLabel.CENTER);
        l.setFont(f);
        l.setForeground(c);
        l.setAlignmentX(0.5f);
        l.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        return l;
    }

    private static java.awt.Component vgap(int h) {
        return javax.swing.Box.createVerticalStrut(h);
    }
}
