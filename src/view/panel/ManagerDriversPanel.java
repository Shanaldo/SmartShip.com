package view.panel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;

import controller.DriverController;
import model.Manager;
import model.Driver;
import view.SmartShipMainFrame;

public class ManagerDriversPanel extends JPanel {

    // Theme (match manager screens)
    private static final Color PRIMARY    = new Color(10, 45, 50);
    private static final Color MAIN_BG    = new Color(245, 248, 250);
    private static final Color CARD_BG    = Color.WHITE;
    private static final Color BORDER     = new Color(210, 215, 220);
    private static final Color TABLE_GRID = new Color(232, 235, 238);

    private final SmartShipMainFrame mainFrame;
    private final Manager manager;

    private final DriverController driverController;

    private final List<Driver> visibleDrivers = new ArrayList<>();

    private JTable driverTable;
    private DefaultTableModel driverModel;

    private JTextField searchField;

    private DefaultListModel<String> packageListModel;
    private JList<String> packageList;

    public ManagerDriversPanel(SmartShipMainFrame mainFrame,
                               Manager manager,
                               DriverController driverController) {
        this.mainFrame = mainFrame;
        this.manager = manager;
        this.driverController = driverController;

        setLayout(new BorderLayout());
        setBackground(MAIN_BG);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);

