package view.panel;

import controller.DriverController;
import model.Driver;
import model.Manager;
import model.Shipment;
import view.SmartShipMainFrame;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * ManagerDriversPanel  ("Drivers & Vehicles")
 * -------------------
 * Add, edit and remove drivers. The right-hand side lists the packages the
 * selected driver is carrying right now (worked out from the shipment table).
 */
public class ManagerDriversPanel extends JPanel {

    private final SmartShipMainFrame frame;
    private final DriverController controller;
    private final DefaultTableModel model = UI.model("Name", "Licence #", "Phone", "Vehicle", "Load", "Status");
    private final JTable table = UI.table(model, "No drivers yet. Click \"Add driver\".");
    private final List<Driver> rows = new ArrayList<>();
    private final JTextField search = UI.searchField("Name, licence or phone");
    private final DefaultListModel<String> packages = new DefaultListModel<>();
    private final JLabel packagesTitle = UI.title("Current packages");

    public ManagerDriversPanel(SmartShipMainFrame frame, Manager manager) {
        this.frame = frame;
        this.controller = frame.getDriverController();
        setLayout(new BorderLayout());


        search.setColumns(22);
        search.addActionListener(e -> load());
        JButton go = UI.secondaryButton("Search");
        go.addActionListener(e -> load());
        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showPackages(); });

        JButton add = UI.primaryButton("Add driver");
        JButton edit = UI.secondaryButton("Edit");
        JButton reset = UI.secondaryButton("Reset password");
        JButton remove = UI.dangerButton("Remove");
        add.addActionListener(e -> addDriver());
        edit.addActionListener(e -> editDriver());
        reset.addActionListener(e -> resetPassword());
        remove.addActionListener(e -> removeDriver());

        JList<String> list = new JList<>(packages);
        list.setFont(Theme.mono(13));
        JPanel side = UI.card(new BorderLayout(0, 8));
        side.setPreferredSize(new Dimension(300, 0));
        side.add(packagesTitle, BorderLayout.NORTH);
        side.add(new JScrollPane(list), BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(14, 0));
        center.setOpaque(false);
        center.add(UI.tableCard(table), BorderLayout.CENTER);
        center.add(side, BorderLayout.EAST);

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setOpaque(false);
        content.add(UI.toolbar(new JComponent[]{search, go}), BorderLayout.NORTH);
        content.add(center, BorderLayout.CENTER);
        content.add(UI.rowRight(remove, reset, edit, add), BorderLayout.SOUTH);

        add(UI.page(UI.header("Drivers & Vehicles", "New drivers log in with their licence # and the password driver123."), content));
        load();
    }

    private void load() {
        model.setRowCount(0);
        rows.clear();
        String q = search.getText().trim().toLowerCase();
        for (Driver d : controller.getAllDrivers()) {
            String hay = (d.getFullName() + " " + d.getLicenseNumber() + " " + d.getPhoneNumber()).toLowerCase();
            if (!q.isEmpty() && !hay.contains(q)) continue;
            rows.add(d);
            model.addRow(new Object[]{d.getFullName(), d.getLicenseNumber(), d.getPhoneNumber(), d.getVehicleType(),
                    d.getNumOfPackages() + " / " + d.getVehicleCapacity(), d.getDisplayStatus()});
        }
        showPackages();
    }

    private Driver selected() {
        int i = UI.selectedModelRow(table);
        return i < 0 ? null : rows.get(i);
    }

    private void showPackages() {
        packages.clear();
        Driver d = selected();
        if (d == null) {
            packagesTitle.setText("Current packages");
            packages.addElement("Select a driver.");
            return;
        }
        packagesTitle.setText(d.getFname() + "'s packages (" + d.getNumOfPackages() + ")");
        List<Shipment> active = frame.getShipmentController().getActiveForDriver(d.getLicenseNumber());
        if (active.isEmpty()) packages.addElement("No packages right now.");
        for (Shipment s : active) packages.addElement(s.getTrackingNumber() + "  " + s.getStatus());
    }

    // ---------------- Driver form ----------------

    /** Shows the add/edit form. Returns true once saved. */
    private boolean showForm(Driver existing) {
        boolean isNew = existing == null;
        JTextField fname = UI.field("e.g. John");
        JTextField lname = UI.field("e.g. Brown");
        JTextField licence = UI.field("e.g. 1234AB");
        JTextField phone = UI.field("876-555-1234");
        JComboBox<String> vehicle = UI.combo(DriverController.VEHICLE_TYPES);
        JSpinner capacity = new JSpinner(new SpinnerNumberModel(50, 1, 200, 1));
        JComboBox<String> status = UI.combo(DriverController.STATUSES);
        CustomerSignupPanel.limit(phone, "[\\d-]{0,12}");

        if (!isNew) {
            fname.setText(existing.getFname());
            lname.setText(existing.getLname());
            licence.setText(existing.getLicenseNumber());
            licence.setEditable(false);          // licence is the driver's ID
            phone.setText(existing.getPhoneNumber());
            vehicle.setSelectedItem(existing.getVehicleType());
            capacity.setValue(Math.max(1, existing.getVehicleCapacity()));
            status.setSelectedItem(existing.getStatus());
        }
        Runnable syncCapacity = () -> {
            int def = Driver.defaultCapacity((String) vehicle.getSelectedItem());
            capacity.setEnabled(def < 0);        // only "Other" is typed in by hand
            if (def >= 0) capacity.setValue(def);
        };
        vehicle.addActionListener(e -> syncCapacity.run());
        syncCapacity.run();
        if (!isNew && Driver.defaultCapacity(existing.getVehicleType()) < 0) capacity.setValue(Math.max(1, existing.getVehicleCapacity()));

        UI.Form f = new UI.Form().add("First name", fname).add("Last name", lname).add("Licence #", licence)
                .add("Phone", phone).add("Vehicle", vehicle).add("Capacity (packages)", capacity).add("Status", status);
        if (isNew) f.addWide(UI.muted("Starting password: driver123 (they must change it at first login)."));

        while (UI.formDialog(this, isNew ? "Add driver" : "Edit driver", f.panel())) {
            Driver d = new Driver(fname.getText().trim(), lname.getText().trim(), licence.getText().trim().toUpperCase(),
                    phone.getText().trim(), (String) vehicle.getSelectedItem());
            d.setVehicleCapacity((Integer) capacity.getValue());
            d.setStatus((String) status.getSelectedItem());
            String err = isNew ? controller.addDriver(d) : controller.updateDriver(d);
            if (err == null) return true;
            UI.warn(this, err);
        }
        return false;
    }

    private void addDriver() {
        if (showForm(null)) load();
    }

    private void editDriver() {
        Driver d = selected();
        if (d == null) { UI.warn(this, "Select a driver first."); return; }
        if (showForm(d)) load();
    }

    private void resetPassword() {
        Driver d = selected();
        if (d == null) { UI.warn(this, "Select a driver first."); return; }
        if (!UI.confirm(this, "Reset " + d.getFullName() + "'s password to driver123?")) return;
        String err = controller.resetPassword(d);
        if (err != null) UI.warn(this, err);
        else UI.info(this, "Password reset. " + d.getFname() + " will be asked to choose a new one at next login.");
    }

    private void removeDriver() {
        Driver d = selected();
        if (d == null) { UI.warn(this, "Select a driver first."); return; }
        if (!UI.confirm(this, "Remove " + d.getFullName() + "?\nPackages waiting for pickup will go back to the dispatch list.")) return;
        String err = controller.removeDriver(d);
        if (err != null) UI.warn(this, err);
        load();
    }
}
