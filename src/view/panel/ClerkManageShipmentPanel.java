package view.panel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.util.List;
import java.util.stream.Collectors;
import controller.*;
import model.*;
import view.SmartShipMainFrame;

/**
 * ClerkManageShipmentPanel
 *
 * Allows clerks to view, filter, and update shipments through all stages:
 * Pending → Received → Processing → Processed
 *
 * When a shipment reaches "Processed", we call PaymentController to
 * (1) quote using the database and
 * (2) create or update an UNPAID invoice.
 */
public class ClerkManageShipmentPanel extends JPanel {

    private final SmartShipMainFrame mainFrame;
    private final Clerk clerk;
    private final ShipmentController shipmentController;
    private final PaymentController paymentController;

    private JTable shipmentTable;
    private DefaultTableModel tableModel;
    private JButton statusBtn, refreshBtn, backBtn;
    private JComboBox<String> filterStatusBox, filterZoneBox;

    private final Color PRIMARY = new Color(14, 107, 74);

    public ClerkManageShipmentPanel(SmartShipMainFrame mainFrame, Clerk clerk, ShipmentController shipmentController) {
        this.mainFrame = mainFrame;
        this.shipmentController = shipmentController;
        this.paymentController = mainFrame.getPaymentController();
        this.clerk = clerk;

        setLayout(new BorderLayout(10, 10));
        setBackground(new Color(245, 248, 250));
        setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        add(createHeader(), BorderLayout.NORTH);
        add(createTableSection(), BorderLayout.CENTER);
        add(createFooter(), BorderLayout.SOUTH);

        loadShipments();
    }

    // ---------------- HEADER ----------------
    private JPanel createHeader() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setOpaque(false);

