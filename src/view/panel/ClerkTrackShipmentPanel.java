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
import controller.ShipmentController;
import model.Clerk;
import model.Driver;
import model.Shipment;
import storage.FileManager; 
import view.SmartShipMainFrame;

public class ClerkTrackShipmentPanel extends JPanel {

    // Theme colors
    private static final Color PRIMARY    = new Color(10, 45, 50);
    private static final Color MAIN_BG    = new Color(245, 248, 250);
    private static final Color CARD_BG    = Color.WHITE;
    private static final Color BORDER     = new Color(210, 215, 220);
    private static final Color TABLE_GRID = new Color(232, 235, 238);

    private final SmartShipMainFrame mainFrame;
    private final Clerk clerk;
    private final ShipmentController shipmentController;
    private final DriverController driverController;

    private JTable table;
    private DefaultTableModel model;

    // table rows → underlying shipment objects
    private final List<Shipment> visibleShipments = new ArrayList<>();

    public ClerkTrackShipmentPanel(SmartShipMainFrame mainFrame,
                                   Clerk clerk,
                                   ShipmentController shipmentController,
                                   DriverController driverController) {
        this.mainFrame = mainFrame;
        this.clerk = clerk;
        this.shipmentController = shipmentController;
        this.driverController = driverController;

        setLayout(new BorderLayout());
        setBackground(MAIN_BG);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildBody(), BorderLayout.CENTER);

