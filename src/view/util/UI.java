package view.util;

import javax.swing.*;
import javax.swing.border.Border;
import javax.swing.border.EmptyBorder;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * UI
 * --
 * The SmartShip component kit: pill buttons, page headers, cards, info
 * banners, filter chips, search boxes, form fields and tables. Every screen
 * is built from these, so the whole app shares one modern look.
 */
public final class UI {

    private UI() {}

    // =====================================================================
    // Buttons
    // =====================================================================

    public enum Kind { PRIMARY, SECONDARY, DANGER, ON_DARK, LINK }

    public static JButton primaryButton(String text)   { return new FlatButton(text, Kind.PRIMARY); }
    public static JButton secondaryButton(String text) { return new FlatButton(text, Kind.SECONDARY); }
    public static JButton dangerButton(String text)    { return new FlatButton(text, Kind.DANGER); }
    /** Buttons in a page header (Refresh, etc.) – white outlined pills. */
    public static JButton headerButton(String text)    { return new FlatButton(text, Kind.SECONDARY); }
    /** Text-only link in the brand colour ("View all →"). */
    public static JButton linkButton(String text)      { return new FlatButton(text, Kind.LINK); }

    public static JButton primaryButton(String text, String icon)   { return withIcon(new FlatButton(text, Kind.PRIMARY), icon); }
    public static JButton secondaryButton(String text, String icon) { return withIcon(new FlatButton(text, Kind.SECONDARY), icon); }

    private static JButton withIcon(FlatButton b, String icon) {
        b.iconName = icon;
        return b;
    }

    /** Rounded "pill" button that paints itself, so it looks the same on every OS. */
    public static class FlatButton extends JButton {
        private final Kind kind;
        private boolean hover, pressed;
        String iconName;

        public FlatButton(String text, Kind kind) {
            super(text);
            this.kind = kind;
            setFont(Theme.bold(13));
            setFocusPainted(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(kind == Kind.LINK ? new EmptyBorder(4, 2, 4, 2) : new EmptyBorder(9, 20, 9, 20));
            addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e)  { hover = true;  repaint(); }
                @Override public void mouseExited(MouseEvent e)   { hover = false; pressed = false; repaint(); }
                @Override public void mousePressed(MouseEvent e)  { pressed = true;  repaint(); }
                @Override public void mouseReleased(MouseEvent e) { pressed = false; repaint(); }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            if (iconName != null) d.width += 24;
            return d;
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Theme.textHints(g2);

            Color fill, text, line = null;
            switch (kind) {
                case PRIMARY -> { fill = pressed ? Theme.PRIMARY_DARK.darker() : hover ? Theme.lighter(Theme.PRIMARY_DARK, 0.12) : Theme.PRIMARY_DARK; text = Theme.ON_PRIMARY; }
                case DANGER  -> { fill = hover ? Theme.DANGER.darker() : Theme.DANGER; text = Color.WHITE; }
                case LINK    -> { fill = null; text = hover ? Theme.PRIMARY : Theme.PRIMARY_DARK; }
                default      -> { fill = hover ? Theme.PRIMARY_LIGHT : Theme.CARD; text = Theme.isDark() ? Theme.PRIMARY : Theme.PRIMARY_DARK; line = Theme.BORDER; }
            }
            if (!isEnabled()) {
                fill = kind == Kind.LINK ? null : Theme.DISABLED_FILL;
                text = Theme.TEXT_FAINT;
                line = null;
            }

            int w = getWidth(), h = getHeight();
            if (fill != null) {
                g2.setColor(fill);
                Theme.fillRound(g2, 0, 0, w, h, h);
            }
            if (line != null) {
                g2.setColor(line);
                Theme.strokeRound(g2, 0, 0, w, h, h);
            }
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            int textW = fm.stringWidth(getText());
            int iconW = iconName == null ? 0 : 18 + (textW > 0 ? 8 : 0);
            int x = (w - textW - iconW) / 2;
            if (iconName != null) {
                Icons.get(iconName, 18, text).paintIcon(this, g2, x, (h - 18) / 2);
                x += iconW;
            }
            g2.setColor(text);
            g2.drawString(getText(), x, (h - fm.getHeight()) / 2 + fm.getAscent());
            if (kind == Kind.LINK && hover) g2.drawLine(x, h - 5, x + textW, h - 5);
            g2.dispose();
        }
    }

    // =====================================================================
    // Page structure
    // =====================================================================

    /**
     * Page title area: big title, grey subtitle, action buttons on the right.
     */
    public static JPanel header(String title, String subtitle, JComponent... right) {
        return header(null, title, subtitle, right);
    }

