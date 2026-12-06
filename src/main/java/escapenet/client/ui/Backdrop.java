package escapenet.client.ui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.LayoutManager;
import java.awt.RadialGradientPaint;
import java.awt.geom.Point2D;
import javax.swing.JPanel;

/** Fond de fenetre : degrade sombre, halos lumineux et fine grille "cyber". */
public class Backdrop extends JPanel {

    public Backdrop(LayoutManager layout) {
        super(layout);
        setOpaque(true);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        int w = getWidth();
        int h = getHeight();
        g2.setPaint(new GradientPaint(0, 0, Theme.BG, 0, h, Theme.BG2));
        g2.fillRect(0, 0, w, h);

        float r = Math.max(w, h) * 0.6f;
        g2.setPaint(new RadialGradientPaint(new Point2D.Float(w * 0.08f, -h * 0.05f), r,
                new float[] {0f, 1f}, new Color[] {Theme.alpha(Theme.CYAN, 48), Theme.alpha(Theme.CYAN, 0)}));
        g2.fillRect(0, 0, w, h);
        g2.setPaint(new RadialGradientPaint(new Point2D.Float(w * 0.95f, h * 1.02f), r,
                new float[] {0f, 1f}, new Color[] {Theme.alpha(Theme.VIOLET, 60), Theme.alpha(Theme.VIOLET, 0)}));
        g2.fillRect(0, 0, w, h);

        g2.setColor(new Color(255, 255, 255, 7));
        for (int x = 0; x < w; x += 44) {
            g2.drawLine(x, 0, x, h);
        }
        for (int y = 0; y < h; y += 44) {
            g2.drawLine(0, y, w, y);
        }
        g2.dispose();
    }
}
