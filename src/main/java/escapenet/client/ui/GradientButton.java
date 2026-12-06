package escapenet.client.ui;

import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.BasicStroke;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import javax.swing.JButton;

/** Bouton "pilule" : PRIMARY = degrade cyan/violet, WARN = contour ambre, GHOST = discret. */
public class GradientButton extends JButton {

    public enum Kind { PRIMARY, WARN, GHOST }

    private final Kind kind;
    private boolean hover;
    private boolean pressed;

    public GradientButton(String text, Kind kind) {
        super(text);
        this.kind = kind;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setFont(Theme.semibold(13f));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
            @Override
            public void mouseExited(MouseEvent e) { hover = false; pressed = false; repaint(); }
            @Override
            public void mousePressed(MouseEvent e) { pressed = true; repaint(); }
            @Override
            public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
        });
    }

    @Override
    public Dimension getPreferredSize() {
        FontMetrics fm = getFontMetrics(getFont());
        return new Dimension(fm.stringWidth(getText()) + 44, 42);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Theme.aa(g);
        int w = getWidth() - 1;
        int h = getHeight() - 1;
        RoundRectangle2D shape = new RoundRectangle2D.Float(0, 0, w, h, h, h);
        boolean on = isEnabled();
        int dy = pressed ? 1 : 0;

        if (kind == Kind.PRIMARY) {
            if (on && hover) {
                g2.setColor(Theme.alpha(Theme.CYAN, 55));
                g2.setStroke(new BasicStroke(6f));
                g2.draw(shape);
            }
            g2.setPaint(on
                    ? new GradientPaint(0, 0, hover ? Theme.CYAN.brighter() : Theme.CYAN, w, 0, Theme.VIOLET)
                    : new GradientPaint(0, 0, Theme.alpha(Theme.MUTED, 70), w, 0, Theme.alpha(Theme.MUTED, 70)));
            g2.fill(shape);
        } else if (kind == Kind.WARN) {
            g2.setColor(Theme.alpha(Theme.AMBER, on ? (hover ? 50 : 20) : 8));
            g2.fill(shape);
            g2.setColor(on ? Theme.AMBER : Theme.alpha(Theme.MUTED, 90));
            g2.setStroke(new BasicStroke(1.6f));
            g2.draw(shape);
        } else {
            g2.setColor(Theme.alpha(Theme.TEXT, hover ? 30 : 12));
            g2.fill(shape);
            g2.setColor(Theme.BORDER);
            g2.draw(shape);
        }

        FontMetrics fm = g2.getFontMetrics(getFont());
        g2.setFont(getFont());
        if (kind == Kind.PRIMARY) {
            g2.setColor(on ? java.awt.Color.WHITE : Theme.alpha(Theme.TEXT, 110));
        } else if (kind == Kind.WARN) {
            g2.setColor(on ? Theme.AMBER : Theme.alpha(Theme.MUTED, 150));
        } else {
            g2.setColor(Theme.TEXT);
        }
        int tx = (getWidth() - fm.stringWidth(getText())) / 2;
        int ty = (getHeight() - fm.getHeight()) / 2 + fm.getAscent() + dy;
        g2.drawString(getText(), tx, ty);
        g2.dispose();
    }
}