    /** Same, with a small upper-case line above the title ("YOUR CONVERSATIONS"). */
    public static JPanel header(String eyebrow, String title, String subtitle, JComponent... right) {
        JPanel bar = new JPanel(new BorderLayout(16, 0));
        bar.setOpaque(false);
        bar.setBorder(new EmptyBorder(0, 0, 18, 0));
        bar.putClientProperty("pageTitle", title);

        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        if (eyebrow != null) {
            JLabel e = new JLabel(eyebrow.toUpperCase());
            e.setFont(Theme.bold(12));
            e.setForeground(Theme.PRIMARY);
            text.add(e);
            text.add(Box.createVerticalStrut(4));
        }
        JLabel t = new JLabel(title);
        t.setFont(Theme.bold(28));
        t.setForeground(Theme.TEXT);
        text.add(t);
        if (subtitle != null && !subtitle.isBlank()) {
            JLabel s = new JLabel(subtitle);
            s.setFont(Theme.regular(14));
            s.setForeground(Theme.TEXT_MUTED);
            text.add(Box.createVerticalStrut(4));
            text.add(s);
        }
        bar.add(text, BorderLayout.WEST);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        for (JComponent c : right) {
            if (c instanceof AbstractButton b && b.getText() != null && b.getText().startsWith("←")) continue;
            buttons.add(c);
        }
        JPanel holder = new JPanel(new GridBagLayout());
        holder.setOpaque(false);
        holder.add(buttons);
        bar.add(holder, BorderLayout.EAST);
        return bar;
    }

