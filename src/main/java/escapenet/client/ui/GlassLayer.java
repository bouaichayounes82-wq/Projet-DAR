package escapenet.client.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.AffineTransform;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import javax.swing.JComponent;
import javax.swing.Timer;

/**
 * Calque transparent au-dessus de la fenetre : notifications ("toasts") qui glissent en haut a droite,
 * et ecran de fin (victoire avec confettis / defaite) avec le classement.
 */
public class GlassLayer extends JComponent {

    private static class Toast {
        String text;
        Color accent;
        long born;
    }

    private static class Confetti {
        float x, y, vx, vy, rot, vr, size;
        Color color;
    }

    private final List<Toast> toasts = new ArrayList<Toast>();
    private final List<Confetti> confetti = new ArrayList<Confetti>();
    private final Random rnd = new Random();
    private final Timer timer;
    private final GradientButton closeButton = new GradientButton("Fermer", GradientButton.Kind.PRIMARY);

    private boolean overlay = false;
    private boolean won = false;
    private String title = "";
    private String subtitle = "";
    private List<String> board = new ArrayList<String>();
    private long overlayStart;

    public GlassLayer() {
        setOpaque(false);
        setLayout(null);
        closeButton.setVisible(false);
        closeButton.addActionListener(e -> hideOverlay());
        add(closeButton);
        timer = new Timer(16, e -> tick());
    }

    @Override
    public boolean contains(int x, int y) {
        return overlay;   // sans ecran de fin, les clics traversent le calque
    }

    @Override
    public void doLayout() {
        int bw = closeButton.getPreferredSize().width;
        closeButton.setBounds((getWidth() - bw) / 2, getHeight() / 2 + 150, bw, 42);
    }

    // ------------------------------------------------------------ toasts

    public void toast(String text, Color accent) {
        Toast t = new Toast();
        t.text = text;
        t.accent = accent;
        t.born = System.currentTimeMillis();
        toasts.add(t);
        while (toasts.size() > 4) {
            toasts.remove(0);
        }
        timer.start();
        repaint();
    }

    // ------------------------------------------------------------ ecran de fin

    public void showEnd(boolean victory, String t, String sub, List<String> leaderboard) {
        won = victory;
        title = t;
        subtitle = sub;
        board = new ArrayList<String>(leaderboard);
        overlay = true;
        overlayStart = System.currentTimeMillis();
        confetti.clear();
        if (victory) {
            for (int i = 0; i < 170; i++) {
                confetti.add(newConfetti(true));
            }
        }
        closeButton.setVisible(true);
        timer.start();
        doLayout();
        repaint();
    }

    private void hideOverlay() {
        overlay = false;
        closeButton.setVisible(false);
        confetti.clear();
        repaint();
    }

    private Confetti newConfetti(boolean initial) {
        Confetti c = new Confetti();
        Color[] pal = {Theme.CYAN, Theme.MAGENTA, Theme.AMBER, Theme.GREEN, Theme.BLUE, Color.WHITE};
        c.color = pal[rnd.nextInt(pal.length)];
        c.x = rnd.nextFloat() * Math.max(1, getWidth());
        c.y = initial ? -rnd.nextFloat() * Math.max(300, getHeight()) : -20;
        c.vx = (rnd.nextFloat() - 0.5f) * 2.2f;
        c.vy = 2f + rnd.nextFloat() * 3.2f;
        c.rot = rnd.nextFloat() * 6.28f;
        c.vr = (rnd.nextFloat() - 0.5f) * 0.3f;
        c.size = 6 + rnd.nextFloat() * 8;
        return c;
    }

    private void tick() {
        long now = System.currentTimeMillis();
        for (Iterator<Toast> it = toasts.iterator(); it.hasNext();) {
            if (now - it.next().born > 3600) {
                it.remove();
            }
        }
        for (int i = 0; i < confetti.size(); i++) {
            Confetti c = confetti.get(i);
            c.x += c.vx;
            c.y += c.vy;
            c.rot += c.vr;
            if (c.y > getHeight() + 20) {
                confetti.set(i, newConfetti(false));
            }
        }
        if (toasts.isEmpty() && !overlay) {
            timer.stop();
        }
        repaint();
    }

    // ------------------------------------------------------------ dessin

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        int w = getWidth();
        int h = getHeight();

