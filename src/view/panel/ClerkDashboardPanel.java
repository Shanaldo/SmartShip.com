package view.panel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import controller.*;
import model.*;
import view.SmartShipMainFrame;

public class ClerkDashboardPanel extends JPanel {

    // === Theme (matches customer) ===
    private static final Color PRIMARY       = new Color(14, 107, 74);
    private static final Color SIDEBAR_BG    = new Color(23, 56, 58);
    private static final Color MAIN_BG       = new Color(245, 248, 250);
    private static final Color CARD_GRAD_END = new Color(0xF3F6F8);

    // === Layout constants ===
    private static final int SIDEBAR_W = 260;
    private static final int GUTTER = 20;
    private static final int GRID_GAP = 18;
    private static final int ITEM_GAP = 14;
    private static final int BTN_HEIGHT = 46;
    private static final int LOGOUT_H = 56;

    private static final Dimension CARD_MIN_SIZE = new Dimension(340, 220);

    // === Fields ===
    private final SmartShipMainFrame mainFrame;
    private final Clerk clerk;
    private final UserController userController;
    private final ShipmentController shipmentController;
    private final PaymentController paymentController;
    private final DriverController driverController;   // <-- NEW

    // Sidebar toggle
    private JPanel sidebarWrapper;
    private JPanel actualSidebar;
    private Timer sidebarTimer;

    public ClerkDashboardPanel(SmartShipMainFrame mainFrame, Clerk clerk) {
        this(
                mainFrame,
                clerk,
                mainFrame.getShipmentController(),
                mainFrame.getPaymentController(),
                mainFrame.getDriverController()          // <-- NEW
        );
    }

    public ClerkDashboardPanel(SmartShipMainFrame mainFrame,
                               Clerk clerk,
                               ShipmentController shipmentController,
                               PaymentController paymentController,
                               DriverController driverController) {   // <-- NEW PARAM
        this.mainFrame = mainFrame;
        this.clerk = clerk;
        this.userController = mainFrame.getUserController();
        this.shipmentController = shipmentController;
        this.paymentController = paymentController;
        this.driverController = driverController;       // <-- ASSIGN

        setLayout(new BorderLayout());
        setBackground(MAIN_BG);

        sidebarWrapper = buildSidebar();
        add(sidebarWrapper, BorderLayout.WEST);
        add(buildContentPanel(), BorderLayout.CENTER);
    }

    // ---------------- Sidebar ----------------
    private JPanel buildSidebar() {
        actualSidebar = new JPanel(new BorderLayout());
        actualSidebar.setPreferredSize(new Dimension(SIDEBAR_W, getHeight()));
        actualSidebar.setBackground(SIDEBAR_BG);
        actualSidebar.setBorder(new EmptyBorder(GUTTER, GUTTER, GUTTER, GUTTER));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(4, 4, 14, 4));
        JLabel brand = new JLabel(
                "<html><div style='text-align:center;'>"
              + "<span style='color:white;font-weight:bold;font-size:20pt;'>SmartShip</span><br>"
              + "<span style='color:#CFE6E6;font-size:18pt;'>Clerk</span>"
              + "</div></html>",
                SwingConstants.CENTER);
        header.add(brand, BorderLayout.CENTER);
        actualSidebar.add(header, BorderLayout.NORTH);

        // Nav list inside scroller
        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setBorder(new EmptyBorder(6, 8, 6, 8));

        nav.add(sidebarButton("Dashboard", e -> {}));
        nav.add(Box.createVerticalStrut(ITEM_GAP));

        // Updated: navigates to ClerkManageShipmentPanel
        nav.add(sidebarButton("Manage Shipments",
                e -> mainFrame.switchPanel(new ClerkManageShipmentPanel(mainFrame, clerk, shipmentController))));
        nav.add(Box.createVerticalStrut(ITEM_GAP));
        nav.add(sidebarButton("Payments",
                e -> mainFrame.switchPanel(new ClerkManagePaymentPanel(mainFrame, clerk, shipmentController))));
        nav.add(Box.createVerticalStrut(ITEM_GAP));
        nav.add(sidebarButton("Invoices",
                e -> mainFrame.switchPanel(new ClerkInvoicePanel(mainFrame, clerk, shipmentController, paymentController))));
        nav.add(Box.createVerticalStrut(ITEM_GAP));
        nav.add(sidebarButton("Customers", e -> msg("Customer Accounts coming soon!")));
        nav.add(Box.createVerticalStrut(ITEM_GAP));
        nav.add(sidebarButton("Support", e -> msg("Support portal coming soon!")));
        nav.add(Box.createVerticalGlue());