        JLabel title = new JLabel("Manage Shipments", JLabel.LEFT);
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(PRIMARY);
        panel.add(title, BorderLayout.WEST);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);

        // Filter by status
        filterStatusBox = new JComboBox<>(new String[]{"All", "Pending", "Received", "Processing", "Processed", "Paid"});
        filterStatusBox.addActionListener(e -> loadShipments());
        filters.add(new JLabel("Status:"));
        filters.add(filterStatusBox);

        // Filter by zone
        filterZoneBox = new JComboBox<>(new String[]{"All", "Zone 1", "Zone 2", "Zone 3", "Zone 4"});
        filterZoneBox.addActionListener(e -> loadShipments());
        filters.add(new JLabel("Zone:"));
        filters.add(filterZoneBox);

        refreshBtn = new JButton("⟳ Refresh");
        styleSecondaryButton(refreshBtn);
        refreshBtn.addActionListener(e -> loadShipments());
        filters.add(refreshBtn);

        panel.add(filters, BorderLayout.EAST);
        return panel;
    }

    // ---------------- TABLE ----------------
    private JScrollPane createTableSection() {
        String[] columns = {
                "ID", "Tracking #", "Customer", "Recipient", "Zone", "Weight", "Type", "Status", "Cost"
        };

        tableModel = new DefaultTableModel(columns, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };

        shipmentTable = new JTable(tableModel);
        shipmentTable.setRowHeight(28);
        shipmentTable.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        shipmentTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        shipmentTable.setGridColor(new Color(230, 230, 230));

        JTableHeader th = shipmentTable.getTableHeader();
        th.setFont(new Font("Segoe UI", Font.BOLD, 13));
        th.setReorderingAllowed(false);
        th.setResizingAllowed(false);

        JScrollPane scroll = new JScrollPane(shipmentTable);
        scroll.getViewport().setBackground(Color.WHITE);
        return scroll;
    }

    // ---------------- FOOTER ----------------
    private JPanel createFooter() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 8));
        panel.setOpaque(false);

        backBtn = new JButton("← Back");
        styleSecondaryButton(backBtn);
        backBtn.addActionListener(e -> goBack());

        statusBtn = new JButton("Update Status");
        stylePrimaryButton(statusBtn);
        statusBtn.addActionListener(e -> updateShipmentStatus());

        panel.add(backBtn);
        panel.add(statusBtn);

        return panel;
    }

    // ---------------- LOAD DATA ----------------
    private void loadShipments() {
        tableModel.setRowCount(0);

        // Always reload from DB (via controller) so we see fresh statuses/amounts
        shipmentController.reload();
        List<Shipment> shipments = shipmentController.getAllShipments();

        if (shipments == null || shipments.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No shipments available.", "Info", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        // Apply filters
        String filterStatus = (String) filterStatusBox.getSelectedItem();
        String filterZone = (String) filterZoneBox.getSelectedItem();

        shipments = shipments.stream()
                .filter(s -> filterStatus == null || filterStatus.equals("All") ||
                        (s.getStatus() != null && s.getStatus().equalsIgnoreCase(filterStatus)))
                .filter(s -> filterZone == null || filterZone.equals("All") ||
                        (s.getZone() != null && s.getZone().equalsIgnoreCase(filterZone)))
                .collect(Collectors.toList());

        for (Shipment s : shipments) {
            double cost = paymentController.quote(s); // central pricing
            tableModel.addRow(new Object[]{
                    s.getShipmentId(),
                    s.getTrackingNumber(),
                    s.getCustomer() != null ? s.getCustomer().getUsername() : "N/A",
                    s.getRecipientName(),
                    s.getZone(),
                    s.getWeight() + " kg",
                    s.getType(),
                    s.getStatus() == null ? "Pending" : s.getStatus(),
                    String.format("$%.2f", cost)
            });
        }
    }

    // ---------------- UPDATE STATUS ----------------
    private void updateShipmentStatus() {
        int selected = shipmentTable.getSelectedRow();
        if (selected == -1) {
            JOptionPane.showMessageDialog(this, "Please select a shipment.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int id = Integer.parseInt(tableModel.getValueAt(selected, 0).toString());
        Shipment shipment = shipmentController.getShipmentById(id);

        if (shipment == null) {
            JOptionPane.showMessageDialog(this, "Shipment not found.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String currentStatus = shipment.getStatus() == null ? "Pending" : shipment.getStatus();
        String nextStatus;

        switch (currentStatus) {
            case "Pending":    nextStatus = "Received";   break;
            case "Received":   nextStatus = "Processing"; break;
            case "Processing": nextStatus = "Processed";  break;
            default:
                JOptionPane.showMessageDialog(this, "Shipment is already fully processed.", "Info", JOptionPane.INFORMATION_MESSAGE);
                return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Change status from \"" + currentStatus + "\" to \"" + nextStatus + "\"?",
                "Confirm Update", JOptionPane.YES_NO_OPTION);

        if (confirm == JOptionPane.YES_OPTION) {

            // Use controller helper that updates DB + memory + file
            Shipment updated = shipmentController.updateShipmentStatusByIdOrTracking(
                    String.valueOf(id),
                    nextStatus
            );

            if (updated == null) {
                JOptionPane.showMessageDialog(this,
                        "Failed to update shipment status in database.",
                        "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            // If processed, quote + create/update invoice (UNPAID) via PaymentController
            if (nextStatus.equals("Processed")) {
                double amount = paymentController.quote(updated);
                Payment invoice = paymentController.createOrUpdateInvoiceFor(
                        updated.getCustomer(), updated
                );
                JOptionPane.showMessageDialog(this,
                        "Invoice " + (invoice != null ? ("#"+invoice.getPaymentId()+" ") : "") +
                                "created/updated for " +
                                (updated.getCustomer() != null ? updated.getCustomer().getUsername() : "customer") +
                                " (Amount: $" + String.format("%.2f", amount) + ")",
                        "Invoice Ready", JOptionPane.INFORMATION_MESSAGE);
            }

            loadShipments();
        }
    }

    // ---------------- NAVIGATION ----------------
    private void goBack() {
        mainFrame.switchPanel(new ClerkDashboardPanel(mainFrame, clerk));
    }

    // ---------------- BUTTON STYLES ----------------
    private void stylePrimaryButton(JButton b) {
        b.setBackground(PRIMARY);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
    }

    private void styleSecondaryButton(JButton b) {
        b.setBackground(new Color(230, 240, 240));
        b.setForeground(new Color(30, 50, 60));
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
    }
}
