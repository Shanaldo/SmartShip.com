package view.panel;

import model.Driver;
import model.Manager;
import model.Shipment;
import model.ShipmentStatus;
import util.Format;
import view.SmartShipMainFrame;
import view.util.DocumentViewer;
import view.util.UI;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * ManagerShipmentsPanel
 * ---------------------
 * Every shipment in the system with search and filters. Managers can
 * override a status (except Paid, which only a payment can set), assign or
 * change the driver, and cancel unpaid shipments.
 */
public class ManagerShipmentsPanel extends JPanel {

    private final SmartShipMainFrame frame;
    private final DefaultTableModel model = UI.model("ID", "Tracking #", "Customer", "Recipient", "Zone", "Status", "Driver", "Paid", "Created");
    private final JTable table = UI.table(model, "No shipments match.");
    private final List<Shipment> rows = new ArrayList<>();
    private final JComboBox<String> statusFilter;
    private final JTextField search = UI.searchField("Tracking #, customer, recipient or driver");
    private final JLabel count = UI.muted(" ");

    public ManagerShipmentsPanel(SmartShipMainFrame frame, Manager manager) {
        this.frame = frame;
        setLayout(new BorderLayout());

        List<String> st = new ArrayList<>(List.of("All"));
        st.addAll(ShipmentStatus.ALL);
        statusFilter = UI.combo(st.toArray(new String[0]));

        JButton refresh = UI.headerButton("Refresh");
        refresh.addActionListener(e -> load());

        statusFilter.addActionListener(e -> load());
        search.setColumns(26);
        search.addActionListener(e -> load());
        JButton go = UI.secondaryButton("Search");
        go.addActionListener(e -> load());

        JButton status = UI.primaryButton("Change status");
        JButton driver = UI.primaryButton("Assign driver");
        JButton invoice = UI.secondaryButton("View invoice");
        status.addActionListener(e -> changeStatus());
        driver.addActionListener(e -> assignDriver());
        invoice.addActionListener(e -> viewInvoice());

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.setOpaque(false);
        bottom.add(count, BorderLayout.WEST);
        bottom.add(UI.rowRight(invoice, driver, status), BorderLayout.EAST);

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setOpaque(false);
        content.add(UI.toolbar(new JComponent[]{UI.filter("Status", statusFilter), search, go}), BorderLayout.NORTH);
        content.add(UI.tableCard(table), BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);

        add(UI.page(UI.header("All Shipments", "Search, override statuses and dispatch.", refresh), content));
        load();
    }

    private void load() {
        model.setRowCount(0);
        rows.clear();
        String st = (String) statusFilter.getSelectedItem();
        String q = search.getText().trim().toLowerCase();
        for (Shipment s : frame.getShipmentController().getAllShipments()) {
            if (!"All".equals(st) && !st.equals(s.getStatus())) continue;
            String hay = (Format.safe(s.getTrackingNumber()) + " " + s.getCustomerName() + " " + s.getCustomerTrn() + " "
                    + Format.safe(s.getRecipientName()) + " " + Format.safe(s.getAssignedDriver())).toLowerCase();
            if (!q.isEmpty() && !hay.contains(q)) continue;
            rows.add(s);
            model.addRow(new Object[]{s.getShipmentId(), s.getTrackingNumber(), s.getCustomerName(), s.getRecipientName(),
                    s.getZone(), s.getStatus(),
                    s.hasDriver() ? s.getAssignedDriver() + " (" + s.getDriverLicense() + ")" : "—",
                    s.getAmountPaid() > 0 ? Format.money(s.getAmountPaid()) : "—", Format.date(s.getCreatedDate())});
        }
        count.setText(rows.size() + " shipment(s)");
    }

    private Shipment selected() {
        int i = UI.selectedModelRow(table);
        if (i < 0) { UI.warn(this, "Select a shipment first."); return null; }
        return rows.get(i);
    }

    private void changeStatus() {
        Shipment s = selected();
        if (s == null) return;
        JComboBox<String> box = UI.combo(ShipmentStatus.ALL.stream()
                .filter(x -> !ShipmentStatus.PAID.equals(x)).toArray(String[]::new));
        box.setSelectedItem(s.getStatus());
        UI.Form f = new UI.Form()
                .addWide(UI.label("Shipment " + s.getTrackingNumber() + " is currently \"" + s.getStatus() + "\"."))
                .add("New status", box)
                .addWide(UI.muted("\"Paid\" is set automatically when a payment is recorded."));
        if (!UI.formDialog(this, "Change status", f.panel())) return;
        String err = frame.getShipmentController().setStatusAsManager(s, (String) box.getSelectedItem());
        if (err != null) UI.warn(this, err);
        load();
    }

    private void assignDriver() {
        Shipment s = selected();
        if (s == null) return;
        if (!ShipmentStatus.canAssignDriver(s.getStatus())) {
            UI.warn(this, "Only paid shipments (or ones waiting for pickup) can be given to a driver.");
            return;
        }
        Driver d = ClerkTrackShipmentPanel.pickDriver(this, frame);
        if (d == null) return;
        String err = frame.getShipmentController().assignDriver(s, d);
        if (err != null) UI.warn(this, err);
        load();
    }

    private void viewInvoice() {
        Shipment s = selected();
        if (s == null) return;
        if (frame.getPaymentController().getInvoice(s) == null) { UI.info(this, "No invoice has been issued for this shipment yet."); return; }
        DocumentViewer.show(this, "Invoice – " + s.getTrackingNumber(), frame.getPaymentController().getInvoiceText(s),
                "Invoice_" + s.getTrackingNumber() + ".txt");
    }
}
