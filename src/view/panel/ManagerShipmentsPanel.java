package view.panel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import controller.ShipmentController;
import controller.PaymentController;
import controller.DriverController;
import model.Manager;
import model.Shipment;
import model.Customer;
import model.Driver;
import view.SmartShipMainFrame;

/**
 * ManagerShipmentsPanel
 * ---------------------
 * Manager view of ALL shipments in the system.
 *
 * Features:
 *  - Table of all shipments
 *  - Filter by status, tracking #, customer name
 *  - Update shipment status (via ShipmentController -> DB)
 *  - Assign / change driver (currently still persists via file backup)
 */
public class ManagerShipmentsPanel extends JPanel {

    // Theme
    private static final Color PRIMARY    = new Color(10, 45, 50);
    private static final Color MAIN_BG    = new Color(245, 248, 250);
    private static final Color CARD_BG    = Color.WHITE;
    private static final Color BORDER     = new Color(210, 215, 220);
    private static final Color TABLE_GRID = new Color(232, 235, 238);

    private final SmartShipMainFrame mainFrame;
    private final Manager manager;
    private final ShipmentController shipmentController;
    private final PaymentController paymentController; // reserved for future use

    private JTable shipmentTable;
    private DefaultTableModel shipmentModel;

    private JComboBox<String> statusFilter;
    private JTextField trackingFilterField;
    private JTextField customerFilterField;

    public ManagerShipmentsPanel(SmartShipMainFrame mainFrame,
                                 Manager manager,
                                 ShipmentController shipmentController,
                                 PaymentController paymentController) {
        this.mainFrame = mainFrame;
        this.manager = manager;
        this.shipmentController = shipmentController;
        this.paymentController = paymentController;

        setLayout(new BorderLayout());
        setBackground(MAIN_BG);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);

