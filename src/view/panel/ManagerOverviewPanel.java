package view.panel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.List;

import controller.DriverController;
import model.Customer;
import model.Driver;
import model.Manager;
import model.Shipment;
import storage.FileManager;
import view.SmartShipMainFrame;

public class ManagerOverviewPanel extends JPanel {

    // Theme
    private static final Color PRIMARY    = new Color(10, 45, 50);
    private static final Color MAIN_BG    = new Color(245, 248, 250);
    private static final Color CARD_BG    = Color.WHITE;
    private static final Color SHADOW     = new Color(0, 0, 0, 18);
    private static final Color BORDER     = new Color(230, 234, 238);

    private final SmartShipMainFrame mainFrame;
    private final Manager manager;

    // Value labels we update on refresh
    private JLabel lblTotalShipments;
    private JLabel lblPending;
    private JLabel lblReady;
    private JLabel lblInTransit;
    private JLabel lblDelivered;
    private JLabel lblCancelled;

    private JLabel lblCustomers;
    private JLabel lblDrivers;
    private JLabel lblDriversCapacity;

    private JLabel lblUnassigned;
    private JLabel lblRevenue;

    public ManagerOverviewPanel(SmartShipMainFrame mainFrame,
                                          Manager manager) {
        this.mainFrame = mainFrame;
        this.manager = manager;

        setLayout(new BorderLayout());
        setBackground(MAIN_BG);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);

