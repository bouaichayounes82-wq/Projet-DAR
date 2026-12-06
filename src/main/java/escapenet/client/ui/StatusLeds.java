package escapenet.client.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.HashMap;
import java.util.Map;
import javax.swing.JComponent;

/**
 * Quatre voyants (RMI, TCP, JMS, JNDI) : verts quand la connexion est etablie,
 * ils "flashent" a chaque message pour montrer quelle technologie travaille en direct.
 */
public class StatusLeds extends JComponent {

    private static final String[] TECHS = {"RMI", "TCP", "JMS", "JNDI"};
    private final Map<String, Boolean> up = new HashMap<String, Boolean>();
    private final Map<String, Long> lastPulse = new HashMap<String, Long>();

    public StatusLeds() {
        setOpaque(false);
        Theme.animate(this);
    }

    public void setUp(String tech, boolean isUp) {
        up.put(tech, isUp);
        repaint();
    }

    public void pulse(String tech) {
        lastPulse.put(tech, System.currentTimeMillis());
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(4 * 76, 32);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        g2.setFont(Theme.semibold(11.5f));
        FontMetrics fm = g2.getFontMetrics();
        for (int i = 0; i < TECHS.length; i++) {
            String t = TECHS[i];
            int x = i * 76;
            boolean on = Boolean.TRUE.equals(up.get(t));
            Long lp = lastPulse.get(t);
            float flash = lp == null ? 0f : Math.max(0f, 1f - (System.currentTimeMillis() - lp) / 650f);
            Color base = on ? Theme.GREEN : Theme.RED;

            g2.setColor(Theme.alpha(Theme.CARD, 230));
            g2.fill(new RoundRectangle2D.Float(x, 3, 70, 26, 26, 26));
            g2.setColor(Theme.alpha(Theme.mix(Theme.BORDER, base, flash), 255));
            g2.draw(new RoundRectangle2D.Float(x, 3, 70, 26, 26, 26));
            if (flash > 0) {
                g2.setColor(Theme.alpha(base, (int) (flash * 90)));
                g2.fill(new Ellipse2D.Float(x + 5, 6, 20, 20));
            }
            g2.setColor(base);
            g2.fill(new Ellipse2D.Float(x + 11, 12, 8, 8));
            g2.setColor(flash > 0 ? Theme.TEXT : Theme.MUTED);
            g2.drawString(t, x + 26, 3 + 13 + fm.getAscent() / 2f - 1);
        }
        g2.dispose();
    }
}
