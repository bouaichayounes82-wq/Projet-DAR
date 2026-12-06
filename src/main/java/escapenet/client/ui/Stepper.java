package escapenet.client.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import javax.swing.JComponent;

/** Progression des salles : etapes validees (coche verte), etape courante (lueur), etapes a venir. */
public class Stepper extends JComponent {

    private static final String[] DEFAULT_LABELS = {"Serveurs", "Terminal", "Coffre", "Quiz final"};

    private int current = 1;
    private int count = 4;
    private boolean allDone = false;
    private boolean started = false;

    public Stepper() {
        setOpaque(false);
        Theme.animate(this);
    }

    public void update(int currentStage, int stageCount, boolean started, boolean allDone) {
        this.current = currentStage;
        this.count = Math.max(1, stageCount);
        this.started = started;
        this.allDone = allDone;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(400, 70);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        int w = getWidth();
        int r = 15;
        int cy = 20;
        int margin = 54;
        float step = count == 1 ? 0 : (w - 2f * margin) / (count - 1);

        // connecteurs
        for (int i = 0; i < count - 1; i++) {
            float x1 = margin + i * step + r + 4;
            float x2 = margin + (i + 1) * step - r - 4;
            boolean done = allDone || (started && i + 1 < current);
            g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(done ? Theme.GREEN : Theme.alpha(Theme.BORDER, 220));
            g2.drawLine((int) x1, cy, (int) x2, cy);
        }
        for (int i = 0; i < count; i++) {
            int n = i + 1;
            float cx = margin + i * step;
            boolean done = allDone || (started && n < current);
            boolean now = started && !allDone && n == current;
            Ellipse2D circle = new Ellipse2D.Float(cx - r, cy - r, 2 * r, 2 * r);
            if (done) {
                g2.setColor(Theme.alpha(Theme.GREEN, 40));
                g2.fill(new Ellipse2D.Float(cx - r - 4, cy - r - 4, 2 * r + 8, 2 * r + 8));
                g2.setColor(Theme.GREEN);
                g2.fill(circle);
                g2.setColor(Theme.BG);
                g2.setStroke(new BasicStroke(3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D.Float tick = new Path2D.Float();
                tick.moveTo(cx - 6, cy);
                tick.lineTo(cx - 1.5f, cy + 5);
                tick.lineTo(cx + 7, cy - 5);
                g2.draw(tick);
            } else if (now) {
                float p = Theme.pulse(1400);
                for (int k = 3; k >= 1; k--) {
                    g2.setColor(Theme.alpha(Theme.CYAN, (int) ((20 + 30 * p) * (4 - k) / 1.5)));
                    g2.fill(new Ellipse2D.Float(cx - r - k * 4, cy - r - k * 4, 2 * (r + k * 4), 2 * (r + k * 4)));
                }
                g2.setColor(Theme.CYAN);
                g2.fill(circle);
                g2.setColor(Theme.BG);
                drawCentered(g2, String.valueOf(n), cx, cy, true);
            } else {
                g2.setColor(Theme.alpha(Theme.CARD, 255));
                g2.fill(circle);
                g2.setColor(Theme.BORDER);
                g2.setStroke(new BasicStroke(2f));
                g2.draw(circle);
                g2.setColor(Theme.MUTED);
                drawCentered(g2, String.valueOf(n), cx, cy, false);
            }
            // etiquette
            String label = count == DEFAULT_LABELS.length ? DEFAULT_LABELS[i] : "Salle " + n;
            g2.setFont(Theme.semibold(11.5f));
            FontMetrics fm = g2.getFontMetrics();
            Color lc = now ? Theme.CYAN : (done ? Theme.GREEN : Theme.MUTED);
            g2.setColor(lc);
            g2.drawString(label, cx - fm.stringWidth(label) / 2f, cy + r + 20);
        }
        g2.dispose();
    }

    private void drawCentered(Graphics2D g2, String s, float cx, float cy, boolean bold) {
        g2.setFont(bold ? Theme.bold(13f) : Theme.semibold(13f));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(s, cx - fm.stringWidth(s) / 2f, cy + fm.getAscent() / 2f - 1);
    }
}
