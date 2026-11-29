package view.panel;

import controller.CustomerController;
import model.*;
import util.Format;
import view.SmartShipMainFrame;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * ClerkCustomersPanel  ("Customer Accounts")
 * -------------------
 * Tab 1 – Customers: search, see a customer's details and activity, suspend /
 *          re-activate the account, or give them a temporary password.
 * Tab 2 – Pre-Alerts: packages customers told us are coming; mark them
 *          Arrived or Collected.
 */
public class ClerkCustomersPanel extends JPanel {

    private final SmartShipMainFrame frame;
    private final CustomerController controller;

    private final DefaultTableModel customerModel = UI.model("Name", "TRN", "Phone", "Email", "Status", "Credit");
    private final JTable customerTable = UI.table(customerModel, "No customers found.");
    private final List<Customer> customers = new ArrayList<>();
    private final JTextField search = UI.searchField("Name, TRN, phone or email");
    private final JLabel details = new JLabel();
    private final JButton suspend = UI.dangerButton("Suspend account");
    private final JButton reset = UI.secondaryButton("Reset password");

    private final DefaultTableModel alertModel = UI.model("Customer", "Carrier", "Carrier tracking #", "Description", "Value (US$)", "Expected", "Status");
    private final JTable alertTable = UI.table(alertModel, "No pre-alerts.");
    private final List<PreAlert> alerts = new ArrayList<>();
    private final JComboBox<String> alertFilter = UI.combo(new String[]{"Awaiting or arrived", "All", PreAlert.AWAITING, PreAlert.ARRIVED, PreAlert.COLLECTED});

    public ClerkCustomersPanel(SmartShipMainFrame frame, Clerk clerk) {
        this.frame = frame;
        this.controller = frame.getCustomerController();
        setLayout(new BorderLayout());


        JTabbedPane tabs = UI.tabs();
        tabs.addTab("Customers", buildCustomersTab());
        tabs.addTab("Pre-Alerts", buildAlertsTab());

        add(UI.page(UI.header("Customer Accounts", "Help customers with their accounts and incoming packages."), tabs));
        loadCustomers();
        loadAlerts();
    }

