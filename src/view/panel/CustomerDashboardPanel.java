package view.panel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.*;
import controller.*;
import model.*;
import view.SmartShipMainFrame;

public class CustomerDashboardPanel extends JPanel {

    private final SmartShipMainFrame mainFrame;
    private final Customer customer;
    private final UserController userController;
    private final CustomerController customerController;
    private final ShipmentController shipmentController;
    private final PaymentController paymentController;

    // Sidebar and UI elements
    private JPanel sidebarWrapper;
    private JPanel actualSidebar;
    private Timer sidebarTimer;

    // Colors
    private static final Color PRIMARY = new Color(14, 107, 74);
    private static final Color SIDEBAR_BG = new Color(23, 56, 58);
    private static final Color MAIN_BG = new Color(245, 248, 250);
    private static final Color CARD_GRAD_END = new Color(0xF3F6F8);

    // Layout constants (matching Clerk)
    private static final int SIDEBAR_W = 260;
    private static final int GUTTER = 20;
    private static final int GRID_GAP = 18;
    private static final int ITEM_GAP = 14;
    private static final int BTN_HEIGHT = 46;

    public CustomerDashboardPanel(SmartShipMainFrame mainFrame, Customer customer) {
        this(mainFrame, customer, mainFrame.getUserController(),
             mainFrame.getCustomerController(),
             mainFrame.getShipmentController(),
             mainFrame.getPaymentController());
    }

    public CustomerDashboardPanel(SmartShipMainFrame mainFrame,
                                  Customer customer,
                                  UserController userController,
                                  CustomerController customerController,
                                  ShipmentController shipmentController,
                                  PaymentController paymentController) {
        this.mainFrame = mainFrame;
        this.customer = customer;
        this.userController = userController;
        this.customerController = customerController;
        this.shipmentController = shipmentController;
        this.paymentController = paymentController;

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
          + "<span style='color:white;font-weight:bold;font-size:20pt;'>SmartShip</span>"
          + "</div></html>",
          SwingConstants.CENTER
        );
        header.add(brand, BorderLayout.CENTER);
        actualSidebar.add(header, BorderLayout.NORTH);

        // Nav buttons (scrollable)
        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setBorder(new EmptyBorder(6, 8, 6, 8));

        nav.add(sidebarButton("Dashboard", e -> goToDashboard()));
        nav.add(Box.createVerticalStrut(ITEM_GAP));
        nav.add(sidebarButton("Create Shipment", e -> goToCreateShipment()));
        nav.add(Box.createVerticalStrut(ITEM_GAP));
        nav.add(sidebarButton("Shipments", e -> goToShipments()));
        nav.add(Box.createVerticalStrut(ITEM_GAP));
        // ▼ Renamed to Payment History (still opens the same panel)
        nav.add(sidebarButton("Payment History", e -> goToPayments()));
        nav.add(Box.createVerticalStrut(ITEM_GAP));
        nav.add(sidebarButton("Invoices", e -> goToInvoices()));
        nav.add(Box.createVerticalStrut(ITEM_GAP));
        nav.add(sidebarButton("Profile", e -> goToProfile()));
        nav.add(Box.createVerticalStrut(ITEM_GAP));
        nav.add(sidebarButton("Support", e -> goToSupport()));
        nav.add(Box.createVerticalGlue());