        loadShipmentsIntoTable();
    }

    // ----------------------------------------------------------------
    // Header bar
    // ----------------------------------------------------------------
    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PRIMARY);
        header.setBorder(new EmptyBorder(10, 18, 10, 18));

        JLabel title = new JLabel("Shipments");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);

        JButton refreshBtn = outlineHeaderButton("Refresh");
        JButton backBtn    = outlineHeaderButton("← Back");

        refreshBtn.addActionListener(e -> {
            if (shipmentController != null) {
                shipmentController.reload();   // reload from DB
            }
            loadShipmentsIntoTable();
        });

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
    // Main content (filters + table + actions)
    // ----------------------------------------------------------------
    private JComponent buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MAIN_BG);
        root.setBorder(new EmptyBorder(14, 18, 18, 18));

        // ---- Filters row ----
        JPanel filters = new JPanel(new GridBagLayout());
        filters.setOpaque(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(4, 4, 4, 4);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridy = 0;

        // Status
        gbc.gridx = 0;
        filters.add(new JLabel("Status:"), gbc);
        gbc.gridx = 1;
        statusFilter = new JComboBox<>(new String[] {
                "All",
                "Pending",
                "Paid",
                "Ready for Pickup",
                "In Transit",
                "Delivered",
                "Cancelled"
        });
        filters.add(statusFilter, gbc);

        // Tracking # filter
        gbc.gridx = 2;
        filters.add(new JLabel("Tracking #:"), gbc);
        gbc.gridx = 3;
        trackingFilterField = new JTextField(12);
        filters.add(trackingFilterField, gbc);

        // Customer filter
        gbc.gridx = 4;
        filters.add(new JLabel("Customer:"), gbc);
        gbc.gridx = 5;
        customerFilterField = new JTextField(12);
        filters.add(customerFilterField, gbc);

        // Filter buttons
        gbc.gridx = 6;
        JButton applyFilterBtn = makePrimaryButton("Apply");
        filters.add(applyFilterBtn, gbc);

        gbc.gridx = 7;
        JButton clearFilterBtn = makeSecondaryButton("Clear");
        filters.add(clearFilterBtn, gbc);

        applyFilterBtn.addActionListener(e -> loadShipmentsIntoTable());
        clearFilterBtn.addActionListener(e -> {
            statusFilter.setSelectedIndex(0);
            trackingFilterField.setText("");
            customerFilterField.setText("");
            loadShipmentsIntoTable();
        });

        root.add(filters, BorderLayout.NORTH);

        // ---- Table ----
        shipmentModel = new DefaultTableModel(
                new String[]{
                        "ID",
                        "Tracking #",
                        "Customer",
                        "Origin",
                        "Destination",
                        "Weight (kg)",
                        "Status",
                        "Driver (Name / Licence)",
                        "Paid (JMD)"
                }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        shipmentTable = createStyledTable(shipmentModel);
        JScrollPane scroll = new JScrollPane(shipmentTable);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        root.add(scroll, BorderLayout.CENTER);

        // ---- Actions row ----
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        actions.setOpaque(false);

        JButton updateStatusBtn = makePrimaryButton("Update Status");
        JButton assignDriverBtn = makePrimaryButton("Assign Driver");

        updateStatusBtn.addActionListener(this::handleUpdateStatus);
        assignDriverBtn.addActionListener(this::handleAssignDriver);

        actions.add(updateStatusBtn);
        actions.add(assignDriverBtn);

        root.add(actions, BorderLayout.SOUTH);

        return root;
    }

    private JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(26);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setGridColor(TABLE_GRID);
        table.setShowVerticalLines(false);
        table.setSelectionBackground(PRIMARY);
        table.setSelectionForeground(Color.WHITE);

        JTableHeader th = table.getTableHeader();
        th.setFont(new Font("Segoe UI", Font.BOLD, 13));
        th.setBackground(CARD_BG);
        th.setBorder(BorderFactory.createLineBorder(BORDER));
        th.setReorderingAllowed(false);

        return table;
    }

    private JButton makePrimaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(Color.WHITE);
        b.setBackground(new Color(10, 45, 50)); 
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        return b;
    }

    private JButton makeSecondaryButton(String text) {
        JButton b = new JButton(text);
        b.setText(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));

        b.setForeground(new Color(10, 45, 50));
        b.setBackground(Color.WHITE);

        b.setFocusPainted(false);
        b.setContentAreaFilled(true);
        b.setOpaque(true);

        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(14, 107, 74), 2),
                BorderFactory.createEmptyBorder(6, 20, 6, 20)
        ));

        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        return b;
    }

    // ----------------------------------------------------------------
    // Data loading + filtering (DB)
    // ----------------------------------------------------------------
    private void loadShipmentsIntoTable() {
        shipmentModel.setRowCount(0);

        // Reload from DB via controller
        shipmentController.reload();
        List<Shipment> all = shipmentController.getAllShipments();

        String statusSel   = (String) statusFilter.getSelectedItem();
        String trackingTxt = trackingFilterField.getText().trim();
        String customerTxt = customerFilterField.getText().trim();

        List<Shipment> filtered = new ArrayList<>(all);

        // Filter by status
        if (statusSel != null && !"All".equalsIgnoreCase(statusSel)) {
            String s = statusSel.trim().toLowerCase();
            filtered = filtered.stream()
                    .filter(sh -> sh.getStatus() != null &&
                            sh.getStatus().trim().toLowerCase().equals(s))
                    .collect(Collectors.toList());
        }

        // Filter by tracking
        if (!trackingTxt.isEmpty()) {
            String tt = trackingTxt.toLowerCase();
            filtered = filtered.stream()
                    .filter(sh -> sh.getTrackingNumber() != null &&
                            sh.getTrackingNumber().toLowerCase().contains(tt))
                    .collect(Collectors.toList());
        }

        // Filter by customer (username)
        if (!customerTxt.isEmpty()) {
            String ct = customerTxt.toLowerCase();
            filtered = filtered.stream()
                    .filter(sh -> {
                        Customer c = sh.getCustomer();
                        if (c == null) return false;
                        String name = c.getUsername();
                        return name != null && name.toLowerCase().contains(ct);
                    })
                    .collect(Collectors.toList());
        }

        if (filtered.isEmpty()) {
            shipmentModel.addRow(new Object[] {
                    "—", "—", "No shipments found", "", "", "", "", "", ""
            });
            return;
        }

        for (Shipment s : filtered) {
            String customerName = "";
            Customer c = s.getCustomer();
            if (c != null && c.getUsername() != null) {
                customerName = c.getUsername();
            }

            String paidStr = s.getAmountPaid() > 0
                    ? String.format("%.2f", s.getAmountPaid())
                    : "0.00";

            String driverDisplay;
            if (s.getDriverLicense() != null && !s.getDriverLicense().trim().isEmpty()) {
                driverDisplay = safe(s.getAssignedDriver()) + " (" + s.getDriverLicense().trim() + ")";
            } else {
                driverDisplay = safe(s.getAssignedDriver());
            }

            shipmentModel.addRow(new Object[] {
                    s.getShipmentId(),
                    safe(s.getTrackingNumber()),
                    customerName,
                    safe(s.getSenderAddress()),
                    safe(s.getRecipientAddress()),
                    String.format("%.2f", s.getWeight()),
                    safe(s.getStatus()),
                    driverDisplay,
                    paidStr
            });
        }
    }

    // ----------------------------------------------------------------
    // Helpers: get selected shipment (via controller/DB)
    // ----------------------------------------------------------------
    private Shipment getSelectedShipment() {
        int row = shipmentTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a shipment first.",
                    "No Selection", JOptionPane.WARNING_MESSAGE);
            return null;
        }

        Object idVal = shipmentModel.getValueAt(row, 0);
        if (idVal == null || "—".equals(idVal.toString())) {
            JOptionPane.showMessageDialog(this,
                    "No valid shipment on this row.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return null;
        }

        int shipmentId;
        try {
            shipmentId = Integer.parseInt(idVal.toString());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Invalid shipment ID.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return null;
        }

        Shipment s = shipmentController.getShipmentById(shipmentId);
        if (s == null) {
            JOptionPane.showMessageDialog(this,
                    "Shipment not found in database.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
        return s;
    }

    // ----------------------------------------------------------------
    // Actions: update status / assign driver
    // ----------------------------------------------------------------
    private void handleUpdateStatus(ActionEvent e) {
        Shipment target = getSelectedShipment();
        if (target == null) return;

        String[] statuses = {
                "Pending",
                "Paid",
                "Ready for Pickup",
                "In Transit",
                "Delivered",
                "Cancelled"
        };

        String currentStatus = target.getStatus();
        String newStatus = (String) JOptionPane.showInputDialog(
                this,
                "Select new status:",
                "Update Status",
                JOptionPane.PLAIN_MESSAGE,
                null,
                statuses,
                currentStatus != null ? currentStatus : "Pending"
        );

        if (newStatus == null || newStatus.trim().isEmpty()) return;

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Change status to \"" + newStatus + "\"?",
                "Confirm Status Change",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        // Update status via controller -> DB (and backup/file)
        Shipment updated = shipmentController.updateShipmentStatusByIdOrTracking(
                String.valueOf(target.getShipmentId()),
                newStatus.trim()
        );

        if (updated == null) {
            JOptionPane.showMessageDialog(this,
                    "Failed to update shipment status in database.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        loadShipmentsIntoTable();

        JOptionPane.showMessageDialog(this,
                "Shipment status updated.",
                "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    private void handleAssignDriver(ActionEvent e) {
        Shipment target = getSelectedShipment();
        if (target == null) return;

        String trackingNumber = target.getTrackingNumber();

        // Use shared DriverController
        DriverController driverController = mainFrame.getDriverController();
        List<Driver> allDrivers = driverController.getAllDrivers();

        // Only drivers that are available AND have capacity
        List<Driver> availableDrivers = allDrivers.stream()
                .filter(Driver::isAvailable)
                .collect(Collectors.toList());

        if (availableDrivers.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "No available drivers with capacity. Please add drivers or free up capacity.",
                    "No Available Drivers",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Build options: "Full Name (LICENCE) - VehicleType"
        String[] driverOptions = availableDrivers.stream()
                .map(d -> d.getFullName() + " (" + d.getLicenseNumber() + ") - " + safe(d.getVehicleType()))
                .toArray(String[]::new);

        JComboBox<String> driverDropdown = new JComboBox<>(driverOptions);

        JPanel form = new JPanel(new GridLayout(0, 1, 6, 6));
        form.add(new JLabel("Select Driver:"));
        form.add(driverDropdown);

        int result = JOptionPane.showConfirmDialog(
                this,
                form,
                "Assign Driver",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) return;

        int selectedIndex = driverDropdown.getSelectedIndex();
        if (selectedIndex < 0) return;

        Driver selectedDriver = availableDrivers.get(selectedIndex);

        // Double-check capacity right now
        if (!selectedDriver.hasCapacity()) {
            JOptionPane.showMessageDialog(this,
                    "This driver is now at full capacity. Please choose another driver.",
                    "Capacity Reached",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Confirm assignment
        String newDriverName = selectedDriver.getFullName();
        String newLicence    = selectedDriver.getLicenseNumber();

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Assign shipment " + safe(trackingNumber) + " to\n" +
                        newDriverName + " (" + newLicence + ")?",
                "Confirm Driver Assignment",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        // --- UPDATE SHIPMENT IN DB VIA CONTROLLER ---
        boolean okDb = shipmentController.assignDriverToShipment(
                target.getShipmentId(),
                newLicence,      // driver_id in DB = licence
                newDriverName    // assigned_driver (display name)
        );

        if (!okDb) {
            JOptionPane.showMessageDialog(this,
                    "Failed to assign driver in database.",
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        // --- Update drivers in controller/DB ---

        String oldLicence = target.getDriverLicense(); 

        // 1) Remove this package from old driver (if different)
        if (oldLicence != null && !oldLicence.isBlank()
                && !oldLicence.equalsIgnoreCase(newLicence)) {

            Driver oldDriver = driverController.findByLicence(oldLicence);
            if (oldDriver != null) {
                oldDriver.removeAssignedPackage(trackingNumber);
                if (oldDriver.getNumOfPackages() == 0) {
                    oldDriver.setStatus("Available");
                }
                driverController.updateDriver(oldDriver);
            }
        }

        // 2) Add package to new driver + mark them "On Route"
        if (trackingNumber != null && !trackingNumber.isBlank()) {
            boolean added = selectedDriver.addAssignedPackage(trackingNumber);
            if (!added) {
                JOptionPane.showMessageDialog(this,
                        "Could not add package to driver (capacity or duplicate).",
                        "Driver Assignment Error",
                        JOptionPane.WARNING_MESSAGE);
            } else {
                selectedDriver.setStatus("On Route");
                driverController.updateDriver(selectedDriver);
            }
        }

        // Refresh UI (reloads from DB)
        loadShipmentsIntoTable();

        JOptionPane.showMessageDialog(this,
                "Driver assigned: " + newDriverName + " (" + newLicence + ")",
                "Success",
                JOptionPane.INFORMATION_MESSAGE);
    }

    // ----------------------------------------------------------------
    // Helpers
    // ----------------------------------------------------------------
    private String safe(String s) {
        return (s == null) ? "" : s;
    }
}