        loadShipments();
    }

    // ================= HEADER =================
    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PRIMARY);
        header.setBorder(new EmptyBorder(10,18,10,18));

        JLabel title = new JLabel("Track Shipments");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));

        JButton back = new JButton("← Back");
        back.setFont(new Font("Segoe UI", Font.BOLD, 13));
        back.setForeground(PRIMARY);
        back.setBackground(Color.WHITE);
        back.setFocusPainted(false);
        back.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        back.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.WHITE),
                new EmptyBorder(6,14,6,14)
        ));
        back.addActionListener(e ->
                mainFrame.switchPanel(new ClerkDashboardPanel(mainFrame, clerk)));

        header.add(title, BorderLayout.WEST);
        header.add(back, BorderLayout.EAST);

        return header;
    }

    // ================= BODY =================
    private JPanel buildBody() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBorder(new EmptyBorder(18,18,18,18));
        root.setOpaque(false);

        model = new DefaultTableModel(new String[]{
                "ID","Tracking #","Customer","Status","Driver"
        },0) {
            @Override public boolean isCellEditable(int r, int c){return false;}
        };

        table = createStyledTable(model);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));

        root.add(scroll, BorderLayout.CENTER);
        root.add(buildActions(), BorderLayout.SOUTH);

        return root;
    }

    private JTable createStyledTable(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(26);
        t.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        t.setGridColor(TABLE_GRID);
        t.setShowVerticalLines(false);
        t.setSelectionBackground(PRIMARY);
        t.setSelectionForeground(Color.WHITE);

        JTableHeader th = t.getTableHeader();
        th.setFont(new Font("Segoe UI", Font.BOLD, 13));
        th.setBackground(CARD_BG);
        th.setBorder(BorderFactory.createLineBorder(BORDER));
        th.setReorderingAllowed(false);

        return t;
    }

    // ================= ACTION BAR =================
    private JPanel buildActions() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT,10,10));
        p.setOpaque(false);

        JButton assign    = makePrimaryButton("Assign Driver");
        JButton inTransit = makePrimaryButton("Mark In Transit");
        JButton delivered = makePrimaryButton("Mark Delivered");

        assign.addActionListener(this::assignDriver);
        inTransit.addActionListener(e -> updateStatus("In Transit"));
        delivered.addActionListener(e -> updateStatus("Delivered"));

        p.add(assign);
        p.add(inTransit);
        p.add(delivered);

        return p;
    }

    private JButton makePrimaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(Color.WHITE);
        b.setBackground(PRIMARY);
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(8,18,8,18));
        return b;
    }

    // ================= DATA LOADING (via controller) =================
    private void loadShipments() {
        model.setRowCount(0);
        visibleShipments.clear();

        List<Shipment> list = shipmentController.getAllShipments();
        if (list == null) return;

        for (Shipment s : list) {
            visibleShipments.add(s);

            String customerName = "";
            if (s.getCustomer() != null && s.getCustomer().getUsername() != null) {
                customerName = s.getCustomer().getUsername();
            }

            String driverName = safe(s.getAssignedDriver());
            if (driverName.isBlank()) {
                driverName = "Unassigned";
            }


            model.addRow(new Object[]{
                    s.getShipmentId(),
                    safe(s.getTrackingNumber()),
                    customerName,
                    safe(s.getStatus()),
                    driverName
            });
        }
    }

    // ================= ACTION HANDLERS =================
    private void assignDriver(ActionEvent e) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a shipment first.",
                    "No Selection",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        List<Driver> drivers = driverController.getAllDrivers();
        if (drivers == null || drivers.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "There are no drivers in the system yet.\n" +
                    "Please add a driver from the manager's Vehicles & Drivers screen.",
                    "No Drivers Available",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JComboBox<Driver> driverBox = new JComboBox<>(drivers.toArray(new Driver[0]));
        driverBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index,
                                                        boolean isSelected, boolean cellHasFocus) {
                JLabel lbl = (JLabel) super.getListCellRendererComponent(
                        list, value, index, isSelected, cellHasFocus);
                if (value instanceof Driver d) {
                    lbl.setText(d.getLicenseNumber() + " - " + d.getFullName());
                }
                return lbl;
            }
        });

        JPanel panel = new JPanel(new BorderLayout(6,6));
        panel.add(new JLabel("Select a driver to assign:"), BorderLayout.NORTH);
        panel.add(driverBox, BorderLayout.CENTER);

        int result = JOptionPane.showConfirmDialog(
                this,
                panel,
                "Assign Driver",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );

        if (result != JOptionPane.OK_OPTION) return;

        Driver selectedDriver = (Driver) driverBox.getSelectedItem();
        if (selectedDriver == null) {
            JOptionPane.showMessageDialog(this,
                    "No driver selected.",
                    "Validation Error",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        Shipment rowShipment = visibleShipments.get(row);

        // get shipment from controller
        Shipment target = shipmentController.getShipmentById(rowShipment.getShipmentId());
        if (target == null) {
            JOptionPane.showMessageDialog(this,
                    "Shipment not found.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        int active = 0;
        for (Shipment s : shipmentController.getAllShipments()) {
            if (selectedDriver.getLicenseNumber().equalsIgnoreCase(s.getDriverLicense())
                    && !"Delivered".equalsIgnoreCase(s.getStatus())
                    && !"Cancelled".equalsIgnoreCase(s.getStatus())) {
                active++;
            }
        }
        if (active >= selectedDriver.getVehicleCapacity()) {
            JOptionPane.showMessageDialog(this,
                    "This driver is already at capacity (" +
                            selectedDriver.getVehicleCapacity() + " packages).",
                    "Capacity Reached",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        target.setDriverLicense(selectedDriver.getLicenseNumber());
        target.setAssignedDriver(selectedDriver.getFullName());

     // If it's currently Paid, bump to Ready for Pickup once a driver is assigned
        if ("Paid".equalsIgnoreCase(target.getStatus())) {
            target.setStatus("Ready for Pickup");
        }

        // --- call controller so it talks to the DB ---
        boolean okDb = shipmentController.assignDriverToShipment(
                target.getShipmentId(),
                selectedDriver.getLicenseNumber(),   // driver_id in DB
                selectedDriver.getFullName()        // assigned_driver in DB
        );

        if (!okDb) {
            JOptionPane.showMessageDialog(this,
                    "Failed to assign driver in database.",
                    "Database Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Reload from DB and refresh the table
        shipmentController.reload();
        loadShipments();

        JOptionPane.showMessageDialog(this,
                "Driver assigned to shipment.",
                "Success",
                JOptionPane.INFORMATION_MESSAGE);

        loadShipments();
    }

    private void updateStatus(String status) {
        int row = table.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a shipment first.",
                    "No Selection",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        Shipment rowShipment = visibleShipments.get(row);
        int shipmentId = rowShipment.getShipmentId();

        // Work directly with file-backed list
        List<Shipment> all = shipmentController.getAllShipments();
        Shipment target = null;
        for (Shipment s : all) {
            if (s.getShipmentId() == shipmentId) {
                target = s;
                break;
            }
        }

        if (target == null) {
            JOptionPane.showMessageDialog(this,
                    "Shipment not found in storage.",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (target.getDriverLicense() == null || target.getDriverLicense().isBlank()) {
            JOptionPane.showMessageDialog(this,
                    "Assign a driver before updating the shipment status.",
                    "Driver Required",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        target.setStatus(status);
        shipmentController.updateShipment(target);

        JOptionPane.showMessageDialog(this,
                "Shipment status updated to \"" + status + "\".",
                "Status Updated",
                JOptionPane.INFORMATION_MESSAGE);

        loadShipments();
    }

    // ================= UTIL =================
    private String safe(String s) {
        return (s == null) ? "" : s;
    }
}
