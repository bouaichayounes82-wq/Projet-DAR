package escapenet.client.ui;

import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.BasicStroke;
import java.awt.LayoutManager;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JPanel;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

/** Carte arrondie semi-transparente avec lueur ("flash") animee. */
public class Card extends JPanel {

    private int arc = 22;
    private Color fill = Theme.alpha(Theme.CARD, 230);
    private Color border = Theme.BORDER;
    private Color flashColor = Theme.GREEN;
    private float flash = 0f;
    private final Timer flashTimer;

    public Card(LayoutManager layout) {
        super(layout);
        setOpaque(false);
        setBorder(new EmptyBorder(16, 18, 16, 18));
        flashTimer = new Timer(16, e -> {
            flash -= 0.035f;
            if (flash <= 0f) {
                flash = 0f;
                ((Timer) e.getSource()).stop();
            }
            repaint();
        });
    }

    public Card fill(Color c) {
        this.fill = c;
        return this;
    }

    public Card arc(int a) {
        this.arc = a;
        return this;
    }

    /** Fait briller le contour (vert = succes, rouge = erreur...). */
    public void flash(Color c) {
        flashColor = c;
        flash = 1f;
        flashTimer.restart();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        int w = getWidth() - 2;
        int h = getHeight() - 2;
        RoundRectangle2D shape = new RoundRectangle2D.Float(1, 1, w, h, arc, arc);
        g2.setColor(fill);
        g2.fill(shape);
        g2.setColor(border);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(shape);
        if (flash > 0f) {
            for (int i = 5; i >= 1; i--) {
                g2.setColor(Theme.alpha(flashColor, (int) (flash * 22 * (6 - i))));
                g2.setStroke(new BasicStroke(i * 2.2f));
                g2.draw(shape);
            }
            g2.setColor(Theme.alpha(flashColor, (int) (flash * 255)));
            g2.setStroke(new BasicStroke(2f));
            g2.draw(shape);
        }
        g2.dispose();
    }
}