        JScrollPane scroller = new JScrollPane(nav,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroller.setBorder(null);
        scroller.setOpaque(false);
        scroller.getViewport().setOpaque(false);
        scroller.getVerticalScrollBar().setUnitIncrement(16);
        actualSidebar.add(scroller, BorderLayout.CENTER);

        // Logout
        JButton logout = sidebarButton("Logout", e -> doLogout());
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, BTN_HEIGHT));

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.setBorder(new EmptyBorder(14, 8, 8, 8));
        bottom.add(Box.createVerticalStrut(4));
        bottom.add(logout);
        actualSidebar.add(bottom, BorderLayout.SOUTH);

        // Wrapper + toggle
        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setBackground(MAIN_BG);
        wrapper.add(actualSidebar, BorderLayout.WEST);

        JButton toggle = new JButton("\u2630");
        toggle.setFocusPainted(false);
        toggle.setPreferredSize(new Dimension(44, 44));
        toggle.setFont(new Font("Segoe UI Symbol", Font.BOLD, 22));
        toggle.setBackground(new Color(255, 255, 255, 220));
        toggle.setForeground(SIDEBAR_BG);
        toggle.setBorder(BorderFactory.createCompoundBorder(
                new EmptyBorder(4, 4, 4, 4),
                BorderFactory.createLineBorder(new Color(200, 200, 200), 1, true)
        ));
        toggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        toggle.addActionListener(e -> toggleSidebar());

        JPanel toggleHolder = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        toggleHolder.setOpaque(false);
        toggleHolder.add(toggle);
        wrapper.add(toggleHolder, BorderLayout.NORTH);

        return wrapper;
    }

    // ---------------- Main Dashboard Cards ----------------
    private JPanel buildContentPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(MAIN_BG);

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(18, 18, 12, 18));

        String name = (clerk != null && clerk.getName() != null) ? clerk.getName() : "System Clerk";
        JLabel title = new JLabel("Welcome, " + name + "!");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setForeground(PRIMARY);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        header.add(title, BorderLayout.CENTER);

        panel.add(header, BorderLayout.NORTH);

        // Cards grid
        JPanel gridWrap = new JPanel(new BorderLayout());
        gridWrap.setOpaque(false);
        gridWrap.setBorder(new EmptyBorder(12, 18, 18, 18));

        JPanel cards = new JPanel(new GridLayout(2, 3, GRID_GAP, GRID_GAP));
        cards.setOpaque(false);

        // Updated cards: now Track Shipment navigates to real panel
        cards.add(featureCard("Manage Shipments",
                e -> mainFrame.switchPanel(new ClerkManageShipmentPanel(mainFrame, clerk, shipmentController))));
        cards.add(featureCard("Manage Payments",
                e -> mainFrame.switchPanel(new ClerkManagePaymentPanel(mainFrame, clerk, shipmentController))));
        cards.add(featureCard("View Invoices",
                e -> mainFrame.switchPanel(new ClerkInvoicePanel(mainFrame, clerk, shipmentController, paymentController))));

        // Track Shipment wired to ClerkTrackShipmentPanel
        cards.add(featureCard("Track Shipment",
                e -> mainFrame.switchPanel(
                        new ClerkTrackShipmentPanel(mainFrame, clerk, shipmentController, driverController)
                )));

        cards.add(featureCard("Customer Accounts", e -> msg("Customer Accounts coming soon!")));
        cards.add(featureCard("Contact Support", e -> msg("Support portal coming soon!")));

        gridWrap.add(cards, BorderLayout.CENTER);
        panel.add(gridWrap, BorderLayout.CENTER);

        // Footer
        JLabel footer = new JLabel("© 2025 SmartShip Jamaica", SwingConstants.CENTER);
        footer.setBorder(new EmptyBorder(12, 0, 12, 0));
        panel.add(footer, BorderLayout.SOUTH);

        return panel;
    }

    // ---------------- Helper UI methods ----------------
    private JButton sidebarButton(String text, ActionListener action) {
        JButton btn = new JButton(text);
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, BTN_HEIGHT));
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 16));

        Color normalBg = new Color(255, 255, 255, 36);
        Color hoverBg = new Color(255, 255, 255, 84);
        btn.setForeground(Color.WHITE);
        btn.setBackground(normalBg);
        btn.addActionListener(action);

        btn.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(btn.getBackground());
                g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 14, 14);
                g2.setColor(btn.getForeground());
                FontMetrics fm = g2.getFontMetrics();
                int x = (c.getWidth() - fm.stringWidth(btn.getText())) / 2;
                int y = (c.getHeight() + fm.getAscent()) / 2 - 2;
                g2.drawString(btn.getText(), x, y);
                g2.dispose();
            }
        });

        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { btn.setBackground(hoverBg); btn.repaint(); }
            @Override public void mouseExited(MouseEvent e) { btn.setBackground(normalBg); btn.repaint(); }
        });
        return btn;
    }

    private JPanel featureCard(String title, ActionListener action) {
        JPanel card = new RoundedPanel(16, new Color(255, 255, 255, 230));
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(22, 22, 22, 22));
        card.setPreferredSize(CARD_MIN_SIZE);
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel label = new JLabel("<html><center>" + title + "</center></html>", JLabel.CENTER);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        label.setForeground(new Color(0x333333));
        card.add(label, BorderLayout.CENTER);

        card.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { card.setBackground(new Color(0xEFF8F0)); card.repaint(); }
            @Override public void mouseExited(MouseEvent e) { card.setBackground(new Color(255, 255, 255, 230)); card.repaint(); }
            @Override public void mouseClicked(MouseEvent e) { action.actionPerformed(new ActionEvent(card, ActionEvent.ACTION_PERFORMED, title)); }
        });
        return card;
    }

    private void doLogout() {
        if (JOptionPane.showConfirmDialog(this, "Log out?", "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            mainFrame.switchPanel(new LoginPanel(
                    mainFrame,
                    mainFrame.getUserController(),
                    mainFrame.getCustomerController()));
        }
    }

    private void msg(String text) { JOptionPane.showMessageDialog(this, text); }

    private void toggleSidebar() {
        if (sidebarTimer != null && sidebarTimer.isRunning()) return;

        final int start = actualSidebar.isVisible() ? actualSidebar.getWidth() : 0;
        final int end = actualSidebar.isVisible() ? 0 : SIDEBAR_W;
        final int step = (end > start) ? 22 : -22;

        if (!actualSidebar.isVisible()) actualSidebar.setVisible(true);

        sidebarTimer = new Timer(12, null);
        sidebarTimer.addActionListener(new ActionListener() {
            int w = start;
            @Override public void actionPerformed(ActionEvent e) {
                w += step;
                boolean done = (step > 0 && w >= end) || (step < 0 && w <= end);
                if (done) {
                    w = end;
                    sidebarTimer.stop();
                    if (w == 0) actualSidebar.setVisible(false);
                }
                actualSidebar.setPreferredSize(new Dimension(Math.max(0, w), getHeight()));
                sidebarWrapper.revalidate();
                sidebarWrapper.repaint();
            }
        });
        sidebarTimer.start();
    }

    // Rounded panel utility
    private static class RoundedPanel extends JPanel {
        private final int radius; private final Color bg;
        RoundedPanel(int radius, Color bg) { this.radius = radius; this.bg = bg; setOpaque(false); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(new Color(0, 0, 0, 15));
            g2.fillRoundRect(4, 4, w - 8, h - 8, radius, radius);
            g2.setPaint(new GradientPaint(0, 0, bg, 0, h, CARD_GRAD_END));
            g2.fillRoundRect(0, 0, w - 8, h - 8, radius, radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
