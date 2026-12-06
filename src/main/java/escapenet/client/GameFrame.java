package escapenet.client;

import escapenet.client.ui.Backdrop;
import escapenet.client.ui.Card;
import escapenet.client.ui.ChatView;
import escapenet.client.ui.EventFeed;
import escapenet.client.ui.GlassLayer;
import escapenet.client.ui.GradientButton;
import escapenet.client.ui.Logo;
import escapenet.client.ui.PlayerStrip;
import escapenet.client.ui.ShakePanel;
import escapenet.client.ui.StatusLeds;
import escapenet.client.ui.Stepper;
import escapenet.client.ui.Theme;
import escapenet.client.ui.TrackWidthPanel;
import escapenet.client.ui.TimerRing;
import escapenet.common.ActionResult;
import escapenet.common.GameService;
import escapenet.common.TeamView;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/**
 * Fenetre du joueur. Elle combine les 3 technologies (la logique est inchangee, seule l'interface est nouvelle) :
 *  - RMI    : boutons "Valider" et "Indice" + lecture de l'etat (indices secrets)
 *  - TCP    : chat + chronometre
 *  - JMS    : fil des evenements de l'equipe (+ JNDI pour retrouver les ressources JMS)
 */
public class GameFrame extends JFrame implements ChatClient.Listener, EventSubscriber.Listener {

    private final GameService service;
    private final String team;
    private final String player;
    private ChatClient chat;
    private EventSubscriber subscriber;

    // ---- composants
    private final StatusLeds leds = new StatusLeds();
    private final TimerRing ring = new TimerRing();
    private final Stepper stepper = new Stepper();
    private final PlayerStrip strip = new PlayerStrip();
    private final JLabel roomLabel = new JLabel("LOBBY");
    private final JLabel titleLabel = new JLabel("Connexion…");
    private final JTextArea statementArea = new JTextArea();
    private final JTextArea clueArea = new JTextArea();
    private final Card missionCard = new Card(new BorderLayout(0, 12));
    private final JTextField answerField = new JTextField();
    private final JTextField chatField = new JTextField();
    private final GradientButton submitButton = new GradientButton("VALIDER", GradientButton.Kind.PRIMARY);
    private final GradientButton hintButton = new GradientButton("INDICE  −30 s", GradientButton.Kind.WARN);
    private final GradientButton sendButton = new GradientButton("Envoyer", GradientButton.Kind.GHOST);
    private final ShakePanel answerRow = new ShakePanel(new BorderLayout(10, 0));
    private final ChatView chatView = new ChatView();
    private final EventFeed feed = new EventFeed();
    private final GlassLayer glass = new GlassLayer();

    // ---- etat d'affichage
    private int totalSeconds = 0;
    private boolean endShown = false;
    private List<String> players = new ArrayList<String>();
    private JPanel tips;
    private String lastClue = "";
    private String typeTarget = "";
    private int typePos = 0;
    private Timer typeTimer;

