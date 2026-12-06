package escapenet.client.ui;

import java.awt.Graphics;
import java.awt.LayoutManager;
import javax.swing.JPanel;
import javax.swing.Timer;

/** Panneau qui "tremble" (mauvaise reponse). */
public class ShakePanel extends JPanel {

    private int offset = 0;
    private long start;
    private final Timer timer;

    public ShakePanel(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        timer = new Timer(16, e -> {
            long t = System.currentTimeMillis() - start;
            if (t > 450) {
                offset = 0;
                ((Timer) e.getSource()).stop();
            } else {
                double decay = 1.0 - t / 450.0;
                offset = (int) Math.round(Math.sin(t / 22.0) * 9 * decay);
            }
            repaint();
        });
    }

    public void shake() {
        start = System.currentTimeMillis();
        timer.restart();
    }

    @Override
    public void paint(Graphics g) {
        g.translate(offset, 0);
        super.paint(g);
        g.translate(-offset, 0);
    }
}