        loadDriversIntoTable();
    }

    // ----------------------------------------------------------------
    // Header
    // ----------------------------------------------------------------
    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PRIMARY);
        header.setBorder(new EmptyBorder(10, 18, 10, 18));

        JLabel title = new JLabel("Vehicles & Drivers");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);

        JButton backBtn = outlineHeaderButton("← Back");
        backBtn.addActionListener(e ->
                mainFrame.switchPanel(new ManagerDashboardPanel(mainFrame, manager)));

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
        root.setBorder(new EmptyBorder(14, 18, 18, 18));

        // Top: search
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filters.setOpaque(false);

        filters.add(new JLabel("Search driver:"));
        searchField = new JTextField(18);
        filters.add(searchField);

        JButton searchBtn = makePrimaryButton("Apply");
        JButton clearBtn  = makeOutlineButton("Clear");

        searchBtn.addActionListener(e -> loadDriversIntoTable());
        clearBtn.addActionListener(e -> {
            searchField.setText("");
            loadDriversIntoTable();
        });

        filters.add(searchBtn);
        filters.add(clearBtn);

        root.add(filters, BorderLayout.NORTH);

        // Center: split table + details
        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT);
        split.setResizeWeight(0.65);
        split.setBorder(null);

        driverModel = new DefaultTableModel(
                new String[] {
                        "Name",
                        "Licence #",
                        "Phone",
                        "Vehicle",
                        "Capacity",
                        "# Packages",
                        "Status"
                }, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        driverTable = createStyledTable(driverModel);
        JScrollPane tableScroll = new JScrollPane(driverTable);
        tableScroll.setBorder(BorderFactory.createLineBorder(BORDER));

        driverTable.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                updatePackageListForSelection();
            }
        });

        JPanel details = new JPanel(new BorderLayout());
        details.setBackground(CARD_BG);
        details.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(12, 12, 12, 12)
        ));

        JLabel detailTitle = new JLabel("Assigned Packages");
        detailTitle.setFont(new Font("Segoe UI", Font.BOLD, 14));
        detailTitle.setForeground(PRIMARY);

        details.add(detailTitle, BorderLayout.NORTH);

        packageListModel = new DefaultListModel<>();
        packageList = new JList<>(packageListModel);
        packageList.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        JScrollPane pkgScroll = new JScrollPane(packageList);
        details.add(pkgScroll, BorderLayout.CENTER);

        split.setLeftComponent(tableScroll);
        split.setRightComponent(details);

        root.add(split, BorderLayout.CENTER);

        // Bottom: actions
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        actions.setOpaque(false);

        JButton addBtn    = makePrimaryButton("Add Driver");
        JButton editBtn   = makePrimaryButton("Edit Driver");
        JButton viewBtn   = makePrimaryButton("View Details");
        JButton removeBtn = makeOutlineButton("Remove Driver");

        addBtn.addActionListener(this::handleAddDriver);
        editBtn.addActionListener(this::handleEditDriver);
        viewBtn.addActionListener(this::handleViewDriverDetails);
        removeBtn.addActionListener(this::handleRemoveDriver);

        actions.add(addBtn);
        actions.add(editBtn);
        actions.add(viewBtn);
        actions.add(removeBtn);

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

    private JButton makeOutlineButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(PRIMARY);
        b.setBackground(Color.WHITE);
        b.setFocusPainted(false);
        b.setContentAreaFilled(true);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PRIMARY, 1, true),
                new EmptyBorder(6, 20, 6, 20)
        ));
        return b;
    }

    // ----------------------------------------------------------------
    // Data loading
    // ----------------------------------------------------------------
    private void loadDriversIntoTable() {
        driverModel.setRowCount(0);
        visibleDrivers.clear();

        String query = searchField.getText().trim().toLowerCase();

        for (Driver d : driverController.getAllDrivers()) {
            String fullName = safe(d.getFname()) + " " + safe(d.getLname());
            String licence  = safe(d.getLicenseNumber());
            String phone    = safe(d.getPhoneNumber());
            String vehicle  = safe(d.getVehicleType());
            int capacity    = d.getVehicleCapacity();
            int packages    = d.getNumOfPackages();
            String status   = safe(d.getStatus());

            if (!query.isEmpty()) {
                String combo = (fullName + " " + licence + " " + phone).toLowerCase();
                if (!combo.contains(query)) continue;
            }

            visibleDrivers.add(d);
            driverModel.addRow(new Object[] {
                    fullName.trim(),
                    licence,
                    phone,
                    vehicle,
                    capacity,
                    packages,
                    status
            });
        }

        if (driverTable.getRowCount() == 0) {
            packageListModel.clear();
        }
    }

    private void updatePackageListForSelection() {
        int row = driverTable.getSelectedRow();
        packageListModel.clear();
        if (row < 0 || row >= visibleDrivers.size()) return;

        Driver d = visibleDrivers.get(row);
        for (String t : d.getAssignedPackageTrackingNumbers()) {
            packageListModel.addElement(t);
        }
    }

    // ----------------------------------------------------------------
    // Actions
    // ----------------------------------------------------------------
    private void handleAddDriver(ActionEvent e) {
        DriverForm form = new DriverForm(null);
        int result = JOptionPane.showConfirmDialog(
                this,
                form.getPanel(),
                "Add Driver",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) return;

        Driver d = form.buildDriver();
        if (d == null) return;

        driverController.addDriver(d);
        loadDriversIntoTable();
    }

    private void handleEditDriver(ActionEvent e) {
        int row = driverTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a driver first.",
                    "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Driver original = visibleDrivers.get(row);
        DriverForm form = new DriverForm(original);

        int result = JOptionPane.showConfirmDialog(
                this,
                form.getPanel(),
                "Edit Driver",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) return;

        Driver updated = form.buildDriver();
        if (updated == null) return;

        // keep assigned packages
        for (String t : original.getAssignedPackageTrackingNumbers()) {
            updated.addAssignedPackage(t);
        }

        driverController.updateDriver(updated);
        loadDriversIntoTable();
    }

    private void handleViewDriverDetails(ActionEvent e) {
        int row = driverTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a driver first.",
                    "No Selection",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        Driver d = visibleDrivers.get(row);

        String fullName = (safe(d.getFname()) + " " + safe(d.getLname())).trim();
        StringBuilder sb = new StringBuilder();
        sb.append("Name: ").append(fullName).append("\n");
        sb.append("Username: ").append(safe(d.getUsername())).append("\n");
        sb.append("Licence #: ").append(safe(d.getLicenseNumber())).append("\n");
        sb.append("Phone: ").append(safe(d.getPhoneNumber())).append("\n");
        sb.append("Vehicle Type: ").append(safe(d.getVehicleType())).append("\n");
        sb.append("Capacity: ").append(d.getVehicleCapacity()).append(" packages\n");
        sb.append("Currently Assigned Packages: ").append(d.getNumOfPackages()).append("\n");
        sb.append("Status: ").append(safe(d.getStatus())).append("\n");

        if (!d.getAssignedPackageTrackingNumbers().isEmpty()) {
            sb.append("\nTracking Numbers:\n");
            for (String t : d.getAssignedPackageTrackingNumbers()) {
                sb.append(" • ").append(t).append("\n");
            }
        }

        JOptionPane.showMessageDialog(this,
                sb.toString(),
                "Driver Details",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private void handleRemoveDriver(ActionEvent e) {
        int row = driverTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a driver to remove.",
                    "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Remove this driver from the system?",
                "Confirm Remove",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        Driver d = visibleDrivers.get(row);
        driverController.removeDriver(d.getLicenseNumber());
        loadDriversIntoTable();
    }

    // ----------------------------------------------------------------
    // Driver form with validation + capacity
    // ----------------------------------------------------------------
    private static class DriverForm {
        private final JPanel panel;
        private final JTextField fnameField;
        private final JTextField lnameField;
        private final JTextField licenceField;
        private final JTextField phoneField;
        private final JComboBox<String> vehicleTypeBox;
        private final JTextField capacityField;   // NEW

        DriverForm(Driver existing) {
            panel = new JPanel(new GridLayout(0, 2, 6, 6));

            fnameField   = new JTextField(existing != null ? existing.getFname() : "");
            lnameField   = new JTextField(existing != null ? existing.getLname() : "");
            licenceField = new JTextField(existing != null ? existing.getLicenseNumber() : "");
            phoneField   = new JTextField(existing != null ? existing.getPhoneNumber() : "");

            vehicleTypeBox = new JComboBox<>(new String[] {
                    "Truck",
                    "Van",
                    "Bike",
                    "Car",
                    "Other"
            });

            if (existing != null && existing.getVehicleType() != null) {
                vehicleTypeBox.setSelectedItem(existing.getVehicleType());
            }

            capacityField = new JTextField();
            if (existing != null) {
                capacityField.setText(String.valueOf(existing.getVehicleCapacity()));
            }

            vehicleTypeBox.addActionListener(e -> updateCapacityField(existing == null));

            panel.add(new JLabel("First Name:"));
            panel.add(fnameField);
            panel.add(new JLabel("Last Name:"));
            panel.add(lnameField);
            panel.add(new JLabel("Licence #:"));
            panel.add(licenceField);
            panel.add(new JLabel("Phone:"));
            panel.add(phoneField);
            panel.add(new JLabel("Vehicle Type:"));
            panel.add(vehicleTypeBox);
            panel.add(new JLabel("Capacity:"));
            panel.add(capacityField);

            // For new driver, auto-fill now; for existing, just lock/unlock based on type
            updateCapacityField(existing == null);
        }

        /**
         * @param overwriteValue if true, we overwrite capacity text with defaults
         *                       (used for Add). For Edit, we only adjust editable state.
         */
        private void updateCapacityField(boolean overwriteValue) {
            String type = (String) vehicleTypeBox.getSelectedItem();
            if (type == null) return;

            switch (type.toLowerCase()) {
                case "truck" -> setCapacityField(50, false, overwriteValue);
                case "van"   -> setCapacityField(30, false, overwriteValue);
                case "car"   -> setCapacityField(20, false, overwriteValue);
                case "bike"  -> setCapacityField(10, false, overwriteValue);
                default      -> setCapacityField(0, true, overwriteValue); // Other
            }
        }

        private void setCapacityField(int value, boolean editable, boolean overwriteValue) {
            if (overwriteValue) {
                capacityField.setText(String.valueOf(value));
            }
            capacityField.setEditable(editable);
        }

        JPanel getPanel() {
            return panel;
        }

        Driver buildDriver() {
            String fn    = fnameField.getText().trim();
            String ln    = lnameField.getText().trim();
            String lic   = licenceField.getText().trim().toUpperCase();
            String phone = phoneField.getText().trim();

            String vehicleType = (String) vehicleTypeBox.getSelectedItem();

            // ----- Required fields -----
            if (fn.isEmpty() || ln.isEmpty() || lic.isEmpty() || phone.isEmpty()) {
                JOptionPane.showMessageDialog(panel,
                        "First name, last name, licence # and phone are required.",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return null;
            }

            // ----- Name validation -----
            if (!fn.matches("[A-Z][a-zA-Z]*")) {
                JOptionPane.showMessageDialog(panel,
                        "First name must begin with a capital letter and contain letters only.",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return null;
            }
            if (!ln.matches("[A-Z][a-zA-Z]*")) {
                JOptionPane.showMessageDialog(panel,
                        "Last name must begin with a capital letter and contain letters only.",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return null;
            }

            // ----- Licence: 4 digits + 2 capital letters -----
            if (!lic.matches("\\d{4}[A-Z]{2}")) {
                JOptionPane.showMessageDialog(panel,
                        "Licence # must be 4 digits followed by 2 capital letters (e.g. 1234AB).",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return null;
            }

            // ----- Phone: 000-000-0000 OR 0000000000 -----
            String phoneRaw = phone.replaceAll("\\s+", "");
            if (!phoneRaw.matches("(\\d{3}-\\d{3}-\\d{4})|(\\d{10})")) {
                JOptionPane.showMessageDialog(panel,
                        "Phone number must be either 000-000-0000 or 10 digits with no dashes.",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return null;
            }

            if (phoneRaw.matches("\\d{10}")) {
                phoneRaw = phoneRaw.substring(0, 3) + "-" +
                           phoneRaw.substring(3, 6) + "-" +
                           phoneRaw.substring(6);
            }

            // ----- Capacity -----
            int capacity;
            try {
                capacity = Integer.parseInt(capacityField.getText().trim());
                if (capacity < 0) throw new NumberFormatException();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(panel,
                        "Capacity must be a valid non-negative number.",
                        "Validation Error", JOptionPane.WARNING_MESSAGE);
                return null;
            }

            String username = lic;
            String password = "driver123";

            Driver d = new Driver(
                    username,
                    password,
                    fn,
                    ln,
                    lic,
                    phoneRaw,
                    vehicleType
            );

            // For “Other”, override capacity with manual value
            if ("Other".equalsIgnoreCase(vehicleType)) {
                // requires setVehicleCapacity(int) in Driver
                d.setVehicleCapacity(capacity);
            }

            return d;
        }
    }

    private String safe(String s) {
        return (s == null) ? "" : s;
    }
}