        refreshStats();
    }

    // ----------------------------------------------------------------
    // Header
    // ----------------------------------------------------------------
    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PRIMARY);
        header.setBorder(new EmptyBorder(10, 18, 10, 18));

        JLabel title = new JLabel("Operations Overview");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);

        JButton refreshBtn = outlineHeaderButton("Refresh");
        JButton backBtn    = outlineHeaderButton("← Back");

        refreshBtn.addActionListener(this::handleRefresh);

        backBtn.addActionListener(e ->
                mainFrame.switchPanel(
                        new ManagerDashboardPanel(mainFrame, manager)));

        buttons.add(refreshBtn);
        buttons.add(backBtn);

        header.add(title, BorderLayout.WEST);
        header.add(buttons, BorderLayout.EAST);

        return header;
    }

    private JButton outlineHeaderButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(PRIMARY);
        b.setBackground(Color.WHITE);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.WHITE),
                new EmptyBorder(6, 14, 6, 14)
        ));
        return b;
    }

    // ----------------------------------------------------------------
    // Main content
    // ----------------------------------------------------------------
    private JComponent buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MAIN_BG);
        root.setBorder(new EmptyBorder(16, 18, 18, 18));

        // === Cards grid (2 rows x 4 columns) ===
        JPanel grid = new JPanel(new GridLayout(2, 4, 18, 18));
        grid.setOpaque(false);

        lblTotalShipments = new JLabel("0", SwingConstants.CENTER);
        lblPending        = new JLabel("0", SwingConstants.CENTER);
        lblInTransit      = new JLabel("0", SwingConstants.CENTER);
        lblReady          = new JLabel("0", SwingConstants.CENTER);

        lblDelivered      = new JLabel("0", SwingConstants.CENTER);
        lblCancelled      = new JLabel("0", SwingConstants.CENTER);
        lblCustomers      = new JLabel("0", SwingConstants.CENTER);
        lblDrivers        = new JLabel("0", SwingConstants.CENTER);

        grid.add(createMetricCard("Total Shipments",      lblTotalShipments, "All shipments in the system"));
        grid.add(createMetricCard("Pending",              lblPending,        "Not yet shipped"));
        grid.add(createMetricCard("In Transit",           lblInTransit,      "On the road"));
        grid.add(createMetricCard("Ready for Pickup",     lblReady,          "Awaiting pickup"));

        grid.add(createMetricCard("Delivered",            lblDelivered,      "Completed deliveries"));
        grid.add(createMetricCard("Cancelled",            lblCancelled,      "Cancelled shipments"));
        grid.add(createMetricCard("Customers",            lblCustomers,      "Registered customers"));

        // Driver card uses a second label in the subtitle for capacity info
        lblDriversCapacity = new JLabel("Drivers with capacity: 0", SwingConstants.CENTER);
        lblDriversCapacity.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        lblDriversCapacity.setForeground(new Color(110, 120, 130));

        JPanel driversCard = createMetricCard("Drivers", lblDrivers, null);
        driversCard.add(lblDriversCapacity, BorderLayout.SOUTH);

        grid.add(driversCard);

        root.add(grid, BorderLayout.CENTER);

        // === Bottom summary row ===
        JPanel bottom = new JPanel(new GridLayout(1, 2, 18, 0));
        bottom.setOpaque(false);
        bottom.setBorder(new EmptyBorder(18, 0, 0, 0));

        lblUnassigned = new JLabel("0 shipment(s) with no driver assigned");
        lblRevenue    = new JLabel("0.00 JMD");

        bottom.add(createFooterCard("Unassigned Shipments", lblUnassigned));
        bottom.add(createFooterCard("Total Revenue (JMD)", lblRevenue));

        root.add(bottom, BorderLayout.SOUTH);

        return root;
    }

    private JPanel createMetricCard(String title, JLabel valueLabel, String subtitle) {
        JPanel outer = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                        RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth();
                int h = getHeight();

                // shadow
                g2.setColor(SHADOW);
                g2.fillRoundRect(4, 6, w - 8, h - 8, 18, 18);

                // card
                g2.setColor(CARD_BG);
                g2.fillRoundRect(0, 0, w - 8, h - 8, 18, 18);

                g2.setColor(BORDER);
                g2.drawRoundRect(0, 0, w - 8, h - 8, 18, 18);

                g2.dispose();
            }
        };
        outer.setOpaque(false);
        outer.setLayout(new BorderLayout());
        outer.setBorder(new EmptyBorder(20, 20, 20, 20));

        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        titleLabel.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        titleLabel.setForeground(new Color(70, 80, 90));

        valueLabel.setFont(new Font("Segoe UI", Font.BOLD, 30));
        valueLabel.setForeground(new Color(20, 40, 50));

        outer.add(titleLabel, BorderLayout.NORTH);
        outer.add(valueLabel, BorderLayout.CENTER);

        if (subtitle != null) {
            JLabel sub = new JLabel(subtitle, SwingConstants.CENTER);
            sub.setFont(new Font("Segoe UI", Font.PLAIN, 11));
            sub.setForeground(new Color(110, 120, 130));
            outer.add(sub, BorderLayout.SOUTH);
        }

        return outer;
    }

    private JPanel createFooterCard(String title, JLabel mainLabel) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(CARD_BG);
        card.setBorder(new EmptyBorder(14, 18, 14, 18));

        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.BOLD, 13));
        t.setForeground(PRIMARY);

        mainLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        mainLabel.setForeground(new Color(60, 70, 80));

        card.add(t, BorderLayout.NORTH);
        card.add(mainLabel, BorderLayout.CENTER);

        return card;
    }

    // ----------------------------------------------------------------
    // Data / stats
    // ----------------------------------------------------------------
    private void handleRefresh(ActionEvent e) {
        refreshStats();
    }

    private void refreshStats() {
        // Shipments
        List<Shipment> shipments = FileManager.loadShipments();

        int total       = shipments.size();
        int pending     = 0;
        int ready       = 0;
        int inTransit   = 0;
        int delivered   = 0;
        int cancelled   = 0;
        int unassigned  = 0;
        double revenue  = 0.0;

        for (Shipment s : shipments) {
            String status = safe(s.getStatus()).toLowerCase();
            switch (status) {
                case "pending":
                    pending++; break;
                case "ready for pickup":
                    ready++; break;
                case "in transit":
                    inTransit++; break;
                case "delivered":
                    delivered++; break;
                case "cancelled":
                    cancelled++; break;
                default:
                    // ignore others
            }

            String lic = safe(s.getDriverLicense());
            if (lic.isEmpty()) {
                unassigned++;
            }

            revenue += s.getAmountPaid();
        }

        // Customers
        List<Customer> customers = FileManager.loadCustomers();
        int customerCount = customers.size();

        // Drivers (via controller if available, otherwise from FileManager)
        List<Driver> drivers;
        DriverController dc = mainFrame.getDriverController();
        if (dc != null) {
            drivers = dc.getAllDrivers();
        } else {
            drivers = FileManager.loadDrivers();
        }

        int driverCount = drivers.size();
        int driversWithCapacity = 0;
        for (Driver d : drivers) {
            if (d.hasCapacity()) {
                driversWithCapacity++;
            }
        }

        // Update labels
        lblTotalShipments.setText(String.valueOf(total));
        lblPending.setText(String.valueOf(pending));
        lblReady.setText(String.valueOf(ready));
        lblInTransit.setText(String.valueOf(inTransit));
        lblDelivered.setText(String.valueOf(delivered));
        lblCancelled.setText(String.valueOf(cancelled));

        lblCustomers.setText(String.valueOf(customerCount));
        lblDrivers.setText(String.valueOf(driverCount));
        lblDriversCapacity.setText("Drivers with capacity: " + driversWithCapacity);

        lblUnassigned.setText(unassigned + " shipment(s) with no driver assigned");
        lblRevenue.setText(String.format("%,.2f", revenue));
    }

    private String safe(String s) {
        return (s == null) ? "" : s.trim();
    }
}