        if (overlay) {
            float appear = Math.min(1f, (System.currentTimeMillis() - overlayStart) / 350f);
            g2.setColor(new Color(5, 8, 20, (int) (205 * appear)));
            g2.fillRect(0, 0, w, h);
            paintEndCard(g2, w, h, appear);
            for (Confetti c : confetti) {
                AffineTransform old = g2.getTransform();
                g2.translate(c.x, c.y);
                g2.rotate(c.rot);
                g2.setColor(c.color);
                g2.fillRect((int) (-c.size / 2), (int) (-c.size / 4), (int) c.size, (int) (c.size / 2));
                g2.setTransform(old);
            }
        }

        // toasts (en haut a droite)
        long now = System.currentTimeMillis();
        int y = 78;
        for (Toast t : toasts) {
            long age = now - t.born;
            float in = Math.min(1f, age / 260f);
            float out = age > 3100 ? Math.max(0f, 1f - (age - 3100) / 500f) : 1f;
            float a = in * out;
            g2.setFont(Theme.semibold(13.5f));
            FontMetrics fm = g2.getFontMetrics();
            String text = fit(t.text, fm, 380);
            int tw = fm.stringWidth(text) + 56;
            int th = 46;
            int x = w - tw - 22 + (int) ((1f - in) * 60);
            g2.setColor(new Color(10, 15, 35, (int) (235 * a)));
            g2.fill(new RoundRectangle2D.Float(x, y, tw, th, 16, 16));
            g2.setColor(Theme.alpha(t.accent, (int) (230 * a)));
            g2.fill(new RoundRectangle2D.Float(x, y + 8, 5, th - 16, 5, 5));
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(Theme.alpha(t.accent, (int) (90 * a)));
            g2.draw(new RoundRectangle2D.Float(x, y, tw, th, 16, 16));
            g2.setColor(Theme.alpha(Theme.TEXT, (int) (255 * a)));
            g2.drawString(text, x + 24, y + (th - fm.getHeight()) / 2 + fm.getAscent());
            y += th + 10;
        }
        g2.dispose();
    }

    private void paintEndCard(Graphics2D g2, int w, int h, float appear) {
        int cw = 560;
        int ch = 410;
        int x = (w - cw) / 2;
        int y = (int) ((h - ch) / 2 - 20 + (1 - appear) * 30);
        Color accent = won ? Theme.AMBER : Theme.RED;
        g2.setColor(Theme.alpha(Theme.CARD, (int) (250 * appear)));
        g2.fill(new RoundRectangle2D.Float(x, y, cw, ch, 30, 30));
        for (int i = 4; i >= 1; i--) {
            g2.setColor(Theme.alpha(accent, (int) (14 * appear * (5 - i))));
            g2.setStroke(new BasicStroke(i * 3f));
            g2.draw(new RoundRectangle2D.Float(x, y, cw, ch, 30, 30));
        }
        g2.setColor(Theme.alpha(accent, (int) (230 * appear)));
        g2.setStroke(new BasicStroke(2f));
        g2.draw(new RoundRectangle2D.Float(x, y, cw, ch, 30, 30));

        g2.setFont(Theme.bold(38f));
        FontMetrics fm = g2.getFontMetrics();
        g2.setPaint(new GradientPaint(x, y, won ? Theme.AMBER : Theme.RED, x + cw, y, won ? Theme.MAGENTA : Theme.VIOLET));
        g2.drawString(title, x + (cw - fm.stringWidth(title)) / 2, y + 66);

        g2.setFont(Theme.font(15f));
        fm = g2.getFontMetrics();
        g2.setColor(Theme.MUTED);
        g2.drawString(subtitle, x + (cw - fm.stringWidth(subtitle)) / 2, y + 96);

        g2.setFont(Theme.semibold(12f));
        g2.setColor(Theme.CYAN);
        g2.drawString("CLASSEMENT DES ÉQUIPES", x + 40, y + 148);
        g2.setColor(Theme.alpha(Theme.BORDER, 220));
        g2.drawLine(x + 40, y + 158, x + cw - 40, y + 158);
        g2.setFont(Theme.font(16f));
        fm = g2.getFontMetrics();
        int ly = y + 192;
        if (board.isEmpty()) {
            g2.setColor(Theme.MUTED);
            g2.drawString("Aucune équipe pour l'instant.", x + 40, ly);
        }
        for (int i = 0; i < board.size() && i < 4; i++) {
            g2.setColor(i == 0 ? Theme.AMBER : Theme.TEXT);
            g2.drawString(fit(board.get(i), fm, cw - 80), x + 40, ly);
            ly += 32;
        }
    }

    private static String fit(String s, FontMetrics fm, int max) {
        if (fm.stringWidth(s) <= max) {
            return s;
        }
        while (s.length() > 4 && fm.stringWidth(s + "…") > max) {
            s = s.substring(0, s.length() - 1);
        }
        return s + "…";
    }
}
