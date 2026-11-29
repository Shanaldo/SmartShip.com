package view.panel;

import controller.DriverController;
import model.Driver;
import model.Shipment;
import model.ShipmentStatus;
import view.SmartShipMainFrame;
import view.util.ChangePasswordDialog;
import view.util.StatusTimeline;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * DriverDashboardPanel
 * --------------------
 * The driver's screen. Shipments assigned to them appear under My Deliveries;
 * they press "Start delivery" (→ In Transit) and "Mark delivered" (→ Delivered).
 * Every update is written to the database immediately (the original version
 * only saved it to shipments.txt, so it was lost on the next reload).
 */
public class DriverDashboardPanel extends JPanel {

    private final SmartShipMainFrame frame;
    private final DriverController drivers;
    private Driver driver;

    private final DefaultTableModel activeModel = UI.model("Tracking #", "Customer", "Pickup from", "Deliver to", "Recipient phone", "Weight", "Status");
    private final JTable activeTable = UI.table(activeModel, "No deliveries assigned to you right now.");
    private final List<Shipment> activeRows = new ArrayList<>();
    private final DefaultTableModel historyModel = UI.model("Tracking #", "Recipient", "Deliver to", "Zone", "Status");
    private final StatusTimeline timeline = new StatusTimeline();
    private final JButton step = UI.primaryButton("Start delivery");
    private final JLabel load = new JLabel(), deliveredCount = new JLabel(), dutyStatus = new JLabel();
    private final JButton dutyToggle = UI.headerButton("Go off duty");

    public DriverDashboardPanel(SmartShipMainFrame frame, Driver driver) {
        this.frame = frame;
        this.drivers = frame.getDriverController();
        this.driver = driver;
        setLayout(new BorderLayout());

        JButton refresh = UI.headerButton("Refresh");
        refresh.addActionListener(e -> load());
        dutyToggle.addActionListener(e -> toggleDuty());

        JPanel tiles = new JPanel(new GridLayout(1, 3, 14, 0));
        tiles.setOpaque(false);
        tiles.add(UI.statTile("Vehicle load", load, driver.getVehicleType(), Theme.PRIMARY));
        tiles.add(UI.statTile("Delivered", deliveredCount, "All time", Theme.SUCCESS));
        tiles.add(UI.statTile("Status", dutyStatus, "Off duty = no new assignments", Theme.INFO));

        JTabbedPane tabs = UI.tabs();
        tabs.addTab("My Deliveries", buildActiveTab());
        tabs.addTab("History", buildHistoryTab());
        tabs.addTab("My Profile", buildProfileTab());

        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setOpaque(false);
        content.add(tiles, BorderLayout.NORTH);
        content.add(tabs, BorderLayout.CENTER);

        add(UI.page(UI.header("Welcome, " + driver.getFullName(), "Driver  •  Licence " + driver.getLicenseNumber(),
                dutyToggle, refresh), content));
        load();
    }

