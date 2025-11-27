package view.panel;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.text.SimpleDateFormat;
import java.util.List;

import controller.*;
import model.*;
import storage.PaymentDAO;      // ⬅ NEW
import model.Payment;          // ⬅ NEW
import view.SmartShipMainFrame;

public class CustomerViewShipmentsPanel extends JPanel {

    private final SmartShipMainFrame mainFrame;
    private final Customer customer;
    private final ShipmentController shipmentController;
    private JTable shipmentTable;
    private DefaultTableModel tableModel;

    // DB access for payments
    private final PaymentDAO paymentDAO = new PaymentDAO();   // ⬅ NEW

    // Keep a reference so we can refresh it after payments
    private JComboBox<String> trackingDropdown;

    public CustomerViewShipmentsPanel(SmartShipMainFrame mainFrame,
                                      Customer customer,
                                      ShipmentController shipmentController) {
        this.mainFrame = mainFrame;
        this.customer = customer;
        this.shipmentController = shipmentController;
        initUI();
        loadShipments();
    }

    // ===================== UI =====================
    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);

        // ===== Header Bar =====
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(new Color(10, 45, 50));
        header.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));

        JLabel title = new JLabel("Shipments");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 20));
        header.add(title, BorderLayout.WEST);

        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonPanel.setOpaque(false);

        JButton refreshBtn = createHeaderButton("Refresh");
        JButton backBtn = createHeaderButton("Back");

        refreshBtn.addActionListener(e -> {
            shipmentController.reload();      // pull latest from file (after payments, etc.)
            loadShipments();
            refreshTrackingDropdown(trackingDropdown);
        });
        backBtn.addActionListener(e -> mainFrame.switchPanel(
                new CustomerDashboardPanel(mainFrame, customer)
        ));

        buttonPanel.add(refreshBtn);
        buttonPanel.add(backBtn);
        header.add(buttonPanel, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // ===== Tabs =====
        JTabbedPane tabPane = new JTabbedPane();
        tabPane.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        // === Shipments Table Panel ===
        JPanel shipmentsPanel = new JPanel(new BorderLayout());
        shipmentsPanel.setBackground(Color.WHITE);

        tableModel = new DefaultTableModel(new String[]{
                "Shipment ID", "Tracking #", "Origin", "Destination",
                "Weight (kg)", "Status", "Assigned Driver"
        }, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };

        shipmentTable = new JTable(tableModel);
        shipmentTable.setRowHeight(25);
        shipmentTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        shipmentTable.setGridColor(new Color(230, 230, 230));
        shipmentTable.setShowVerticalLines(false);
        shipmentTable.setSelectionBackground(new Color(102, 178, 165));
        shipmentTable.setSelectionForeground(Color.BLACK);
        shipmentTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        JTableHeader th = shipmentTable.getTableHeader();
        th.setFont(new Font("Segoe UI", Font.BOLD, 13));
        th.setReorderingAllowed(false);
        th.setResizingAllowed(false);

        JScrollPane scrollPane = new JScrollPane(shipmentTable);
        shipmentsPanel.add(scrollPane, BorderLayout.CENTER);

        tabPane.addTab("My Shipments", shipmentsPanel);

        // === Pre-Alerts (Placeholder) ===
        JPanel preAlertPanel = new JPanel(new BorderLayout());
        preAlertPanel.add(new JLabel("Pre-Alerts feature coming soon...", JLabel.CENTER), BorderLayout.CENTER);
        tabPane.addTab("My Pre-Alerts", preAlertPanel);

        // === Track Shipment Panel ===
        JPanel trackPanel = new JPanel(new BorderLayout(10, 10));
        trackPanel.setBackground(Color.WHITE);
        trackPanel.setBorder(BorderFactory.createEmptyBorder(20, 30, 20, 30));

        JPanel topPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        topPanel.setOpaque(false);

        trackingDropdown = new JComboBox<>();
        trackingDropdown.setPreferredSize(new Dimension(250, 30));
        trackingDropdown.setFont(new Font("Segoe UI", Font.PLAIN, 14));

        JButton trackBtn = new JButton("Track");
        trackBtn.setFont(new Font("Segoe UI", Font.BOLD, 14));
        trackBtn.setBackground(new Color(0, 102, 85));
        trackBtn.setForeground(Color.BLACK);
        trackBtn.setFocusPainted(false);
        trackBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        topPanel.add(new JLabel("Select Tracking #:"));
        topPanel.add(trackingDropdown);
        topPanel.add(trackBtn);

        JTextArea trackingResult = new JTextArea();
        trackingResult.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        trackingResult.setEditable(false);
        trackingResult.setLineWrap(true);
        trackingResult.setWrapStyleWord(true);
        trackingResult.setBorder(BorderFactory.createTitledBorder("Shipment Details"));

        // Formatter for date+time
        final SimpleDateFormat dtFmt = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        trackBtn.addActionListener(e -> {
            String selectedTracking = (String) trackingDropdown.getSelectedItem();
            if (selectedTracking == null || selectedTracking.isBlank()
                    || "No shipments available".equals(selectedTracking)) {
                JOptionPane.showMessageDialog(this,
                        "Please select a tracking number.",
                        "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // Always read the freshest copy
            shipmentController.reload();
            Shipment s = shipmentController.findShipmentByTracking(selectedTracking);

            if (s == null) {
                trackingResult.setText("Shipment not found. Please refresh or try again.");
            } else {

                // ---------- pull payment info from DB ----------
                double paidAmount = 0.0;
                String paymentText = "N/A";

                String shipmentKey = String.valueOf(s.getShipmentId());
                Payment latest = paymentDAO.findLatestForShipment(shipmentKey);

                if (latest != null && "Completed".equalsIgnoreCase(latest.getStatus())) {
                    paidAmount = latest.getAmount();
                    paymentText = latest.getFormattedDate(); // uses paid_at
                } else if (s.getAmountPaid() > 0 && s.getPaymentDate() != null) {
                    // fallback to file values if DB row missing
                    paidAmount = s.getAmountPaid();
                    paymentText = dtFmt.format(s.getPaymentDate());
                }
                // ----------------------------------------------------

                trackingResult.setText(String.format(
                        "Shipment ID: %d%n" +
                        "Tracking #: %s%n%n" +
                        "Origin: %s%n" +
                        "Destination: %s%n" +
                        "Weight: %.2f kg%n" +
                        "Status: %s%n" +
                        "Assigned Driver: %s%n" +
                        "Distance: %.1f km%n%n" +
                        "Amount Paid: $%.2f%n" +
                        "Payment Date: %s",
                        s.getShipmentId(),
                        safe(s.getTrackingNumber()),
                        safe(s.getSenderAddress()),
                        safe(s.getRecipientAddress()),
                        s.getWeight(),
                        safe(s.getStatus()),
                        (s.getAssignedDriver() == null || s.getAssignedDriver().isBlank())
                                ? "Unassigned" : s.getAssignedDriver(),
                        s.getDistance(),
                        paidAmount,
                        paymentText
                ));
            }
        });

        trackPanel.add(topPanel, BorderLayout.NORTH);
        trackPanel.add(new JScrollPane(trackingResult), BorderLayout.CENTER);

        tabPane.addTab("Track Shipment", trackPanel);

        add(tabPane, BorderLayout.CENTER);

        // ===== Footer =====
        JLabel footer = new JLabel("Track your shipments, pre-alerts, and more in one place.", JLabel.CENTER);
        footer.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        footer.setForeground(Color.GRAY);
        footer.setBorder(BorderFactory.createEmptyBorder(5, 0, 10, 0));
        add(footer, BorderLayout.SOUTH);

        // Populate dropdown initially
        SwingUtilities.invokeLater(() -> refreshTrackingDropdown(trackingDropdown));
    }

    private JButton createHeaderButton(String text) {
        JButton btn = new JButton(text);
        btn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        btn.setBackground(Color.WHITE);
        btn.setForeground(new Color(0, 102, 85));
        btn.setFocusPainted(false);
        btn.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return btn;
    }

    // ===================== DATA LOADING =====================
    private void loadShipments() {
        tableModel.setRowCount(0);
        List<Shipment> shipments = shipmentController.getShipmentsByCustomer(customer);

        for (Shipment s : shipments) {
            tableModel.addRow(new Object[]{
                    s.getShipmentId(),
                    s.getTrackingNumber(),
                    s.getSenderAddress(),
                    s.getRecipientAddress(),
                    String.format("%.2f", s.getWeight()),
                    s.getStatus(),
                    s.getAssignedDriver()
            });
        }
    }

    private void refreshTrackingDropdown(JComboBox<String> dropdown) {
        if (dropdown == null) return;
        dropdown.removeAllItems();
        List<Shipment> shipments = shipmentController.getShipmentsByCustomer(customer);
        for (Shipment s : shipments) {
            if (s.getTrackingNumber() != null && !s.getTrackingNumber().isBlank()) {
                dropdown.addItem(s.getTrackingNumber());
            }
        }
        if (dropdown.getItemCount() == 0) {
            dropdown.addItem("No shipments available");
        }
    }

    private static String safe(String s) {
        return (s == null) ? "" : s;
    }
}