    // ---------------- Customers ----------------
    private JComponent buildCustomersTab() {
        search.setColumns(24);
        search.addActionListener(e -> loadCustomers());
        JButton go = UI.secondaryButton("Search");
        go.addActionListener(e -> loadCustomers());
        customerTable.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showCustomer(); });
        suspend.addActionListener(e -> toggleSuspend());
        reset.addActionListener(e -> resetPassword());

        details.setVerticalAlignment(SwingConstants.TOP);
        details.setFont(Theme.regular(13));
        JPanel side = UI.card(new BorderLayout(0, 10));
        side.setPreferredSize(new Dimension(340, 0));
        side.add(UI.title("Customer details"), BorderLayout.NORTH);
        side.add(new JScrollPane(details) {{ setBorder(null); getViewport().setBackground(Theme.CARD); }}, BorderLayout.CENTER);
        JPanel btns = new JPanel(new GridLayout(2, 1, 0, 6));
        btns.setOpaque(false);
        btns.add(reset);
        btns.add(suspend);
        side.add(btns, BorderLayout.SOUTH);

        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.setOpaque(false);
        left.add(UI.toolbar(new JComponent[]{search, go}), BorderLayout.NORTH);
        left.add(UI.tableCard(customerTable), BorderLayout.CENTER);

        JPanel p = new JPanel(new BorderLayout(14, 0));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 0, 0, 0));
        p.add(left, BorderLayout.CENTER);
        p.add(side, BorderLayout.EAST);
        return p;
    }

    private void loadCustomers() {
        customerModel.setRowCount(0);
        customers.clear();
        String q = search.getText().trim().toLowerCase();
        for (Customer c : controller.getAllCustomers()) {
            String hay = (c.getUsername() + " " + c.getTrn() + " " + c.getPhone() + " " + c.getEmail()).toLowerCase();
            if (!q.isEmpty() && !hay.contains(q)) continue;
            customers.add(c);
            customerModel.addRow(new Object[]{c.getUsername(), c.getTrn(), c.getPhone(), c.getEmail(), c.getStatus(),
                    Format.money(c.getCreditBalance())});
        }
        showCustomer();
    }

    private Customer selectedCustomer() {
        int i = UI.selectedModelRow(customerTable);
        return i < 0 ? null : customers.get(i);
    }

    private void showCustomer() {
        Customer c = selectedCustomer();
        suspend.setEnabled(c != null);
        reset.setEnabled(c != null);
        if (c == null) {
            details.setText("<html><i>Select a customer.</i></html>");
            return;
        }
        suspend.setText(c.isActive() ? "Suspend account" : "Re-activate account");

        List<Shipment> ships = frame.getShipmentController().getShipmentsByCustomer(c);
        long active = ships.stream().filter(s -> !ShipmentStatus.isFinished(s.getStatus())).count();
        double owed = frame.getPaymentController().getPaymentsFor(c).stream()
                .filter(Payment::isUnpaid).mapToDouble(Payment::getAmount).sum();
        List<AuthorizedPickup> people = controller.getAuthorizedPickups(c);

        StringBuilder sb = new StringBuilder("<html><table cellpadding='2'>");
        sb.append(CustomerViewShipmentsPanel.row("Name", c.getUsername()));
        sb.append(CustomerViewShipmentsPanel.row("TRN", c.getTrn()));
        sb.append(CustomerViewShipmentsPanel.row("Phone", c.getPhone()));
        sb.append(CustomerViewShipmentsPanel.row("Email", c.getEmail()));
        sb.append(CustomerViewShipmentsPanel.row("Address", c.getAddressDisplay()));
        sb.append(CustomerViewShipmentsPanel.row("Pickup branch", c.getPickupLocation()));
        sb.append(CustomerViewShipmentsPanel.row("Status", c.getStatus()));
        sb.append(CustomerViewShipmentsPanel.row("Shipments", ships.size() + " (" + active + " active)"));
        sb.append(CustomerViewShipmentsPanel.row("Owes", Format.money(owed)));
        sb.append(CustomerViewShipmentsPanel.row("Store credit", Format.money(c.getCreditBalance())));
        sb.append("</table><br><b>Authorized pickup</b><br>");
        if (people.isEmpty()) sb.append("<i>None</i>");
        for (AuthorizedPickup p : people) sb.append("• ").append(p.getFullName()).append(" (").append(p.getRelationship()).append(")<br>");
        sb.append("</html>");
        details.setText(sb.toString());
    }

    private void toggleSuspend() {
        Customer c = selectedCustomer();
        if (c == null) return;
        String newStatus = c.isActive() ? Customer.STATUS_SUSPENDED : Customer.STATUS_ACTIVE;
        if (!UI.confirm(this, (c.isActive() ? "Suspend " : "Re-activate ") + c.getUsername() + "'s account?"
                + (c.isActive() ? "\nThey will not be able to log in." : ""))) return;
        String err = controller.setStatus(c, newStatus);
        if (err != null) UI.warn(this, err);
        loadCustomers();
    }

    private void resetPassword() {
        Customer c = selectedCustomer();
        if (c == null) return;
        if (!UI.confirm(this, "Give " + c.getUsername() + " a new temporary password?\n"
                + "Only do this after checking their ID.")) return;
        String temp = controller.resetPassword(c);
        if (temp == null) { UI.error(this, "Could not reset the password."); return; }
        UI.info(this, "Temporary password for " + c.getUsername() + ":\n\n      " + temp
                + "\n\nAsk the customer to change it under My Profile → Security.");
    }

    // ---------------- Pre-alerts ----------------
    private JComponent buildAlertsTab() {
        alertFilter.addActionListener(e -> loadAlerts());
        JButton arrived = UI.primaryButton("Mark arrived");
        JButton collected = UI.secondaryButton("Mark collected");
        arrived.addActionListener(e -> setAlertStatus(PreAlert.ARRIVED));
        collected.addActionListener(e -> setAlertStatus(PreAlert.COLLECTED));

        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 0, 0, 0));
        p.add(UI.toolbar(new JComponent[]{UI.filter("Show", alertFilter)}), BorderLayout.NORTH);
        p.add(UI.tableCard(alertTable), BorderLayout.CENTER);
        p.add(UI.rowRight(arrived, collected), BorderLayout.SOUTH);
        return p;
    }

    private void loadAlerts() {
        alertModel.setRowCount(0);
        alerts.clear();
        String f = (String) alertFilter.getSelectedItem();
        for (PreAlert a : controller.getAllPreAlerts()) {
            if ("Awaiting or arrived".equals(f) && PreAlert.COLLECTED.equals(a.getStatus())) continue;
            if (!"All".equals(f) && !"Awaiting or arrived".equals(f) && !f.equals(a.getStatus())) continue;
            alerts.add(a);
            alertModel.addRow(new Object[]{a.getCustomerName(), a.getCarrier(), a.getCarrierTracking(), a.getDescription(),
                    String.format("%,.2f", a.getDeclaredValue()),
                    a.getExpectedDate() == null ? "—" : a.getExpectedDate().toString(), a.getStatus()});
        }
    }

    private void setAlertStatus(String status) {
        int i = UI.selectedModelRow(alertTable);
        if (i < 0) { UI.warn(this, "Select a pre-alert first."); return; }
        String err = controller.setPreAlertStatus(alerts.get(i), status);
        if (err != null) UI.warn(this, err);
        loadAlerts();
    }
}
