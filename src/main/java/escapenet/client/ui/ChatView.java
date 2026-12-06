package escapenet.client.ui;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;

/** Zone de chat en bulles : messages de l'equipe a gauche, les vôtres a droite, messages systeme au centre. */
public class ChatView extends JScrollPane {

    private final JPanel list = new TrackWidthPanel();

    public ChatView() {
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setOpaque(false);
        list.setBorder(new EmptyBorder(8, 4, 8, 8));
        setViewportView(list);
        setOpaque(false);
        getViewport().setOpaque(false);
        setBorder(BorderFactory.createEmptyBorder());
        setHorizontalScrollBarPolicy(HORIZONTAL_SCROLLBAR_NEVER);
        getVerticalScrollBar().setUnitIncrement(16);
    }

    /** Message d'un joueur. */
    public void addChat(String from, String text, boolean mine, Color accent) {
        Bubble b = new Bubble(mine ? null : from, text, mine, accent);
        addRow(b, mine ? FlowLayout.RIGHT : FlowLayout.LEFT);
    }

    /** Message systeme (arrivee, depart, indice...). */
    public void addSystem(String text, Color color) {
        JLabel l = new JLabel(text.length() > 38 ? html(text, 270, 12) : text);
        l.setFont(Theme.font(12f));
        l.setForeground(color);
        l.setBorder(new EmptyBorder(3, 12, 3, 12));
        JPanel pill = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = Theme.aa(g);
                g2.setColor(Theme.alpha(Theme.mix(Theme.CARD, getForegroundColor(), 0.12f), 255));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 16, 16));
                g2.dispose();
            }

            private Color getForegroundColor() {
                return color;
            }
        };
        pill.setOpaque(false);
        pill.add(l);
        addRow(pill, FlowLayout.CENTER);
    }

    private void addRow(JPanel content, int align) {
        JPanel row = new JPanel(new FlowLayout(align, 0, 4));
        row.setOpaque(false);
        row.add(content);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height + 8));
        list.add(row);
        list.revalidate();
        SwingUtilities.invokeLater(() -> getVerticalScrollBar().setValue(getVerticalScrollBar().getMaximum()));
    }

    static String html(String s, int width, int size) {
        String e = s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
        return "<html><div style='width:" + width + "px'>" + e + "</div></html>";
    }

    /** Une bulle de discussion. */
    private static class Bubble extends JPanel {
        private final boolean mine;
        private final Color accent;

        Bubble(String name, String text, boolean mine, Color accent) {
            super(new BorderLayout(0, 2));
            this.mine = mine;
            this.accent = accent;
            setOpaque(false);
            setBorder(new EmptyBorder(8, 13, 9, 13));
            if (name != null) {
                JLabel n = new JLabel(name);
                n.setFont(Theme.semibold(11.5f));
                n.setForeground(accent);
                add(n, BorderLayout.NORTH);
            }
            JLabel t = new JLabel(html(text, 215, 14));
            t.setFont(Theme.font(14f));
            t.setForeground(mine ? Theme.BG : Theme.TEXT);
            add(t, BorderLayout.CENTER);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = Theme.aa(g);
            RoundRectangle2D shape = new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, 18, 18);
            if (mine) {
                g2.setPaint(new java.awt.GradientPaint(0, 0, Theme.CYAN, getWidth(), getHeight(), Theme.mix(Theme.CYAN, Theme.VIOLET, 0.55f)));
                g2.fill(shape);
            } else {
                g2.setColor(Theme.alpha(Theme.mix(Theme.CARD, accent, 0.10f), 255));
                g2.fill(shape);
                g2.setColor(Theme.alpha(accent, 70));
                g2.draw(shape);
            }
            g2.dispose();
        }
    }
}
