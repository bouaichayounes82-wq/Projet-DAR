package escapenet.client.ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.text.SimpleDateFormat;
import java.util.Date;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;

/** Fil des evenements JMS : une ligne par evenement, avec une pastille coloree selon son type. */
public class EventFeed extends JScrollPane {

    private final JPanel list = new TrackWidthPanel();
    private final SimpleDateFormat time = new SimpleDateFormat("HH:mm:ss");

    public EventFeed() {
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setOpaque(false);
        list.setBorder(new EmptyBorder(2, 0, 2, 6));
        setViewportView(list);
        setOpaque(false);
        getViewport().setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder());
        setHorizontalScrollBarPolicy(HORIZONTAL_SCROLLBAR_NEVER);
    }

    public static Color colorOf(String type) {
        if ("STAGE_SOLVED".equals(type)) return Theme.GREEN;
        if ("WRONG_ANSWER".equals(type) || "GAME_LOST".equals(type)) return Theme.RED;
        if ("HINT_USED".equals(type)) return Theme.AMBER;
        if ("GAME_WON".equals(type)) return Theme.AMBER;
        if ("GAME_STARTED".equals(type)) return Theme.CYAN;
        return Theme.BLUE;
    }

    /** Ajoute un evenement en haut de la liste (le plus recent d'abord). */
    public void add(String type, String text) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(4, 2, 4, 2));
        row.add(new Icon(type), BorderLayout.WEST);
        JLabel l = new JLabel(text);
        l.setFont(Theme.font(13f));
        l.setForeground(Theme.TEXT);
        row.add(l, BorderLayout.CENTER);
        JLabel t = new JLabel(time.format(new Date()));
        t.setFont(Theme.mono(11f, java.awt.Font.PLAIN));
        t.setForeground(Theme.MUTED);
        row.add(t, BorderLayout.EAST);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        list.add(row, 0);
        if (list.getComponentCount() > 40) {
            list.remove(list.getComponentCount() - 1);
        }
        list.revalidate();
        list.repaint();
        getVerticalScrollBar().setValue(0);
    }

    /** Pastille d'evenement dessinee en Java2D (aucune police necessaire). */
    private static class Icon extends JComponent {
        private final String type;

        Icon(String type) {
            this.type = type;
            setPreferredSize(new Dimension(22, 22));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Theme.aa(g);
            Color c = colorOf(type);
            float cx = 11;
            float cy = 11;
            g2.setColor(Theme.alpha(c, 45));
            g2.fill(new Ellipse2D.Float(0, 0, 22, 22));
            g2.setColor(c);
            g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            if ("STAGE_SOLVED".equals(type)) {
                Path2D.Float p = new Path2D.Float();
                p.moveTo(cx - 4.5, cy);
                p.lineTo(cx - 1, cy + 3.5);
                p.lineTo(cx + 5, cy - 3.5);
                g2.draw(p);
            } else if ("WRONG_ANSWER".equals(type)) {
                g2.draw(new Line2D.Float(cx - 3.5f, cy - 3.5f, cx + 3.5f, cy + 3.5f));
                g2.draw(new Line2D.Float(cx - 3.5f, cy + 3.5f, cx + 3.5f, cy - 3.5f));
            } else if ("GAME_STARTED".equals(type)) {
                Path2D.Float p = new Path2D.Float();
                p.moveTo(cx - 3, cy - 5);
                p.lineTo(cx + 5, cy);
                p.lineTo(cx - 3, cy + 5);
                p.closePath();
                g2.fill(p);
            } else if ("HINT_USED".equals(type)) {
                g2.setFont(Theme.bold(13f));
                g2.drawString("?", cx - 3.5f, cy + 4.5f);
            } else if ("GAME_WON".equals(type)) {
                Path2D.Float s = new Path2D.Float();
                for (int i = 0; i < 10; i++) {
                    double a = -Math.PI / 2 + i * Math.PI / 5;
                    double r = (i % 2 == 0) ? 6.5 : 2.8;
                    float x = (float) (cx + r * Math.cos(a));
                    float y = (float) (cy + r * Math.sin(a));
                    if (i == 0) s.moveTo(x, y); else s.lineTo(x, y);
                }
                s.closePath();
                g2.fill(s);
            } else if ("GAME_LOST".equals(type)) {
                g2.draw(new Ellipse2D.Float(cx - 5, cy - 5, 10, 10));
                g2.draw(new Line2D.Float(cx, cy, cx, cy - 3.5f));
                g2.draw(new Line2D.Float(cx, cy, cx + 3, cy + 1));
            } else {
                g2.draw(new Line2D.Float(cx - 4, cy, cx + 4, cy));
                g2.draw(new Line2D.Float(cx, cy - 4, cx, cy + 4));
            }
            g2.dispose();
        }
    }
}