        JScrollPane scroller = new JScrollPane(nav,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroller.setBorder(null);
        scroller.setOpaque(false);
        scroller.getViewport().setOpaque(false);
        scroller.getVerticalScrollBar().setUnitIncrement(16);
        actualSidebar.add(scroller, BorderLayout.CENTER);

        // Logout button (same style as sidebar)
        JButton logout = sidebarButton("Logout", e -> doLogout());
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, BTN_HEIGHT));
        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.setBorder(new EmptyBorder(14, 8, 8, 8));
        bottom.add(Box.createVerticalStrut(4));
        bottom.add(logout);
        actualSidebar.add(bottom, BorderLayout.SOUTH);

        // Wrapper + floating toggle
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
        Color hoverBg  = new Color(255, 255, 255, 84);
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
            @Override public void mouseEntered(MouseEvent e) { btn.setBackground(hoverBg);  btn.repaint(); }
            @Override public void mouseExited (MouseEvent e) { btn.setBackground(normalBg); btn.repaint(); }
        });
        return btn;
    }

    private void toggleSidebar() {
        if (sidebarTimer != null && sidebarTimer.isRunning()) return;

        final int start = actualSidebar.isVisible() ? actualSidebar.getWidth() : 0;
        final int end   = actualSidebar.isVisible() ? 0 : SIDEBAR_W;
        final int step  = (end > start) ? 22 : -22;

        if (!actualSidebar.isVisible()) actualSidebar.setVisible(true);

        sidebarTimer = new Timer(12, null);
        sidebarTimer.addActionListener(new ActionListener() {
            int w = start;
            @Override public void actionPerformed(ActionEvent e) {
                w += step;
                boolean done = (step > 0 && w >= end) || (step < 0 && w <= end);
                if (done) { w = end; sidebarTimer.stop(); if (w == 0) actualSidebar.setVisible(false); }
                actualSidebar.setPreferredSize(new Dimension(Math.max(0, w), getHeight()));
                sidebarWrapper.revalidate();
                sidebarWrapper.repaint();
            }
        });
        sidebarTimer.start();
    }

    // ---------------- Content ----------------
    private JPanel buildContentPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(MAIN_BG);

        // ===== HEADER (centered title) =====
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(18, 18, 12, 18));

        JLabel title = new JLabel("Welcome, " + customer.getUsername() + "!");
        title.setFont(new Font("Segoe UI", Font.BOLD, 26));
        title.setForeground(PRIMARY);
        title.setHorizontalAlignment(SwingConstants.CENTER);
        header.add(title, BorderLayout.CENTER);

        panel.add(header, BorderLayout.NORTH);

        // ===== MAIN GRID =====
        JPanel gridWrap = new JPanel(new BorderLayout());
        gridWrap.setOpaque(false);
        gridWrap.setBorder(new EmptyBorder(12, 18, 18, 18));

        JPanel cards = new JPanel(new GridLayout(2, 3, GRID_GAP, GRID_GAP));
        cards.setOpaque(false);
        cards.add(featureCard("Create Shipment", e -> goToCreateShipment()));
        cards.add(featureCard("View My Shipments", e -> goToShipments()));
        cards.add(featureCard("View Invoices", e -> goToInvoices()));
        // ▼ Renamed card
        cards.add(featureCard("Payment History", e -> goToPayments()));
        cards.add(featureCard("Manage Credit", e -> goToManageCredit()));
        cards.add(featureCard("Contact Support", e -> goToSupport()));

        gridWrap.add(cards, BorderLayout.CENTER);
        panel.add(gridWrap, BorderLayout.CENTER);

        // ===== FOOTER =====
        JLabel footer = new JLabel("© 2025 SmartShip Jamaica", JLabel.CENTER);
        footer.setBorder(new EmptyBorder(12, 0, 12, 0));
        panel.add(footer, BorderLayout.SOUTH);

        return panel;
    }

    private JPanel featureCard(String title, ActionListener action) {
        JPanel card = new RoundedPanel(16, new Color(255, 255, 255, 230));
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(22,22,22,22));
        card.setPreferredSize(new Dimension(340, 220));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JLabel label = new JLabel("<html><center>" + title + "</center></html>", JLabel.CENTER);
        label.setFont(new Font("Segoe UI", Font.PLAIN, 18));
        label.setForeground(new Color(0x333333));
        card.add(label, BorderLayout.CENTER);

        card.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { card.setBackground(new Color(0xEFF8F0)); card.repaint(); }
            @Override public void mouseExited (MouseEvent e) { card.setBackground(new Color(255,255,255,230)); card.repaint(); }
            @Override public void mouseClicked(MouseEvent e) { action.actionPerformed(new ActionEvent(card, ActionEvent.ACTION_PERFORMED, title)); }
        });

        return card;
    }

    // ---------------- Actions ----------------
    private void goToDashboard() { mainFrame.switchPanel(new CustomerDashboardPanel(mainFrame, customer)); }
    private void goToCreateShipment() { mainFrame.switchPanel(new CustomerCreateShipmentPanel(mainFrame, customer, shipmentController)); }
    private void goToShipments() { mainFrame.switchPanel(new CustomerViewShipmentsPanel(mainFrame, customer, shipmentController)); }
    // Still routes to your existing panel; inside that panel you can hide/disable payment and show history only
    private void goToPayments() { mainFrame.switchPanel(new CustomerPaymentPanel(mainFrame, customer, shipmentController, paymentController)); }
    private void goToInvoices() { mainFrame.switchPanel(new CustomerInvoicePanel(mainFrame, customer, shipmentController)); }
    private void goToProfile() {mainFrame.switchPanel(new CustomerProfilePanel(mainFrame, customer, mainFrame.getCustomerController()));}
    private void goToManageCredit() { JOptionPane.showMessageDialog(this, "Manage Credit coming soon!"); }
    private void goToSupport() { JOptionPane.showMessageDialog(this, "Support coming soon!"); }

    private void doLogout() {
        if (JOptionPane.showConfirmDialog(this, "Log out?", "Confirm", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            mainFrame.switchPanel(new LoginPanel(mainFrame, userController, customerController));
        }
    }

    // ---------------- Rounded panel ----------------
    private static class RoundedPanel extends JPanel {
        private final int radius; private final Color bg;
        RoundedPanel(int radius, Color bg) { this.radius = radius; this.bg = bg; setOpaque(false); }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth(), h = getHeight();
            g2.setColor(new Color(0,0,0,15));
            g2.fillRoundRect(4,4,w-8,h-8,radius,radius);
            g2.setPaint(new GradientPaint(0,0,bg,0,h,CARD_GRAD_END));
            g2.fillRoundRect(0,0,w-8,h-8,radius,radius);
            g2.dispose();
            super.paintComponent(g);
        }
    }
}
