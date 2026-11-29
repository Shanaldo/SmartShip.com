package view.panel;

import controller.PaymentController;
import controller.ShipmentController;
import model.Clerk;
import model.Shipment;
import model.ShipmentStatus;
import util.Format;
import view.SmartShipMainFrame;
import view.util.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * ClerkManageShipmentPanel
 * ------------------------
 * Warehouse work: move shipments Pending → Received → Processing → Processed.
 * Reaching Processed issues the customer's invoice automatically.
 */
public class ClerkManageShipmentPanel extends JPanel {

    private final SmartShipMainFrame frame;
    private final DefaultTableModel model =
            UI.model("ID", "Tracking #", "Customer", "Recipient", "Zone", "Weight", "Type", "Status", "Price");
    private final JTable table = UI.table(model, "No shipments match these filters.");
    private final List<Shipment> rows = new ArrayList<>();

    private final JComboBox<String> statusFilter;
    private final JComboBox<String> zoneFilter;
    private final JTextField search = UI.searchField("Tracking #, customer or TRN");
    private final JButton advance = UI.primaryButton("Advance status");
    private final JLabel nextStep = UI.muted(" ");

    public ClerkManageShipmentPanel(SmartShipMainFrame frame, Clerk clerk) {
        this.frame = frame;
        setLayout(new BorderLayout());

        List<String> statuses = new ArrayList<>(List.of("Needs processing", "All"));
        statuses.addAll(ShipmentStatus.ALL);
        statusFilter = UI.combo(statuses.toArray(new String[0]));
        List<String> zones = new ArrayList<>(List.of("All zones"));
        zones.addAll(List.of(ShipmentController.ZONES));
        zoneFilter = UI.combo(zones.toArray(new String[0]));

        JButton refresh = UI.headerButton("Refresh");
        refresh.addActionListener(e -> load());

        statusFilter.addActionListener(e -> load());
        zoneFilter.addActionListener(e -> load());
        search.addActionListener(e -> load());
        search.setColumns(20);
        JButton go = UI.secondaryButton("Search");
        go.addActionListener(e -> load());

        JButton invoice = UI.secondaryButton("View invoice");
        JButton cancel = UI.dangerButton("Cancel shipment");
        advance.addActionListener(e -> advanceSelected());
        invoice.addActionListener(e -> viewInvoice());
        cancel.addActionListener(e -> cancelSelected());
        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) updateButtons(); });

        JPanel filters = UI.toolbar(new JComponent[]{UI.filter("Status", statusFilter), UI.filter("Zone", zoneFilter), search, go});
        JPanel actions = new JPanel(new BorderLayout());
        actions.setOpaque(false);
        actions.add(nextStep, BorderLayout.WEST);
        actions.add(UI.rowRight(invoice, cancel, advance), BorderLayout.EAST);

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setOpaque(false);
        content.add(filters, BorderLayout.NORTH);
        content.add(UI.tableCard(table), BorderLayout.CENTER);
        content.add(actions, BorderLayout.SOUTH);

        add(UI.page(UI.header("Process Shipments", "Move packages through the warehouse. Processed = invoice issued.", refresh), content));
        load();
    }

    private void load() {
        model.setRowCount(0);
        rows.clear();
        String st = (String) statusFilter.getSelectedItem();
        String zone = (String) zoneFilter.getSelectedItem();
        String q = search.getText().trim().toLowerCase();

        for (Shipment s : frame.getShipmentController().getAllShipments()) {
            if ("Needs processing".equals(st) && ShipmentStatus.nextWarehouseStep(s.getStatus()) == null) continue;
            if (!"Needs processing".equals(st) && !"All".equals(st) && !st.equals(s.getStatus())) continue;
            if (!"All zones".equals(zone) && !zone.equals(s.getZone())) continue;
            if (!q.isEmpty() && !(Format.safe(s.getTrackingNumber()).toLowerCase().contains(q)
                    || s.getCustomerName().toLowerCase().contains(q) || s.getCustomerTrn().contains(q))) continue;
            rows.add(s);
            model.addRow(new Object[]{s.getShipmentId(), s.getTrackingNumber(), s.getCustomerName(), s.getRecipientName(),
                    s.getZone(), String.format("%.2f kg", s.getWeight()), s.getType(), s.getStatus(),
                    Format.money(PaymentController.quote(s))});
        }
        updateButtons();
    }

    private Shipment selected() {
        int i = UI.selectedModelRow(table);
        return i < 0 ? null : rows.get(i);
    }

    private void updateButtons() {
        Shipment s = selected();
        String next = s == null ? null : ShipmentStatus.nextWarehouseStep(s.getStatus());
        advance.setEnabled(next != null);
        advance.setText(next == null ? "Advance status" : "Mark as " + next);
        if (s == null) nextStep.setText("Select a shipment.");
        else if (next == null) nextStep.setText(s.getTrackingNumber() + " is " + s.getStatus() + " – nothing left to do in the warehouse.");
        else nextStep.setText(s.getTrackingNumber() + ":  " + s.getStatus() + "  →  " + next
                + (ShipmentStatus.PROCESSED.equals(next) ? "  (issues the invoice)" : ""));
    }

    private void advanceSelected() {
        Shipment s = selected();
        if (s == null) return;
        String next = ShipmentStatus.nextWarehouseStep(s.getStatus());
        if (!UI.confirm(this, "Mark " + s.getTrackingNumber() + " as \"" + next + "\"?")) return;
        String err = frame.getShipmentController().advanceWarehouseStatus(s);
        if (err != null) { UI.warn(this, err); return; }
        if (ShipmentStatus.PROCESSED.equals(next)) {
            UI.info(this, "Invoice issued to " + s.getCustomerName() + " for " + Format.money(PaymentController.quote(s)) + ".");
        }
        int keep = s.getShipmentId();
        load();
        reselect(keep);
    }

    private void reselect(int shipmentId) {
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i).getShipmentId() == shipmentId) {
                int v = table.convertRowIndexToView(i);
                table.setRowSelectionInterval(v, v);
                return;
            }
        }
    }

    private void viewInvoice() {
        Shipment s = selected();
        if (s == null) { UI.warn(this, "Select a shipment first."); return; }
        if (frame.getPaymentController().getInvoice(s) == null) {
            UI.info(this, "No invoice yet – it is issued when the shipment is marked Processed.");
            return;
        }
        DocumentViewer.show(this, "Invoice – " + s.getTrackingNumber(), frame.getPaymentController().getInvoiceText(s),
                "Invoice_" + s.getTrackingNumber() + ".txt");
    }

    private void cancelSelected() {
        Shipment s = selected();
        if (s == null) { UI.warn(this, "Select a shipment first."); return; }
        if (!UI.confirm(this, "Cancel shipment " + s.getTrackingNumber() + "? Any unpaid invoice will be voided.")) return;
        String err = frame.getShipmentController().cancel(s);
        if (err != null) UI.warn(this, err);
        load();
    }
}