    private JComponent buildActiveTab() {
        activeTable.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) updateStep(); });
        step.addActionListener(e -> advance());

        JPanel bottom = UI.card(new BorderLayout(0, 8));
        bottom.add(timeline, BorderLayout.CENTER);
        bottom.add(UI.rowRight(step), BorderLayout.SOUTH);

        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 0, 0, 0));
        p.add(UI.tableCard(activeTable), BorderLayout.CENTER);
        p.add(bottom, BorderLayout.SOUTH);
        return p;
    }

    private JComponent buildHistoryTab() {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 0, 0, 0));
        p.add(UI.tableCard(UI.table(historyModel, "No completed deliveries yet.")));
        return p;
    }

    private JComponent buildProfileTab() {
        JPanel card = UI.card(new BorderLayout(0, 12));
        card.add(UI.title("My details"), BorderLayout.NORTH);
        card.add(UI.label("<html><table cellpadding='3'>"
                + CustomerViewShipmentsPanel.row("Name", driver.getFullName())
                + CustomerViewShipmentsPanel.row("Licence # (login)", driver.getLicenseNumber())
                + CustomerViewShipmentsPanel.row("Phone", driver.getPhoneNumber())
                + CustomerViewShipmentsPanel.row("Vehicle", driver.getVehicleType() + ", " + driver.getVehicleCapacity() + " packages")
                + "</table><br>To change these details, please ask a manager.</html>"), BorderLayout.CENTER);
        JButton pw = UI.primaryButton("Change password");
        pw.addActionListener(e -> ChangePasswordDialog.show(this, false, (cur, nw) -> drivers.changePassword(driver, cur, nw)));
        card.add(UI.row(pw), BorderLayout.SOUTH);

        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 0, 0, 0));
        p.add(card, BorderLayout.NORTH);
        return p;
    }

    // ---------------- Data ----------------
    private void load() {
        Driver fresh = drivers.findByLicence(driver.getLicenseNumber());
        if (fresh != null) {
            fresh.setPassword(driver.getPassword());
            driver = fresh;
        }

        activeModel.setRowCount(0);
        activeRows.clear();
        historyModel.setRowCount(0);
        int delivered = 0;
        for (Shipment s : frame.getShipmentController().getShipmentsByDriver(driver.getLicenseNumber())) {
            if (ShipmentStatus.isActiveForDriver(s.getStatus())) {
                activeRows.add(s);
                activeModel.addRow(new Object[]{s.getTrackingNumber(), s.getCustomerName(), s.getSenderAddress(),
                        s.getRecipientAddress(), s.getRecipientPhone(), String.format("%.2f kg", s.getWeight()), s.getStatus()});
            } else {
                if (ShipmentStatus.DELIVERED.equals(s.getStatus())) delivered++;
                historyModel.addRow(new Object[]{s.getTrackingNumber(), s.getRecipientName(), s.getRecipientAddress(),
                        s.getZone(), s.getStatus()});
            }
        }
        load.setText(activeRows.size() + " / " + driver.getVehicleCapacity());
        deliveredCount.setText(String.valueOf(delivered));
        boolean onDuty = Driver.STATUS_AVAILABLE.equals(driver.getStatus());
        dutyStatus.setText(onDuty ? "On duty" : "Off duty");
        dutyStatus.setForeground(onDuty ? Theme.SUCCESS : Theme.DANGER);
        dutyToggle.setText(onDuty ? "Go off duty" : "Go on duty");
        updateStep();
    }

    private Shipment selected() {
        int i = UI.selectedModelRow(activeTable);
        return i < 0 ? null : activeRows.get(i);
    }

    private void updateStep() {
        Shipment s = selected();
        timeline.setStatus(s == null ? null : s.getStatus());
        String next = s == null ? null : ShipmentStatus.nextDriverStep(s.getStatus());
        step.setEnabled(next != null);
        step.setText(ShipmentStatus.DELIVERED.equals(next) ? "Mark delivered" : "Start delivery");
    }

    private void advance() {
        Shipment s = selected();
        if (s == null) return;
        String next = ShipmentStatus.nextDriverStep(s.getStatus());
        String question = ShipmentStatus.IN_TRANSIT.equals(next)
                ? "Collected " + s.getTrackingNumber() + " and starting the delivery?"
                : "Delivered " + s.getTrackingNumber() + " to " + s.getRecipientName() + "?";
        if (!UI.confirm(this, question)) return;
        String err = frame.getShipmentController().advanceAsDriver(s, driver);
        if (err != null) UI.warn(this, err);
        load();
    }

    private void toggleDuty() {
        boolean onDuty = Driver.STATUS_AVAILABLE.equals(driver.getStatus());
        String err = drivers.setDutyStatus(driver, onDuty ? Driver.STATUS_OFF_DUTY : Driver.STATUS_AVAILABLE);
        if (err != null) UI.warn(this, err);
        load();
        if (err == null) UI.info(this, onDuty ? "You're off duty – you won't get new deliveries."
                                              : "You're on duty and can receive deliveries.");
    }
}
