package escapenet.client.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Arc2D;
import javax.swing.JComponent;

/** Chronometre circulaire : l'anneau se vide, change de couleur et pulse sous 60 secondes. */
public class TimerRing extends JComponent {

    private int remaining = 0;
    private int total = 1;
    private boolean running = false;

    public TimerRing() {
        setOpaque(false);
        Theme.animate(this);
    }

    public void update(int remainingSeconds, int totalSeconds, boolean isRunning) {
        this.remaining = Math.max(0, remainingSeconds);
        this.total = Math.max(1, totalSeconds);
        this.running = isRunning;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(114, 114);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        int d = Math.min(getWidth(), getHeight()) - 20;
        int x = (getWidth() - d) / 2;
        int y = (getHeight() - d) / 2;
        float frac = Math.min(1f, remaining / (float) total);

        Color c;
        if (frac > 0.5f) {
            c = Theme.CYAN;
        } else if (frac > 0.25f) {
            c = Theme.mix(Theme.CYAN, Theme.AMBER, (0.5f - frac) / 0.25f);
        } else {
            c = Theme.mix(Theme.AMBER, Theme.RED, (0.25f - frac) / 0.25f);
        }
        boolean urgent = running && remaining <= 60;
        float p = urgent ? Theme.pulse(900) : 0f;

        // piste
        g2.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.setColor(Theme.alpha(Theme.BORDER, 200));
        g2.drawOval(x, y, d, d);

        // lueur + arc de progression
        double angle = 360.0 * frac;
        if (angle > 0) {
            for (int i = 4; i >= 1; i--) {
                g2.setColor(Theme.alpha(c, (int) ((18 + 30 * p) * (5 - i))));
                g2.setStroke(new BasicStroke(10f + i * 4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new Arc2D.Double(x, y, d, d, 90, -angle, Arc2D.OPEN));
            }
            g2.setColor(c);
            g2.setStroke(new BasicStroke(10f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Arc2D.Double(x, y, d, d, 90, -angle, Arc2D.OPEN));
        }

        // texte
        String t = String.format("%02d:%02d", remaining / 60, remaining % 60);
        g2.setFont(Theme.mono(d * 0.27f, java.awt.Font.BOLD));
        FontMetrics fm = g2.getFontMetrics();
        g2.setColor(urgent ? Theme.mix(Theme.TEXT, Theme.RED, p) : Theme.TEXT);
        g2.drawString(t, (getWidth() - fm.stringWidth(t)) / 2, getHeight() / 2 + fm.getAscent() / 2 - 4);
        g2.setFont(Theme.semibold(9.5f));
        fm = g2.getFontMetrics();
        g2.setColor(Theme.MUTED);
        String lab = "RESTANT";
        g2.drawString(lab, (getWidth() - fm.stringWidth(lab)) / 2, getHeight() / 2 + fm.getAscent() + 14);
        g2.dispose();
    }
}
