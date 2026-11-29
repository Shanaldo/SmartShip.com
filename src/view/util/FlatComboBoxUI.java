package view.util;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.UIResource;
import javax.swing.plaf.basic.BasicComboBoxUI;
import javax.swing.plaf.basic.BasicComboPopup;
import javax.swing.plaf.basic.ComboPopup;
import java.awt.*;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * FlatComboBoxUI
 * --------------
 * Draws every dropdown in SmartShip as a white rounded box with a chevron,
 * the same height and border as the text fields, instead of the grey
 * Windows dropdown. It is installed for the whole app in
 * SmartShipMainFrame.applyLookAndFeel(), so no panel has to do anything.
 *
 * Optional: combo.putClientProperty(FlatComboBoxUI.PLACEHOLDER, "Choose a branch")
 * shows grey hint text while nothing is selected.
 */
public class FlatComboBoxUI extends BasicComboBoxUI {

    public static final String PLACEHOLDER = "smartship.placeholder";
    public static final int HEIGHT = 42;
    private static final int RADIUS = 12;

    private boolean hover;

    public static ComponentUI createUI(JComponent c) { return new FlatComboBoxUI(); }

    @Override
    public void installUI(JComponent c) {
        super.installUI(c);
        squareButton = false;
        comboBox.setOpaque(false);
        comboBox.setBorder(new EmptyBorder(0, 14, 0, 6));
        comboBox.setFont(Theme.regular(14));
        comboBox.setForeground(Theme.TEXT);
        comboBox.setBackground(Theme.CARD);
        comboBox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        comboBox.setMaximumRowCount(10);
        MouseAdapter m = new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hover = true;  comboBox.repaint(); }
            @Override public void mouseExited(MouseEvent e)  { hover = false; comboBox.repaint(); }
        };
        comboBox.addMouseListener(m);
        if (arrowButton != null) arrowButton.addMouseListener(m);
        comboBox.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) { comboBox.repaint(); }
            @Override public void focusLost(FocusEvent e)   { comboBox.repaint(); }
        });
    }

    // ---- the chevron on the right ----
    @Override
    protected JButton createArrowButton() {
        JButton b = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Icons.get("down", 16, comboBox.isEnabled() ? Theme.TEXT_MUTED : Theme.TEXT_FAINT)
                        .paintIcon(this, g, (getWidth() - 16) / 2, (getHeight() - 16) / 2);
            }
        };
        b.setName("ComboBox.arrowButton");
        b.setBorder(BorderFactory.createEmptyBorder());
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setFocusable(false);
        b.setOpaque(false);
        b.setPreferredSize(new Dimension(34, 34));
        return b;
    }

    // ---- the box itself ----
    @Override
    public void paint(Graphics g, JComponent c) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        int w = c.getWidth(), h = c.getHeight();
        g2.setColor(comboBox.isEnabled() ? comboBox.getBackground() : Theme.FIELD_FILL);
        Theme.fillRound(g2, 0, 0, w, h, RADIUS);
        boolean active = comboBox.hasFocus() || isPopupVisible(comboBox);
        g2.setColor(active ? Theme.PRIMARY : hover && comboBox.isEnabled() ? Theme.BORDER_STRONG : Theme.BORDER);
        Theme.strokeRound(g2, 0, 0, w, h, RADIUS);
        if (active) {   // soft focus ring, like a web form
            g2.setColor(Theme.alpha(Theme.PRIMARY, 45));
            Theme.strokeRound(g2, 1, 1, w - 2, h - 2, RADIUS - 2);
        }
        g2.dispose();
        paintCurrentValue(g, rectangleForCurrentValue(), false);
    }

    @Override
    public void paintCurrentValue(Graphics g, Rectangle bounds, boolean hasFocus) {
        Object value = comboBox.getSelectedItem();
        ListCellRenderer<Object> r = comboBox.getRenderer();
        Component comp = r.getListCellRendererComponent(listBox, value, -1, false, false);
        comp.setFont(comboBox.getFont());
        if (comp instanceof JComponent jc) jc.setOpaque(false);
        if (comp instanceof JLabel l) l.setBorder(BorderFactory.createEmptyBorder());
        Object hint = comboBox.getClientProperty(PLACEHOLDER);
        if (value == null && hint != null && comp instanceof JLabel l) {
            l.setText(hint.toString());
            comp.setForeground(Theme.TEXT_FAINT);
        } else {
            comp.setForeground(comboBox.isEnabled() ? comboBox.getForeground() : Theme.TEXT_MUTED);
        }
        currentValuePane.paintComponent(g, comp, comboBox, bounds.x, bounds.y, bounds.width, bounds.height,
                comp instanceof JPanel);
    }

    @Override
    public void paintCurrentValueBackground(Graphics g, Rectangle bounds, boolean hasFocus) { }

    @Override
    public Dimension getPreferredSize(JComponent c) {
        Dimension d = super.getPreferredSize(c);
        d.height = Math.max(d.height, HEIGHT);
        d.width += 10;
        return d;
    }

    @Override
    public Dimension getMinimumSize(JComponent c) {
        Dimension d = super.getMinimumSize(c);
        d.height = Math.max(d.height, HEIGHT);
        return d;
    }

    // ---- the list that drops down ----
    @Override
    protected ListCellRenderer<Object> createRenderer() { return new Renderer(); }

    @Override
    protected ComboPopup createPopup() {
        BasicComboPopup p = new BasicComboPopup(comboBox) {
            @Override protected void configurePopup() {
                super.configurePopup();
                setBorder(new LineBorder(Theme.BORDER, 1));
                setBackground(Theme.CARD);
            }
            @Override protected void configureList() {
                super.configureList();
                list.setBackground(Theme.CARD);
                list.setForeground(Theme.TEXT);
                list.setSelectionBackground(Theme.SELECTION);
                list.setSelectionForeground(Theme.TEXT);
                list.setFixedCellHeight(36);
            }
        };
        return p;
    }

    /** List rows with roomy padding and a light-green highlight. */
    private static class Renderer extends DefaultListCellRenderer implements UIResource {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean sel, boolean focus) {
            super.getListCellRendererComponent(list, value, index, sel, false);
            setBorder(new EmptyBorder(0, 12, 0, 12));
            setFont(Theme.regular(14));
            setBackground(sel ? Theme.SELECTION : Theme.CARD);
            setForeground(Theme.TEXT);
            if (value == null) setText(" ");
            return this;
        }
    }
}
