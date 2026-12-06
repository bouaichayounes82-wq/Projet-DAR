package escapenet.client.ui;

import com.formdev.flatlaf.FlatLaf;
import com.formdev.flatlaf.fonts.inter.FlatInterFont;
import com.formdev.flatlaf.fonts.jetbrains_mono.FlatJetBrainsMonoFont;
import com.formdev.flatlaf.themes.FlatMacDarkLaf;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.swing.JComponent;
import javax.swing.Timer;
import javax.swing.UIManager;

/** Theme "neon" : couleurs, polices, utilitaires de dessin et horloge d'animation partagee. */
public final class Theme {

    private Theme() { }

    public static final Color BG      = new Color(0x0A0F1F);
    public static final Color BG2     = new Color(0x111A3A);
    public static final Color CARD    = new Color(0x141C3A);
    public static final Color FIELD   = new Color(0x0D1430);
    public static final Color BORDER  = new Color(0x2A376A);
    public static final Color TEXT    = new Color(0xE8ECF8);
    public static final Color MUTED   = new Color(0x8D98BE);
    public static final Color CYAN    = new Color(0x22D3EE);
    public static final Color VIOLET  = new Color(0x8B5CF6);
    public static final Color MAGENTA = new Color(0xE879F9);
    public static final Color GREEN   = new Color(0x34D399);
    public static final Color AMBER   = new Color(0xFBBF24);
    public static final Color RED     = new Color(0xFB7185);
    public static final Color BLUE    = new Color(0x60A5FA);

    /** Couleurs attribuees aux joueurs (dans l'ordre d'arrivee). */
    public static final Color[] AVATARS = { CYAN, MAGENTA, AMBER, GREEN, BLUE, RED };

    private static String uiFamily = "SansSerif";
    private static String uiSemibold = null;
    private static String monoFamily = Font.MONOSPACED;

    public static void install() {
        try {
            FlatInterFont.install();
            FlatJetBrainsMonoFont.install();
            uiFamily = FlatInterFont.FAMILY;
            uiSemibold = FlatInterFont.FAMILY_SEMIBOLD;
            monoFamily = FlatJetBrainsMonoFont.FAMILY;
            FlatLaf.setPreferredFontFamily(FlatInterFont.FAMILY);
            FlatLaf.setPreferredMonospacedFontFamily(FlatJetBrainsMonoFont.FAMILY);
        } catch (Throwable ignored) {
            // polices embarquees indisponibles : police systeme
        }
        FlatMacDarkLaf.setup();
        UIManager.put("Panel.background", BG);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("ScrollBar.thumbArc", 999);
        UIManager.put("ScrollBar.trackArc", 999);
        UIManager.put("ScrollBar.thumb", new Color(0x2E3C72));
        UIManager.put("ScrollBar.hoverThumbColor", new Color(0x3D4E94));
        UIManager.put("ScrollBar.track", new Color(0, 0, 0, 0));
        UIManager.put("Component.focusColor", CYAN);
        UIManager.put("TextComponent.arc", 999);
        UIManager.put("Button.arc", 999);
        UIManager.put("OptionPane.background", BG2);
        UIManager.put("Panel.background", BG);
    }

    // ---------------------------------------------------------------- polices

    public static Font font(float size) {
        return new Font(uiFamily, Font.PLAIN, 12).deriveFont(size);
    }

    public static Font semibold(float size) {
        if (uiSemibold != null) {
            return new Font(uiSemibold, Font.PLAIN, 12).deriveFont(size);
        }
        return new Font(uiFamily, Font.BOLD, 12).deriveFont(size);
    }

    public static Font bold(float size) {
        return new Font(uiFamily, Font.BOLD, 12).deriveFont(size);
    }

    public static Font mono(float size, int style) {
        return new Font(monoFamily, style, 12).deriveFont(size);
    }

    /** Style "pilule neon" pour un champ de saisie (via les proprietes FlatLaf). */
    public static void styleField(javax.swing.JTextField f, String placeholder, float size) {
        f.putClientProperty("JTextField.placeholderText", placeholder);
        f.putClientProperty("FlatLaf.style",
                "arc: 999; margin: 8,18,8,18; background: #0D1430; borderColor: #2A376A; "
                + "focusedBorderColor: #22D3EE; focusWidth: 0; innerFocusWidth: 0; caretColor: #22D3EE; "
                + "placeholderForeground: #5E6A94");
        f.setFont(font(size));
        f.setForeground(TEXT);
    }

    // ---------------------------------------------------------------- dessin

    public static Graphics2D aa(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        return g2;
    }

    public static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, a)));
    }

    public static Color mix(Color a, Color b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        return new Color(
                (int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    /** Valeur oscillante 0..1 (periode en ms) pour les pulsations. */
    public static float pulse(int periodMs) {
        double t = (System.currentTimeMillis() % periodMs) / (double) periodMs;
        return (float) (0.5 + 0.5 * Math.sin(t * 2 * Math.PI));
    }

    // ---------------------------------------------------------------- horloge d'animation partagee

    private static final List<JComponent> ANIMATED = new CopyOnWriteArrayList<JComponent>();
    private static Timer clock;

    /** Les composants enregistres sont repeints ~30 fois par seconde tant qu'ils sont visibles. */
    public static void animate(JComponent c) {
        ANIMATED.add(c);
        if (clock == null) {
            clock = new Timer(33, e -> {
                for (JComponent a : ANIMATED) {
                    if (a.isShowing()) {
                        a.repaint();
                    }
                }
            });
            clock.start();
        }
    }
}
