package escapenet.client.ui;

import java.awt.Dimension;
import java.awt.Rectangle;
import javax.swing.JPanel;
import javax.swing.Scrollable;

/** Panneau de defilement qui prend exactement la largeur visible (le contenu ne deborde jamais). */
public class TrackWidthPanel extends JPanel implements Scrollable {

    @Override
    public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }

    @Override
    public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 16; }

    @Override
    public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return 80; }

    @Override
    public boolean getScrollableTracksViewportWidth() { return true; }

    @Override
    public boolean getScrollableTracksViewportHeight() { return false; }
}
