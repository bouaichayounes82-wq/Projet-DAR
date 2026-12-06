package escapenet.client.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JComponent;

/** Equipiers : avatars colores avec initiale, pastille "en ligne", emplacements vides en pointilles. */
public class PlayerStrip extends JComponent {

    private List<String> players = new ArrayList<String>();
    private int teamSize = 3;
    private String me = "";

    public PlayerStrip() {
        setOpaque(false);
    }

    public void update(List<String> players, int teamSize, String me) {
        this.players = new ArrayList<String>(players);
        this.teamSize = teamSize;
        this.me = me;
        repaint();
    }

    public static Color colorOf(List<String> players, String name) {
        int i = players.indexOf(name);
        if (i < 0) {
            i = Math.abs(name.hashCode());
        }
        return Theme.AVATARS[i % Theme.AVATARS.length];
    }

    private String label(String name) {
        return name.equals(me) ? name + " (vous)" : name;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(Math.max(1, teamSize) * 170, 46);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        int d = 36;
        g2.setFont(Theme.semibold(12.5f));
        FontMetrics measure = g2.getFontMetrics();
        int x = 0;
        for (int i = 0; i < teamSize; i++) {
            if (i > 0) {
                String prev = i - 1 < players.size() ? label(players.get(i - 1)) : "en attente";
                x += d + 9 + measure.stringWidth(prev) + 34;
            }
            Ellipse2D circle = new Ellipse2D.Float(x, 4, d, d);
            if (i < players.size()) {
                String name = players.get(i);
                Color c = Theme.AVATARS[i % Theme.AVATARS.length];
                if (name.equals(me)) {
                    g2.setColor(Theme.alpha(c, 70));
                    g2.fill(new Ellipse2D.Float(x - 4, 0, d + 8, d + 8));
                }
                g2.setPaint(new GradientPaint(x, 4, c.brighter(), x + d, 4 + d, c.darker()));
                g2.fill(circle);
                g2.setColor(Theme.BG);
                g2.setFont(Theme.bold(15f));
                FontMetrics fm = g2.getFontMetrics();
                String ini = name.substring(0, 1).toUpperCase();
                g2.drawString(ini, x + (d - fm.stringWidth(ini)) / 2f, 4 + (d + fm.getAscent() - fm.getDescent()) / 2f);
                // pastille "en ligne"
                g2.setColor(Theme.BG);
                g2.fill(new Ellipse2D.Float(x + d - 11, 4 + d - 11, 13, 13));
                g2.setColor(Theme.GREEN);
                g2.fill(new Ellipse2D.Float(x + d - 9, 4 + d - 9, 9, 9));
                // nom
                g2.setFont(Theme.semibold(12.5f));
                fm = g2.getFontMetrics();
                g2.setColor(name.equals(me) ? Theme.TEXT : Theme.MUTED);
                g2.drawString(label(name), x + d + 9, 4 + d / 2f + fm.getAscent() / 2f - 2);
            } else {
                g2.setColor(Theme.alpha(Theme.MUTED, 120));
                g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                        new float[] {3f, 4f}, 0f));
                g2.draw(circle);
                g2.setFont(Theme.font(12.5f));
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(Theme.alpha(Theme.MUTED, 150));
                g2.drawString("en attente", x + d + 9, 4 + d / 2f + fm.getAscent() / 2f - 2);
            }
        }
        g2.dispose();
    }
}