    /** Standard page: header on top, content below, on the light background. */
    public static JPanel page(JComponent header, JComponent content) {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BACKGROUND);
        root.setBorder(new EmptyBorder(8, 30, 24, 30));
        root.putClientProperty("pageTitle", header.getClientProperty("pageTitle"));
        root.add(header, BorderLayout.NORTH);
        root.add(content, BorderLayout.CENTER);
        return root;
    }

    /** A page whose content is taller than the window (overview screens): it scrolls. */
    public static JComponent scrollingPage(JComponent header, JComponent content) {
        header.setOpaque(false);
        JPanel inner = new JPanel(new BorderLayout());
        inner.setBackground(Theme.BACKGROUND);
        inner.setBorder(new EmptyBorder(8, 30, 30, 30));
        inner.add(header, BorderLayout.NORTH);
        inner.add(content, BorderLayout.CENTER);

        // a Scrollable that matches the viewport width, so cards stretch instead of scrolling sideways
        JPanel track = new ScrollTrack(new BorderLayout());
        track.add(inner, BorderLayout.NORTH);
        track.setBackground(Theme.BACKGROUND);

        JScrollPane sp = new JScrollPane(track);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUnitIncrement(20);
        sp.getViewport().setBackground(Theme.BACKGROUND);
        sp.putClientProperty("pageTitle", header.getClientProperty("pageTitle"));
        return sp;
    }

    private static class ScrollTrack extends JPanel implements Scrollable {
        ScrollTrack(LayoutManager lm) { super(lm); }
        public Dimension getPreferredScrollableViewportSize() { return getPreferredSize(); }
        public int getScrollableUnitIncrement(Rectangle r, int o, int d) { return 20; }
        public int getScrollableBlockIncrement(Rectangle r, int o, int d) { return r.height; }
        public boolean getScrollableTracksViewportWidth() { return true; }
        public boolean getScrollableTracksViewportHeight() {
            return getParent() instanceof JViewport v && v.getHeight() > getPreferredSize().height;
        }
    }

    /** White rounded card. */
    public static JPanel card(LayoutManager layout) {
        RoundedPanel p = new RoundedPanel(18, Theme.CARD, Theme.BORDER);
        p.setLayout(layout);
        p.setBorder(new EmptyBorder(20, 24, 20, 24));
        return p;
    }

    /** Card with an icon + title row at the top ("Personal Information"). */
    public static JPanel sectionCard(String icon, String title, JComponent body) {
        JPanel card = card(new BorderLayout(0, 16));
        JLabel t = new JLabel(title);
        t.setFont(Theme.bold(17));
        t.setForeground(Theme.TEXT);
        JPanel head = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        head.setOpaque(false);
        if (icon != null) head.add(iconTile(icon, 34, true));
        head.add(t);
        card.add(head, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        return card;
    }

    public static class RoundedPanel extends JPanel {
        private final int radius;
        private Color fill;
        private final Color line;

        public RoundedPanel(int radius, Color fill, Color line) {
            this.radius = radius;
            this.fill = fill;
            this.line = line;
            setOpaque(false);
        }

        public void setFill(Color fill) { this.fill = fill; repaint(); }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(fill);
            Theme.fillRound(g2, 0, 0, getWidth(), getHeight(), radius);
            if (line != null) {
                g2.setColor(line);
                Theme.strokeRound(g2, 0, 0, getWidth(), getHeight(), radius);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    /** Small rounded square holding an icon (used on cards and table rows). */
    public static JComponent iconTile(String icon, int size, boolean filled) {
        RoundedPanel tile = new RoundedPanel(10, filled ? Theme.PRIMARY_DARK : Theme.PRIMARY_LIGHT, null);
        tile.setLayout(new GridBagLayout());
        tile.setPreferredSize(new Dimension(size, size));
        tile.setMinimumSize(new Dimension(size, size));
        tile.setMaximumSize(new Dimension(size, size));
        tile.add(new JLabel(Icons.get(icon, size * 11 / 20, filled ? Theme.ON_PRIMARY : Theme.isDark() ? Theme.PRIMARY : Theme.PRIMARY_DARK)));
        return tile;
    }

    /** Coloured info strip: "ⓘ You can pay online once…" */
    public static JComponent banner(String text) {
        RoundedPanel p = new RoundedPanel(12, Theme.INFO_BG, null);
        p.setLayout(new BorderLayout(12, 0));
        p.setBorder(new EmptyBorder(14, 18, 14, 18));
        p.add(new JLabel(Icons.get("info", 22, Theme.INFO)), BorderLayout.WEST);
        JLabel l = new JLabel("<html>" + text + "</html>");
        l.setFont(Theme.regular(14));
        l.setForeground(Theme.INFO);
        p.add(l, BorderLayout.CENTER);
        return p;
    }

    /** Centered icon + title + message, for "nothing here yet" areas. */
    public static JComponent emptyState(String icon, String title, String message) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        JPanel col = new JPanel();
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        JLabel i = new JLabel(Icons.get(icon, 44, Theme.ICON_MUTED));
        JLabel t = new JLabel(title);
        t.setFont(Theme.bold(17));
        t.setForeground(Theme.TEXT);
        JLabel m = new JLabel(message);
        m.setFont(Theme.regular(14));
        m.setForeground(Theme.TEXT_MUTED);
        for (JComponent c : new JComponent[]{i, t, m}) c.setAlignmentX(Component.CENTER_ALIGNMENT);
        col.add(i);
        col.add(Box.createVerticalStrut(12));
        col.add(t);
        col.add(Box.createVerticalStrut(6));
        col.add(m);
        p.add(col);
        return p;
    }

    /** Row of controls, left aligned, transparent. */
    public static JPanel row(JComponent... items) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        p.setOpaque(false);
        for (JComponent c : items) p.add(c);
        return p;
    }

    public static JPanel rowRight(JComponent... items) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        p.setOpaque(false);
        for (JComponent c : items) p.add(c);
        return p;
    }

    public static JLabel title(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.bold(18));
        l.setForeground(Theme.TEXT);
        return l;
    }

    public static JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.regular(13));
        l.setForeground(Theme.TEXT_MUTED);
        return l;
    }

    public static JLabel label(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.regular(14));
        l.setForeground(Theme.TEXT);
        return l;
    }

    /** Stat card: "Delivered" over a big number. */
    public static JPanel statTile(String title, JLabel value, String caption, Color accent) {
        JPanel tile = card(new BorderLayout(0, 6));
        tile.setBorder(new EmptyBorder(20, 24, 20, 24));
        JLabel t = new JLabel(title);
        t.setFont(Theme.regular(15));
        t.setForeground(Theme.TEXT_MUTED);
        value.setFont(Theme.bold(30));
        value.setForeground(accent == null ? Theme.PRIMARY_DARK : accent);
        tile.add(t, BorderLayout.NORTH);
        tile.add(value, BorderLayout.CENTER);
        if (caption != null) tile.add(muted(caption), BorderLayout.SOUTH);
        return tile;
    }

    public static JLabel statValue() { return new JLabel("0"); }

    /** Clickable card: icon, title, subtitle and an arrow ("Track a package →"). */
    public static JComponent actionCard(String icon, String title, String subtitle, Runnable action) {
        RoundedPanel card = new RoundedPanel(18, Theme.CARD, Theme.BORDER);
        card.setLayout(new BorderLayout(16, 0));
        card.setBorder(new EmptyBorder(18, 22, 18, 22));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        card.add(iconTile(icon, 42, false), BorderLayout.WEST);
        JPanel text = new JPanel(new GridLayout(2, 1, 0, 2));
        text.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(Theme.bold(15));
        t.setForeground(Theme.TEXT);
        text.add(t);
        text.add(muted(subtitle));
        card.add(text, BorderLayout.CENTER);
        card.add(new JLabel(Icons.get("arrow", 20, Theme.TEXT)), BorderLayout.EAST);
        card.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { card.setFill(Theme.HOVER); }
            @Override public void mouseExited(MouseEvent e)  { card.setFill(Theme.CARD); }
            @Override public void mouseClicked(MouseEvent e) { action.run(); }
        });
        return card;
    }

    /** The tinted greeting banner at the top of an overview page ("Hello, Shanaldo."). */
    public static JComponent hero(String title, String subtitle, JComponent... buttons) {
        RoundedPanel hero = new RoundedPanel(20, Theme.HERO, null);
        hero.setLayout(new BorderLayout());
        hero.setBorder(new EmptyBorder(28, 30, 28, 30));
        hero.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel text = new JPanel(new GridLayout(2, 1, 0, 6));
        text.setOpaque(false);
        JLabel t = new JLabel(title);
        t.setFont(Theme.bold(28));
        t.setForeground(Theme.TEXT);
        JLabel s = new JLabel(subtitle);
        s.setFont(Theme.regular(15));
        s.setForeground(Theme.TEXT_MUTED);
        text.add(t);
        text.add(s);
        hero.add(text, BorderLayout.CENTER);
        JPanel btns = new JPanel(new GridBagLayout());
        btns.setOpaque(false);
        btns.add(row(buttons));
        hero.add(btns, BorderLayout.EAST);
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, hero.getPreferredSize().height));
        return hero;
    }

    /** Equal-width cards in one row (stat tiles, action cards). */
    public static JPanel cardsRow(JComponent... items) {
        JPanel p = new JPanel(new GridLayout(1, items.length, 20, 0));
        p.setOpaque(false);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        for (JComponent c : items) p.add(c);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }

    /** Vertical stack with gaps, for long overview pages. */
    public static JPanel stack(int gap, JComponent... items) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        for (int i = 0; i < items.length; i++) {
            items[i].setAlignmentX(Component.LEFT_ALIGNMENT);
            p.add(items[i]);
            if (i < items.length - 1) p.add(Box.createVerticalStrut(gap));
        }
        return p;
    }

    /** A card with a title, an optional link on the right, and a small table that doesn't scroll. */
    public static JComponent tablePreview(String title, JButton link, JTable table) {
        JPanel card = card(new BorderLayout(0, 12));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(title(title), BorderLayout.WEST);
        if (link != null) head.add(link, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);
        table.setAutoCreateRowSorter(false);
        JPanel box = new JPanel(new BorderLayout());
        box.setOpaque(false);
        box.add(table.getTableHeader(), BorderLayout.NORTH);
        box.add(table, BorderLayout.CENTER);
        if (table.getRowCount() == 0) table.setPreferredSize(new Dimension(10, 190));
        card.add(box, BorderLayout.CENTER);
        return card;
    }

    /** Round avatar with initials ("SC"). */
    public static JComponent avatar(String name, int size) {
        String initials = initials(name);
        JComponent c = new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Theme.textHints(g2);
                g2.setColor(Theme.PRIMARY_DARK);
                g2.fillOval(0, 0, size - 1, size - 1);
                g2.setColor(Theme.ON_PRIMARY);
                g2.setFont(Theme.bold(Math.max(11, size * 2 / 5)));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(initials, (size - fm.stringWidth(initials)) / 2, (size - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        };
        c.setPreferredSize(new Dimension(size, size));
        c.setMinimumSize(new Dimension(size, size));
        return c;
    }

    public static String initials(String name) {
        if (name == null || name.isBlank()) return "?";
        String[] parts = name.trim().split("\\s+");
        String s = parts[0].substring(0, 1) + (parts.length > 1 ? parts[parts.length - 1].substring(0, 1) : "");
        return s.toUpperCase();
    }

    // =====================================================================
    // Filters
    // =====================================================================

    /**
     * Row of pill-shaped toggle chips ("Today | 7 Days | This Month | All Time").
     * Calls onChange with the chosen label. The first option starts selected unless
     * you call setSelected on the returned group.
     */
    public static Chips chips(String[] options, Consumer<String> onChange) {
        return new Chips(options, null, false, onChange);
    }

    /** Underlined tabs with icons ("All | Ready for pickup | Delivered"). */
    public static Chips filterTabs(String[] options, String[] icons, Consumer<String> onChange) {
        return new Chips(options, icons, true, onChange);
    }

    public static class Chips extends JPanel {
        private final List<JComponent> items = new ArrayList<>();
        private final String[] options;
        private final boolean underline;
        private String selected;

        Chips(String[] options, String[] icons, boolean underline, Consumer<String> onChange) {
            super(new FlowLayout(FlowLayout.LEFT, underline ? 4 : 8, 0));
            this.options = options;
            this.underline = underline;
            setOpaque(false);
            selected = options[0];
            for (int i = 0; i < options.length; i++) {
                String opt = options[i];
                String icon = icons == null ? null : icons[i];
                JComponent chip = new JComponent() {
                    { setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); setToolTipText(null); }
                    @Override public Dimension getPreferredSize() {
                        FontMetrics fm = getFontMetrics(Theme.bold(14));
                        return new Dimension(fm.stringWidth(labelFor(opt)) + (icon == null ? 0 : 26) + (underline ? 28 : 36),
                                underline ? 46 : 38);
                    }
                    @Override protected void paintComponent(Graphics g) {
                        boolean sel = opt.equals(selected);
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        Theme.textHints(g2);
                        int w = getWidth(), h = getHeight();
                        Color fg = sel ? Theme.PRIMARY_DARK : Theme.TEXT;
                        if (underline) {
                            if (sel) { g2.setColor(Theme.PRIMARY_DARK); g2.fillRect(0, h - 3, w, 3); }
                        } else {
                            g2.setColor(sel ? Theme.PRIMARY_LIGHT : Theme.CARD);
                            Theme.fillRound(g2, 0, 0, w, h, h);
                            g2.setColor(sel ? Theme.PRIMARY_LIGHT : Theme.BORDER);
                            Theme.strokeRound(g2, 0, 0, w, h, h);
                        }
                        g2.setFont(sel ? Theme.bold(14) : Theme.regular(14));
                        FontMetrics fm = g2.getFontMetrics();
                        String text = labelFor(opt);
                        int tw = fm.stringWidth(text) + (icon == null ? 0 : 26);
                        int x = (w - tw) / 2;
                        if (icon != null) {
                            Icons.get(icon, 18, fg).paintIcon(this, g2, x, (h - 18) / 2 - (underline ? 1 : 0));
                            x += 26;
                        }
                        g2.setColor(fg);
                        g2.drawString(text, x, (h - fm.getHeight()) / 2 + fm.getAscent() - (underline ? 1 : 0));
                        g2.dispose();
                    }
                };
                chip.addMouseListener(new MouseAdapter() {
                    @Override public void mouseClicked(MouseEvent e) {
                        selected = opt;
                        repaint();
                        onChange.accept(opt);
                    }
                });
                items.add(chip);
                add(chip);
            }
        }

        private final java.util.Map<String, String> labels = new java.util.HashMap<>();

        private String labelFor(String opt) { return labels.getOrDefault(opt, opt); }

        /** Change what a chip shows (e.g. "All (10)") without changing its value. */
        public void setLabel(String option, String label) {
            labels.put(option, label);
            revalidate();
            repaint();
        }

        public String getSelected() { return selected; }

        public void setSelected(String option) {
            for (String o : options) if (o.equals(option)) selected = option;
            repaint();
        }

        public boolean isUnderline() { return underline; }
    }

    /** Grey rounded search box with a magnifying-glass icon. Listen with getDocument(). */
    public static JTextField searchField(String placeholder) {
        JTextField f = new JTextField(24) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.FIELD_FILL);
                Theme.fillRound(g2, 0, 0, getWidth(), getHeight(), 12);
                g2.setColor(hasFocus() ? Theme.PRIMARY : Theme.BORDER);
                Theme.strokeRound(g2, 0, 0, getWidth(), getHeight(), 12);
                Icons.get("search", 18, Theme.TEXT_MUTED).paintIcon(this, g2, 14, (getHeight() - 18) / 2);
                g2.dispose();
                super.paintComponent(g);
                paintHint(this, g, placeholder, getText().isEmpty());
            }
        };
        f.setOpaque(false);
        f.setFont(Theme.regular(14));
        f.setForeground(Theme.TEXT);
        f.setCaretColor(Theme.PRIMARY);
        f.setBorder(new EmptyBorder(11, 42, 11, 14));
        f.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) { f.repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent e)   { f.repaint(); }
        });
        return f;
    }

    /** Runs the action whenever the text changes (live search). */
    public static void onChange(JTextField f, Runnable r) {
        f.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { r.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { r.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { r.run(); }
        });
    }

    // =====================================================================
    // Form fields
    // =====================================================================

    /** Rounded outline that turns green while the field has focus. */
    public static class FieldBorder extends javax.swing.border.AbstractBorder {
        @Override public void paintBorder(Component c, Graphics g, int x, int y, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            boolean focus = c.hasFocus() && !(c instanceof JTextField tf && !tf.isEditable());
            g2.setColor(focus ? Theme.PRIMARY : Theme.BORDER);
            Theme.strokeRound(g2, x, y, w, h, 12);
            if (focus) {
                g2.setColor(Theme.alpha(Theme.PRIMARY, 45));
                Theme.strokeRound(g2, x + 1, y + 1, w - 2, h - 2, 10);
            }
            g2.dispose();
        }
        @Override public Insets getBorderInsets(Component c) { return new Insets(11, 14, 11, 14); }
        @Override public Insets getBorderInsets(Component c, Insets i) {
            i.top = i.bottom = 11; i.left = i.right = 14; return i;
        }
    }

    /** Fills the rounded background behind a text field (the field itself is transparent). */
    private static void paintFieldBackground(JComponent c, Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        boolean readOnly = c instanceof javax.swing.text.JTextComponent t && (!t.isEditable() || !t.isEnabled());
        Color bg = c.getBackground();
        g2.setColor(readOnly && Theme.CARD.equals(bg) ? Theme.FIELD_FILL : bg);
        Theme.fillRound(g2, 0, 0, c.getWidth(), c.getHeight(), 12);
        g2.dispose();
    }

    /** Text field that shows grey hint text while empty. */
    public static JTextField field(String placeholder) {
        JTextField f = new JTextField(18) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                paintHint(this, g, placeholder, getText().isEmpty());
            }
        };
        styleField(f);
        return f;
    }

    public static JPasswordField passwordField(String placeholder) {
        JPasswordField f = new JPasswordField(18) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                paintHint(this, g, placeholder, getPassword().length == 0);
            }
        };
        styleField(f);
        return f;
    }

    private static void paintHint(JComponent c, Graphics g, String hint, boolean empty) {
        if (!empty || hint == null || c.hasFocus()) return;
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.textHints(g2);
        g2.setColor(Theme.TEXT_FAINT);
        g2.setFont(Theme.regular(14));
        Insets in = c.getInsets();
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(hint, in.left, (c.getHeight() - fm.getHeight()) / 2 + fm.getAscent());
        g2.dispose();
    }

    /**
     * Gives any text field the SmartShip look: rounded white box, roomy padding,
     * green outline on focus, light-grey fill when read-only.
     */
    public static void styleField(JTextField f) {
        if (f instanceof JPasswordField) {
            f.setUI(new javax.swing.plaf.basic.BasicPasswordFieldUI() {
                @Override protected void paintSafely(Graphics g) { paintFieldBackground(f, g); super.paintSafely(g); }
            });
        } else {
            f.setUI(new javax.swing.plaf.basic.BasicTextFieldUI() {
                @Override protected void paintSafely(Graphics g) { paintFieldBackground(f, g); super.paintSafely(g); }
            });
        }
        f.setOpaque(false);
        f.setBackground(Theme.CARD);
        f.setFont(Theme.regular(14));
        f.setForeground(Theme.TEXT);
        f.setBorder(new FieldBorder());
        f.setCaretColor(Theme.PRIMARY);
        f.setSelectionColor(Theme.alpha(Theme.PRIMARY, 70));
        f.setSelectedTextColor(Theme.TEXT);
        f.setDisabledTextColor(Theme.TEXT_MUTED);
        f.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override public void focusGained(java.awt.event.FocusEvent e) { f.repaint(); }
            @Override public void focusLost(java.awt.event.FocusEvent e)   { f.repaint(); }
        });
    }

    /** Dropdown. Its look comes from FlatComboBoxUI, which is installed for the whole app. */
    public static <T> JComboBox<T> combo(T[] items) {
        JComboBox<T> c = new JComboBox<>(items);
        c.setFont(Theme.regular(14));
        c.setBackground(Theme.CARD);
        return c;
    }

    /** Dropdown that starts empty and shows grey hint text ("Choose a branch") until something is picked. */
    public static <T> JComboBox<T> combo(T[] items, String placeholder) {
        JComboBox<T> c = combo(items);
        c.putClientProperty(FlatComboBoxUI.PLACEHOLDER, placeholder);
        c.setSelectedIndex(-1);
        return c;
    }

    /** Buttons in a toolbar are made as tall as the fields beside them. */
    private static void matchHeight(JComponent c) {
        if (c instanceof AbstractButton) {
            c.setPreferredSize(new Dimension(c.getPreferredSize().width, FlatComboBoxUI.HEIGHT));
        }
    }

    /**
     * A labelled filter control for toolbars: small grey caption above the box
     * ("STATUS" over the dropdown), so filter rows line up neatly with search boxes.
     */
    public static JComponent filter(String caption, JComponent control) {
        JPanel p = new JPanel(new BorderLayout(0, 5));
        p.setOpaque(false);
        JLabel l = new JLabel(caption.toUpperCase());
        l.setFont(Theme.bold(11));
        l.setForeground(Theme.TEXT_MUTED);
        p.add(l, BorderLayout.NORTH);
        p.add(control, BorderLayout.CENTER);
        return p;
    }

    /**
     * Toolbar above a table: filters and a search box on the left, aligned along
     * their bottom edge, with optional buttons on the right.
     */
    public static JPanel toolbar(JComponent[] left, JComponent... right) {
        JPanel bar = new JPanel(new BorderLayout(16, 0));
        bar.setOpaque(false);
        bar.setBorder(new EmptyBorder(0, 0, 14, 0));
        JPanel l = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        l.setOpaque(false);
        JPanel row = new JPanel(new GridBagLayout());
        row.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.anchor = GridBagConstraints.LAST_LINE_START;
        g.insets = new Insets(0, 0, 0, 12);
        for (JComponent c : left) { matchHeight(c); row.add(c, g); }
        l.add(row);
        bar.add(l, BorderLayout.CENTER);
        if (right.length > 0) {
            JPanel r = new JPanel(new GridBagLayout());
            r.setOpaque(false);
            GridBagConstraints rg = new GridBagConstraints();
            rg.anchor = GridBagConstraints.LAST_LINE_END;
            rg.insets = new Insets(0, 10, 0, 0);
            for (JComponent c : right) { matchHeight(c); r.add(c, rg); }
            bar.add(r, BorderLayout.EAST);
        }
        return bar;
    }

    public static JTextArea textArea(int rows) {
        JTextArea a = new JTextArea(rows, 30);
        a.setFont(Theme.regular(14));
        a.setBackground(Theme.CARD);
        a.setForeground(Theme.TEXT);
        a.setCaretColor(Theme.TEXT);
        a.setLineWrap(true);
        a.setWrapStyleWord(true);
        a.setBorder(new EmptyBorder(8, 10, 8, 10));
        return a;
    }

    /** Small grey label above a field ("First Name" over the box). */
    public static JPanel stacked(String label, JComponent field) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        JLabel l = new JLabel(label);
        l.setFont(Theme.regular(13));
        l.setForeground(Theme.TEXT_MUTED);
        p.add(l, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    /** Fields in a two-column grid, each with its label above. */
    public static JPanel grid2(JComponent... stackedFields) {
        JPanel p = new JPanel(new GridLayout(0, 2, 18, 14));
        p.setOpaque(false);
        for (JComponent c : stackedFields) p.add(c);
        return p;
    }

    /**
     * Two-column form builder: label on the left, field on the right.
     * Usage: Form f = new Form(); f.add("Name", nameField); ... panel.add(f.panel());
     */
    public static class Form {
        private final JPanel panel = new JPanel(new GridBagLayout());
        private int row = 0;

        public Form() { panel.setOpaque(false); }

        public Form add(String label, JComponent field) {
            GridBagConstraints l = new GridBagConstraints();
            l.gridx = 0; l.gridy = row; l.anchor = GridBagConstraints.WEST;
            l.insets = new Insets(7, 0, 7, 16);
            panel.add(UI.label(label), l);

            GridBagConstraints r = new GridBagConstraints();
            r.gridx = 1; r.gridy = row; r.fill = GridBagConstraints.HORIZONTAL; r.weightx = 1;
            r.insets = new Insets(7, 0, 7, 0);
            panel.add(field, r);
            row++;
            return this;
        }

        /** A full-width line (hint text, buttons…). */
        public Form addWide(JComponent c) {
            GridBagConstraints g = new GridBagConstraints();
            g.gridx = 0; g.gridy = row++; g.gridwidth = 2; g.anchor = GridBagConstraints.WEST;
            g.fill = GridBagConstraints.HORIZONTAL;
            g.insets = new Insets(4, 0, 4, 0);
            panel.add(c, g);
            return this;
        }

        public JPanel panel() { return panel; }
    }

    // =====================================================================
    // Tables
    // =====================================================================

    /**
     * A table cell shown as an icon tile + bold title + grey second line
     * (like the "Package" column on the packages page).
     */
    public record Cell(String icon, String title, String subtitle) {
        @Override public String toString() { return title + " " + (subtitle == null ? "" : subtitle); }
    }

    /** Two-line text cell (no icon), e.g. an amount in USD over JMD. */
    public static Cell twoLine(String title, String subtitle) { return new Cell(null, title, subtitle); }

    /** Read-only table model with the given column names. */
    public static DefaultTableModel model(String... columns) {
        return modelWithButton(-1, columns);
    }

    /**
     * Like {@link #model} but the given column can be clicked (for a {@link ButtonColumn}).
     * Number columns report Integer so that sorting puts 9 before 14.
     */
    public static DefaultTableModel modelWithButton(int buttonColumn, String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int r, int c) { return c == buttonColumn; }
            @Override public Class<?> getColumnClass(int c) {
                return getRowCount() > 0 && getValueAt(0, c) instanceof Integer ? Integer.class : Object.class;
            }
        };
    }

    /**
     * Styled table: roomy rows, coloured status pills, icon cells, and an empty state.
     * emptyMessage may be "icon|Title|Message" for a full empty state, or plain text.
     */
    public static JTable table(DefaultTableModel model, String emptyMessage) {
        JTable t = new JTable(model) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getRowCount() == 0 && emptyMessage != null) paintEmpty(this, g, emptyMessage);
            }
        };
        t.setRowHeight(58);
        t.setFont(Theme.regular(14));
        t.setForeground(Theme.TEXT);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setGridColor(Theme.BORDER);
        t.setBackground(Theme.CARD);
        t.setIntercellSpacing(new Dimension(0, 1));
        t.setSelectionBackground(Theme.SELECTION);
        t.setSelectionForeground(Theme.TEXT);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setFillsViewportHeight(true);
        t.setAutoCreateRowSorter(true);
        t.setDefaultRenderer(Object.class, new CellRenderer());
        t.setDefaultRenderer(Integer.class, new CellRenderer());

        JTableHeader th = t.getTableHeader();
        th.setReorderingAllowed(false);
        th.setPreferredSize(new Dimension(0, 44));
        th.setDefaultRenderer(new HeaderRenderer());
        return t;
    }

    private static void paintEmpty(JComponent c, Graphics g, String spec) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.textHints(g2);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        String[] parts = spec.split("\\|");
        int cx = c.getWidth() / 2;
        int y = Math.min(90, Math.max(30, c.getHeight() / 2 - 60));
        if (parts.length == 3) {
            Icons.get(parts[0], 44, Theme.ICON_MUTED).paintIcon(c, g2, cx - 22, y);
            g2.setFont(Theme.bold(17));
            g2.setColor(Theme.TEXT);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(parts[1], cx - fm.stringWidth(parts[1]) / 2, y + 74);
            g2.setFont(Theme.regular(14));
            g2.setColor(Theme.TEXT_MUTED);
            fm = g2.getFontMetrics();
            g2.drawString(parts[2], cx - fm.stringWidth(parts[2]) / 2, y + 100);
        } else {
            g2.setFont(Theme.regular(14));
            g2.setColor(Theme.TEXT_MUTED);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(spec, cx - fm.stringWidth(spec) / 2, y + 30);
        }
        g2.dispose();
    }

    /** Wraps a table (or anything) in a white rounded card with no extra border. */
    public static JScrollPane scroll(JComponent c) {
        JScrollPane s = new JScrollPane(c);
        s.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        s.getViewport().setBackground(Theme.CARD);
        s.getVerticalScrollBar().setUnitIncrement(16);
        return s;
    }

    /** A table inside a white rounded card (no inner border), like the web tables. */
    public static JComponent tableCard(JTable table) {
        JScrollPane s = new JScrollPane(table);
        s.setBorder(BorderFactory.createEmptyBorder());
        s.getViewport().setBackground(Theme.CARD);
        s.getVerticalScrollBar().setUnitIncrement(16);
        JPanel card = card(new BorderLayout());
        card.setBorder(new EmptyBorder(6, 6, 6, 6));
        card.add(s);
        return card;
    }

    /** Index into the table model for the selected row (respects sorting), or -1. */
    public static int selectedModelRow(JTable table) {
        int view = table.getSelectedRow();
        return view < 0 ? -1 : table.convertRowIndexToModel(view);
    }

    private static class HeaderRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
            JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, false, false, r, c);
            l.setFont(Theme.bold(13));
            l.setForeground(Theme.TEXT_MUTED);
            l.setBackground(Theme.ROW_ALT);
            l.setOpaque(true);
            l.setText(v == null ? "" : v.toString());
            l.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                    new EmptyBorder(0, 16, 0, 12)));
            return l;
        }
    }

    /** Paints status pills, icon+two-line cells, and plain text. */
    private static class CellRenderer extends DefaultTableCellRenderer {
        private String badge;
        private Cell cell;

        @Override
        public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
            super.getTableCellRendererComponent(t, v, sel, false, r, c);
            setBorder(new EmptyBorder(0, 16, 0, 12));
            setFont(Theme.regular(14));
            if (!sel) setBackground(Theme.CARD);
            setForeground(Theme.TEXT);
            String col = t.getColumnName(c);
            cell = v instanceof Cell x ? x : null;
            badge = (cell == null && col != null && col.toLowerCase().contains("status") && v != null && !v.toString().isBlank())
                    ? v.toString() : null;
            if (badge != null || cell != null) setText("");
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (badge == null && cell == null) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Theme.textHints(g2);
            if (badge != null) {
                g2.setFont(Theme.bold(13));
                FontMetrics fm = g2.getFontMetrics();
                int w = fm.stringWidth(badge) + 24, h = 28;
                int x = 16, y = (getHeight() - h) / 2;
                Color base = Theme.statusColor(badge);
                g2.setColor(Theme.alpha(base, Theme.isDark() ? 45 : 30));
                Theme.fillRound(g2, x, y, w, h, 8);
                g2.setColor(base);
                g2.drawString(badge, x + 12, y + (h - fm.getHeight()) / 2 + fm.getAscent());
            } else {
                int x = 16;
                if (cell.icon() != null) {
                    int s = 40, y = (getHeight() - s) / 2;
                    g2.setColor(Theme.PRIMARY_LIGHT);
                    Theme.fillRound(g2, x, y, s, s, 10);
                    Icons.get(cell.icon(), 20, Theme.isDark() ? Theme.PRIMARY : Theme.PRIMARY_DARK).paintIcon(this, g2, x + 10, y + 10);
                    x += s + 14;
                }
                boolean two = cell.subtitle() != null && !cell.subtitle().isBlank();
                g2.setFont(Theme.bold(14));
                FontMetrics fm = g2.getFontMetrics();
                int top = two ? getHeight() / 2 - 3 : (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                g2.setColor(cell.icon() != null ? (Theme.isDark() ? Theme.PRIMARY : Theme.PRIMARY_DARK) : Theme.TEXT);
                g2.drawString(cell.title(), x, top);
                if (two) {
                    g2.setFont(Theme.regular(13));
                    g2.setColor(Theme.TEXT_MUTED);
                    g2.drawString(cell.subtitle(), x, getHeight() / 2 + 16);
                }
            }
            g2.dispose();
        }
    }

    // =====================================================================
    // Tabs
    // =====================================================================

    /** Flat tabs with a green underline on the selected tab (same look on every OS). */
    public static JTabbedPane tabs() {
        JTabbedPane tp = new JTabbedPane();
        tp.setFont(Theme.bold(14));
        tp.setOpaque(false);
        tp.setUI(new javax.swing.plaf.basic.BasicTabbedPaneUI() {
            @Override protected void installDefaults() {
                super.installDefaults();
                tabInsets = new Insets(10, 16, 12, 16);
                selectedTabPadInsets = new Insets(0, 0, 0, 0);
                contentBorderInsets = new Insets(1, 0, 0, 0);
                tabAreaInsets = new Insets(0, 0, 0, 0);
            }
            @Override protected void paintTabBackground(Graphics g, int place, int i, int x, int y, int w, int h, boolean sel) {}
            @Override protected void paintTabBorder(Graphics g, int place, int i, int x, int y, int w, int h, boolean sel) {
                if (sel) {
                    g.setColor(Theme.PRIMARY_DARK);
                    g.fillRect(x + 4, y + h - 3, w - 8, 3);
                }
            }
            @Override protected void paintFocusIndicator(Graphics g, int place, Rectangle[] r, int i, Rectangle ir, Rectangle tr, boolean sel) {}
            @Override protected void paintContentBorder(Graphics g, int place, int selected) {
                g.setColor(Theme.BORDER);
                int y = calculateTabAreaHeight(place, runCount, maxTabHeight);
                g.fillRect(0, y, tabPane.getWidth(), 1);
            }
            @Override protected void paintText(Graphics g, int place, Font font, FontMetrics fm, int i, String title,
                                               Rectangle textRect, boolean sel) {
                Graphics2D g2 = (Graphics2D) g;
                Theme.textHints(g2);
                g2.setFont(font);
                g2.setColor(!tabPane.isEnabledAt(i) ? Theme.TEXT_FAINT : sel ? (Theme.isDark() ? Theme.PRIMARY : Theme.PRIMARY_DARK) : Theme.TEXT);
                g2.drawString(title, textRect.x, textRect.y + fm.getAscent());
            }
        });
        return tp;
    }

    /** Three-line "menu" icon. */
    public static Icon menuIcon() {
        return Icons.get("list", 18, Theme.PRIMARY_DARK);
    }

    // =====================================================================
    // Dialogs
    // =====================================================================

    public static void info(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "SmartShip", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void warn(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Check your input", JOptionPane.WARNING_MESSAGE);
    }

    public static void error(Component parent, String message) {
        JOptionPane.showMessageDialog(parent, message, "Something went wrong", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component parent, String message) {
        return JOptionPane.showConfirmDialog(parent, message, "Please confirm",
                JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    /** Shows a form in an OK/Cancel dialog; returns true on OK. */
    public static boolean formDialog(Component parent, String title, JComponent form) {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBorder(new EmptyBorder(6, 4, 6, 4));
        wrap.add(form);
        return JOptionPane.showConfirmDialog(parent, wrap, title,
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }
}
