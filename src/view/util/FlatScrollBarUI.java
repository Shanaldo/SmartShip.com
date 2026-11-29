package view.util;

import javax.swing.*;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.basic.BasicScrollBarUI;
import java.awt.*;

/**
 * FlatScrollBarUI
 * ---------------
 * Thin, rounded scrollbars with no arrow buttons (like a modern web page),
 * instead of the chunky grey Windows ones. Installed for the whole app in
 * SmartShipMainFrame.applyLookAndFeel().
 */
public class FlatScrollBarUI extends BasicScrollBarUI {

    private static final int SIZE = 10;

    public static ComponentUI createUI(JComponent c) { return new FlatScrollBarUI(); }

    @Override
    protected void configureScrollBarColors() {
        thumbColor = Theme.SCROLL_THUMB;
        trackColor = new Color(0, 0, 0, 0);
    }

    @Override
    public void installUI(JComponent c) {
        super.installUI(c);
        c.setOpaque(false);
        c.setPreferredSize(scrollbar.getOrientation() == JScrollBar.VERTICAL
                ? new Dimension(SIZE, 0) : new Dimension(0, SIZE));
    }

    @Override protected JButton createDecreaseButton(int o) { return zeroButton(); }
    @Override protected JButton createIncreaseButton(int o) { return zeroButton(); }

    private static JButton zeroButton() {
        JButton b = new JButton();
        b.setPreferredSize(new Dimension(0, 0));
        b.setMinimumSize(new Dimension(0, 0));
        b.setMaximumSize(new Dimension(0, 0));
        return b;
    }

    @Override protected void paintTrack(Graphics g, JComponent c, Rectangle r) { }

    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle r) {
        if (r.isEmpty() || !scrollbar.isEnabled()) return;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(isDragging || isThumbRollover() ? Theme.SCROLL_THUMB_HOVER : thumbColor);
        boolean v = scrollbar.getOrientation() == JScrollBar.VERTICAL;
        int pad = 2;
        if (v) g2.fillRoundRect(r.x + pad, r.y + pad, r.width - pad * 2, r.height - pad * 2, 6, 6);
        else   g2.fillRoundRect(r.x + pad, r.y + pad, r.width - pad * 2, r.height - pad * 2, 6, 6);
        g2.dispose();
    }

    @Override
    protected Dimension getMinimumThumbSize() { return new Dimension(SIZE, 36); }
}
