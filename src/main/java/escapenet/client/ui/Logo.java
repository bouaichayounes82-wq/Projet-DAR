package escapenet.client.ui;

import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JComponent;

/** Logo EscapeNet : pastille degradee avec un trou de serrure + mot-symbole. */
public class Logo extends JComponent {

    public Logo() {
        setOpaque(false);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(190, 40);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        int s = 38;
        g2.setPaint(new GradientPaint(0, 0, Theme.CYAN, s, s, Theme.VIOLET));
        g2.fill(new RoundRectangle2D.Float(0, 0, s, s, 13, 13));
        // trou de serrure
        g2.setColor(java.awt.Color.WHITE);
        g2.fill(new Ellipse2D.Float(s / 2f - 6, 9, 12, 12));
        Path2D.Float key = new Path2D.Float();
        key.moveTo(s / 2f - 3, 19);
        key.lineTo(s / 2f + 3, 19);
        key.lineTo(s / 2f + 5, 30);
        key.lineTo(s / 2f - 5, 30);
        key.closePath();
        g2.fill(key);

        g2.setFont(Theme.bold(20f));
        FontMetrics fm = g2.getFontMetrics();
        int y = (s - fm.getHeight()) / 2 + fm.getAscent();
        g2.setColor(Theme.TEXT);
        g2.drawString("ESCAPE", s + 12, y);
        int x = s + 12 + fm.stringWidth("ESCAPE");
        g2.setPaint(new GradientPaint(x, 0, Theme.CYAN, x + 46, 0, Theme.MAGENTA));
        g2.drawString("NET", x, y);
        g2.dispose();
    }
}