    public GameFrame(GameService service, String host, String team, String player) throws Exception {
        super("EscapeNet — " + team + " / " + player);
        this.service = service;
        this.team = team;
        this.player = player;

        buildUi();
        // TCP : chat + chrono ;  JMS (+JNDI) : evenements
        chat = new ChatClient(host, team, player, this);
        leds.setUp("TCP", true);
        subscriber = new EventSubscriber(host, team, this);
        leds.setUp("JNDI", true);
        leds.setUp("JMS", true);
        leds.setUp("RMI", true);
        feed.add("PLAYER_JOINED", "Vous avez rejoint l'équipe " + team);
        refresh();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                chat.close();
                subscriber.close();
                dispose();
                System.exit(0);
            }
        });
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
    }

    // ================================================================== interface

    private void buildUi() {
        Backdrop root = new Backdrop(new BorderLayout(0, 14));
        root.setBorder(new EmptyBorder(16, 22, 18, 22));
        setContentPane(root);
        setGlassPane(glass);
        glass.setVisible(true);

        // ---- en-tete : logo, equipe, voyants des technologies
        JPanel header = new JPanel(new BorderLayout(16, 0));
        header.setOpaque(false);
        header.add(new Logo(), BorderLayout.WEST);
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        chips.setOpaque(false);
        chips.add(new Chip("ÉQUIPE  " + team.toUpperCase(), Theme.CYAN));
        chips.add(new Chip("JOUEUR  " + player, Theme.MAGENTA));
        header.add(chips, BorderLayout.CENTER);
        header.add(leds, BorderLayout.EAST);

        // ---- ligne du haut : progression + equipiers | chronometre
        Card progress = new Card(new BorderLayout(0, 2));
        progress.setBorder(new EmptyBorder(6, 22, 6, 22));
        progress.add(stepper, BorderLayout.CENTER);
        JPanel stripWrap = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        stripWrap.setOpaque(false);
        stripWrap.add(strip);
        progress.add(stripWrap, BorderLayout.SOUTH);
        Card timerCard = new Card(new BorderLayout());
        timerCard.setBorder(new EmptyBorder(2, 12, 2, 12));
        timerCard.add(ring);
        JPanel top = new JPanel(new BorderLayout(14, 0));
        top.setOpaque(false);
        top.add(progress, BorderLayout.CENTER);
        top.add(timerCard, BorderLayout.EAST);

        JPanel north = new JPanel(new BorderLayout(0, 14));
        north.setOpaque(false);
        north.add(header, BorderLayout.NORTH);
        north.add(top, BorderLayout.CENTER);
        root.add(north, BorderLayout.NORTH);

        // ---- centre : mission (gauche) | chat + evenements (droite)
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.BOTH;
        c.weighty = 1;
        c.weightx = 0.57;
        c.insets = new Insets(0, 0, 0, 7);
        center.add(buildMission(), c);

        JPanel right = new JPanel(new GridBagLayout());
        right.setOpaque(false);
        GridBagConstraints r = new GridBagConstraints();
        r.fill = GridBagConstraints.BOTH;
        r.gridx = 0;
        r.weightx = 1;
        r.weighty = 0.62;
        r.insets = new Insets(0, 0, 7, 0);
        right.add(buildChat(), r);
        r.weighty = 0.38;
        r.insets = new Insets(7, 0, 0, 0);
        right.add(buildEvents(), r);
        c.weightx = 0.43;
        c.insets = new Insets(0, 7, 0, 0);
        center.add(right, c);
        root.add(center, BorderLayout.CENTER);

        // ---- actions
        submitButton.addActionListener(e -> submit());
        answerField.addActionListener(e -> submit());
        hintButton.addActionListener(e -> hint());
        sendButton.addActionListener(e -> sendChat());
        chatField.addActionListener(e -> sendChat());
        setEnabledInputs(false);

        int w = Integer.getInteger("escapenet.winW", 1220);
        int h = Integer.getInteger("escapenet.winH", 780);
        setMinimumSize(new Dimension(1040, 700));
        setSize(w, h);
        if (Integer.getInteger("escapenet.winX", -1) >= 0) {
            setLocation(Integer.getInteger("escapenet.winX", 0), Integer.getInteger("escapenet.winY", 0));
        } else {
            setLocationByPlatform(true);
        }
    }

    private Card buildMission() {
        missionCard.setBorder(new EmptyBorder(16, 24, 14, 24));

        roomLabel.setFont(Theme.semibold(12f));
        roomLabel.setForeground(Theme.CYAN);
        titleLabel.setFont(Theme.bold(24f));
        titleLabel.setForeground(Theme.TEXT);
        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JPanel tagRow = new JPanel(new BorderLayout());
        tagRow.setOpaque(false);
        tagRow.add(roomLabel, BorderLayout.WEST);
        tagRow.add(new Chip("RMI", Theme.CYAN), BorderLayout.EAST);
        tagRow.setAlignmentX(0f);
        head.add(tagRow);
        head.add(javax.swing.Box.createVerticalStrut(4));
        titleLabel.setAlignmentX(0f);
        head.add(titleLabel);
        missionCard.add(head, BorderLayout.NORTH);

        configureText(statementArea, Theme.font(15f), new Color(0xC3CBE6));
        configureText(clueArea, Theme.semibold(17f), Theme.TEXT);

        // carte des indices secrets
        Card clueCard = new Card(new BorderLayout(0, 8)) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = Theme.aa(g);
                g2.setPaint(new GradientPaint(0, 0, Theme.AMBER, 0, getHeight(), Theme.MAGENTA));
                g2.fill(new RoundRectangle2D.Float(0, 14, 5, getHeight() - 28, 5, 5));
                g2.dispose();
            }
        };
        clueCard.fill(Theme.alpha(Theme.FIELD, 235)).arc(18);
        clueCard.setBorder(new EmptyBorder(12, 22, 12, 18));
        JLabel clueTitle = new JLabel("VOS INDICES SECRETS");
        clueTitle.setFont(Theme.semibold(11.5f));
        clueTitle.setForeground(Theme.AMBER);
        JLabel note = new JLabel("Chaque indice compte : parlez-vous dans le chat !");
        note.setFont(Theme.font(12f));
        note.setForeground(Theme.MUTED);
        JPanel clueHead = new JPanel(new BorderLayout());
        clueHead.setOpaque(false);
        clueHead.add(clueTitle, BorderLayout.WEST);
        clueHead.add(note, BorderLayout.EAST);
        clueCard.add(clueHead, BorderLayout.NORTH);
        clueCard.add(clueArea, BorderLayout.CENTER);

        TrackWidthPanel content = new TrackWidthPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        statementArea.setAlignmentX(0f);
        clueCard.setAlignmentX(0f);
        content.add(statementArea);
        content.add(javax.swing.Box.createVerticalStrut(16));
        content.add(clueCard);
        content.add(javax.swing.Box.createVerticalStrut(18));
        tips = buildTips();
        content.add(tips);
        JScrollPane scroll = new JScrollPane(content);
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setHorizontalScrollBarPolicy(JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        missionCard.add(scroll, BorderLayout.CENTER);

        // saisie de la reponse
        Theme.styleField(answerField, "Tapez votre réponse…", 16f);
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(hintButton);
        buttons.add(submitButton);
        answerRow.add(answerField, BorderLayout.CENTER);
        answerRow.add(buttons, BorderLayout.EAST);
        answerRow.setBorder(new EmptyBorder(6, 0, 4, 0));
        missionCard.add(answerRow, BorderLayout.SOUTH);
        return missionCard;
    }

    /** Bandeau "Comment jouer" : 3 etapes pour les nouveaux joueurs. */
    private JPanel buildTips() {
        JLabel title = new JLabel("COMMENT JOUER");
        title.setFont(Theme.semibold(11.5f));
        title.setForeground(Theme.MUTED);
        title.setAlignmentX(0f);
        JPanel grid = new JPanel(new java.awt.GridLayout(1, 3, 10, 0));
        grid.setOpaque(false);
        grid.add(tip("1", "Lisez votre indice secret", Theme.CYAN));
        grid.add(tip("2", "Partagez-le dans le chat", Theme.MAGENTA));
        grid.add(tip("3", "Recoupez, puis validez", Theme.GREEN));
        grid.setAlignmentX(0f);
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        box.add(title);
        box.add(javax.swing.Box.createVerticalStrut(8));
        box.add(grid);
        box.setAlignmentX(0f);
        return box;
    }

    private Card tip(String number, String text, Color color) {
        Card c = new Card(new BorderLayout(10, 0)).arc(16).fill(Theme.alpha(Theme.FIELD, 200));
        c.setBorder(new EmptyBorder(12, 14, 12, 14));
        JLabel n = new JLabel(number);
        n.setFont(Theme.bold(22f));
        n.setForeground(color);
        JLabel t = new JLabel("<html><div style='width:100px'>" + text + "</div></html>");
        t.setFont(Theme.font(12.5f));
        t.setForeground(Theme.MUTED);
        c.add(n, BorderLayout.WEST);
        c.add(t, BorderLayout.CENTER);
        return c;
    }

    private Card buildChat() {
        Card card = new Card(new BorderLayout(0, 10));
        card.add(sectionTitle("CHAT D'ÉQUIPE", "Socket TCP", Theme.MAGENTA), BorderLayout.NORTH);
        card.add(chatView, BorderLayout.CENTER);
        Theme.styleField(chatField, "Écrire à l'équipe…", 14f);
        JPanel input = new JPanel(new BorderLayout(8, 0));
        input.setOpaque(false);
        input.add(chatField, BorderLayout.CENTER);
        input.add(sendButton, BorderLayout.EAST);
        card.add(input, BorderLayout.SOUTH);
        return card;
    }

    private Card buildEvents() {
        Card card = new Card(new BorderLayout(0, 8));
        card.setBorder(new EmptyBorder(14, 18, 12, 14));
        card.add(sectionTitle("ÉVÉNEMENTS EN DIRECT", "JMS · Topic", Theme.GREEN), BorderLayout.NORTH);
        card.add(feed, BorderLayout.CENTER);
        return card;
    }

    private JPanel sectionTitle(String text, String tag, Color tagColor) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        JLabel l = new JLabel(text);
        l.setFont(Theme.semibold(12f));
        l.setForeground(Theme.MUTED);
        p.add(l, BorderLayout.WEST);
        p.add(new Chip(tag, tagColor), BorderLayout.EAST);
        return p;
    }

    private static void configureText(JTextArea a, java.awt.Font f, Color fg) {
        a.setEditable(false);
        a.setFocusable(false);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setOpaque(false);
        a.setBorder(null);
        a.setFont(f);
        a.setForeground(fg);
    }

    private void setEnabledInputs(boolean on) {
        answerField.setEnabled(on);
        submitButton.setEnabled(on);
        hintButton.setEnabled(on);
    }

    /** Petite etiquette arrondie (technologie, equipe, joueur...). */
    private static class Chip extends JLabel {
        private final Color color;

        Chip(String text, Color color) {
            super(text, SwingConstants.CENTER);
            this.color = color;
            setFont(Theme.semibold(11.5f));
            setForeground(color);
            setBorder(new EmptyBorder(5, 13, 5, 13));
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Theme.aa(g);
            g2.setColor(Theme.alpha(color, 28));
            g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight()));
            g2.setColor(Theme.alpha(color, 120));
            g2.draw(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight()));
            g2.dispose();
            super.paintComponent(g);
        }
    }

    // ================================================================== actions RMI (hors thread Swing)

    private void sendChat() {
        String t = chatField.getText().trim();
        if (!t.isEmpty()) {
            chat.send(t);
            leds.pulse("TCP");
            chatField.setText("");
        }
    }

    private void submit() {
        final String answer = answerField.getText().trim();
        if (answer.isEmpty()) {
            return;
        }
        answerField.setText("");
        runRmi(new RmiCall() {
            @Override
            public ActionResult call() throws Exception {
                return service.submitAnswer(team, player, answer);
            }
        }, true);
    }

    private void hint() {
        runRmi(new RmiCall() {
            @Override
            public ActionResult call() throws Exception {
                return service.requestHint(team, player);
            }
        }, false);
    }

    private interface RmiCall {
        ActionResult call() throws Exception;
    }

    private void runRmi(final RmiCall call, final boolean isSubmit) {
        leds.pulse("RMI");
        new SwingWorker<ActionResult, Void>() {
            @Override
            protected ActionResult doInBackground() throws Exception {
                return call.call();
            }

            @Override
            protected void done() {
                try {
                    ActionResult r = get();
                    leds.pulse("RMI");
                    if (isSubmit) {
                        if (r.ok) {
                            missionCard.flash(Theme.GREEN);
                        } else {
                            answerRow.shake();
                            missionCard.flash(Theme.RED);
                            if (!r.message.startsWith("Mauvaise")) {
                                glass.toast(r.message, Theme.RED);
                            }
                        }
                    } else if (r.ok) {
                        chatView.addSystem(r.message, Theme.AMBER);   // l'indice n'est visible que par vous
                    } else {
                        glass.toast(r.message, Theme.RED);
                    }
                    if (r.ok) {
                        refresh();
                    }
                } catch (Exception e) {
                    leds.setUp("RMI", false);
                    chatView.addSystem("Serveur injoignable : " + e.getMessage(), Theme.RED);
                }
            }
        }.execute();
    }

    /** Relit l'etat de l'equipe aupres du serveur (RMI) et met l'ecran a jour. */
    private void refresh() {
        leds.pulse("RMI");
        new SwingWorker<TeamView, Void>() {
            @Override
            protected TeamView doInBackground() throws Exception {
                return service.getState(team, player);
            }

            @Override
            protected void done() {
                try {
                    show(get());
                    leds.setUp("RMI", true);
                } catch (Exception e) {
                    leds.setUp("RMI", false);
                    chatView.addSystem("Serveur injoignable : " + e.getMessage(), Theme.RED);
                }
            }
        }.execute();
    }

    // ================================================================== affichage de l'etat

    private void show(TeamView v) {
        if (v == null) {
            return;
        }
        players = v.players;
        strip.update(v.players, v.teamSize, player);
        boolean waiting = "WAITING".equals(v.status);
        boolean playing = "PLAYING".equals(v.status);
        boolean won = "WON".equals(v.status);
        totalSeconds = waiting ? v.remainingSeconds : Math.max(totalSeconds, v.remainingSeconds);
        ring.update(v.remainingSeconds, totalSeconds, playing);
        stepper.update(v.stageNumber, v.stageCount > 0 ? v.stageCount : 4, !waiting, won);

        // le bandeau "Comment jouer" n'apparait que dans la 1re salle (la place manque pour le quiz)
        tips.setVisible(waiting || (playing && v.stageNumber <= 1));
        if (waiting) {
            roomLabel.setText("LOBBY");
            titleLabel.setText("En attente des équipiers  " + v.players.size() + "/" + v.teamSize);
            statementArea.setText("La partie démarre automatiquement dès que l'équipe est complète.\n"
                    + "Joueurs présents : " + String.join(", ", v.players));
            typeClue("Les indices secrets seront révélés au démarrage de la partie.");
            setEnabledInputs(false);
        } else if (playing) {
            roomLabel.setText("SALLE " + v.stageNumber + " / " + v.stageCount);
            String t = v.stageTitle;
            int i = t.indexOf(" - ");
            titleLabel.setText(i >= 0 ? t.substring(i + 3) : t);
            statementArea.setText(v.statement);
            typeClue(v.myClue);
            setEnabledInputs(true);
        } else {
            setEnabledInputs(false);
            roomLabel.setText(won ? "MISSION ACCOMPLIE" : "MISSION ÉCHOUÉE");
            titleLabel.setText(won ? "Vous vous êtes échappés !" : "Le temps est écoulé");
            if (!endShown) {
                endShown = true;
                showEnd(won);
            }
        }
    }

    /** Effet "machine a ecrire" quand un nouvel indice apparait. */
    private void typeClue(String text) {
        if (text == null || text.equals(lastClue)) {
            return;
        }
        lastClue = text;
        typeTarget = text;
        typePos = 0;
        if (typeTimer != null) {
            typeTimer.stop();
        }
        typeTimer = new Timer(14, e -> {
            typePos = Math.min(typeTarget.length(), typePos + 2);
            clueArea.setText(typeTarget.substring(0, typePos));
            if (typePos >= typeTarget.length()) {
                ((Timer) e.getSource()).stop();
            }
        });
        typeTimer.start();
    }

    private void showEnd(final boolean won) {
        new SwingWorker<List<String>, Void>() {
            @Override
            protected List<String> doInBackground() throws Exception {
                return service.getLeaderboard();
            }

            @Override
            protected void done() {
                List<String> board = new ArrayList<String>();
                try {
                    board = get();
                } catch (Exception ignored) {
                    // classement indisponible
                }
                glass.showEnd(won, won ? "VICTOIRE !" : "TEMPS ÉCOULÉ",
                        won ? "Votre équipe s'est échappée à temps." : "L'équipe est restée enfermée…", board);
            }
        }.execute();
    }

    // ================================================================== callbacks TCP (thread de lecture -> Swing)

    @Override
    public void onChat(final String from, final String text) {
        SwingUtilities.invokeLater(() -> {
            leds.pulse("TCP");
            chatView.addChat(from, text, from.equals(player), PlayerStrip.colorOf(players, from));
        });
    }

    @Override
    public void onTick(final int remaining) {
        SwingUtilities.invokeLater(() -> {
            if (totalSeconds == 0) {
                totalSeconds = remaining;
            }
            ring.update(remaining, totalSeconds, true);
            leds.pulse("TCP");   // le battement du chronometre
        });
    }

    @Override
    public void onSystem(final String text) {
        SwingUtilities.invokeLater(() -> chatView.addSystem(text, Theme.MUTED));
    }

    @Override
    public void onClosed() {
        SwingUtilities.invokeLater(() -> {
            leds.setUp("TCP", false);
            chatView.addSystem("Chat déconnecté.", Theme.RED);
        });
    }

    // ================================================================== callback JMS

    @Override
    public void onEvent(final String type, final String text) {
        SwingUtilities.invokeLater(() -> {
            leds.pulse("JMS");
            feed.add(type, text);
            glass.toast(text, EventFeed.colorOf(type));
            // un evenement qui change l'etat du jeu -> on relit l'etat par RMI
            if (!"WRONG_ANSWER".equals(type) && !"HINT_USED".equals(type)) {
                refresh();
            }
        });
    }
}
