package view.panel;

import model.Clerk;
import model.Payment;
import model.Shipment;
import util.Format;
import view.SmartShipMainFrame;
import view.util.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ClerkInvoicePanel
 * -----------------
 * Every invoice in the system (from the payments table) with filters and a
 * "View" button to reprint it. Amounts here always match what the customer
 * sees, because both screens read the same database rows.
 */
public class ClerkInvoicePanel extends JPanel {

    private final SmartShipMainFrame frame;
    private final DefaultTableModel model = UI.modelWithButton(7,
            "Invoice #", "Customer", "TRN", "Shipment", "Zone", "Amount", "Status", "");
    private final JTable table = UI.table(model, "No invoices match.");
    private final List<Payment> rows = new ArrayList<>();
    private final Map<String, Shipment> shipments = new HashMap<>();
    private final JComboBox<String> filter = UI.combo(new String[]{"All", "Unpaid", "Paid", "Void"});
    private final JTextField search = UI.searchField("Shipment ID, TRN or name");
    private final JLabel totals = UI.label(" ");

    public ClerkInvoicePanel(SmartShipMainFrame frame, Clerk clerk) {
        this.frame = frame;
        setLayout(new BorderLayout());

        JButton refresh = UI.headerButton("Refresh");
        refresh.addActionListener(e -> load());

        new ButtonColumn(table, 7, this::view);
        filter.addActionListener(e -> load());
        search.setColumns(20);
        search.addActionListener(e -> load());
        JButton go = UI.secondaryButton("Search");
        go.addActionListener(e -> load());
        totals.setFont(Theme.bold(13));

        JPanel top = UI.toolbar(new JComponent[]{UI.filter("Status", filter), search, go}, totals);

        JPanel content = new JPanel(new BorderLayout(0, 8));
        content.setOpaque(false);
        content.add(top, BorderLayout.NORTH);
        content.add(UI.tableCard(table), BorderLayout.CENTER);
        add(UI.page(UI.header("Invoices", "Search and reprint invoices.", refresh), content));
        load();
    }

    private void load() {
        shipments.clear();
        for (Shipment s : frame.getShipmentController().getAllShipments()) shipments.put(String.valueOf(s.getShipmentId()), s);
        model.setRowCount(0);
        rows.clear();
        String f = (String) filter.getSelectedItem();
        String q = search.getText().trim().toLowerCase();
        double sum = 0;
        for (Payment p : frame.getPaymentController().getAllPayments()) {
            Shipment s = shipments.get(p.getShipmentId());
            String status = p.getDisplayStatus();
            if (!"All".equals(f) && !f.equalsIgnoreCase(status)) continue;
            String name = s == null ? "" : s.getCustomerName();
            if (!q.isEmpty() && !(Format.safe(p.getShipmentId()).equals(q) || Format.safe(p.getCustomerTrn()).contains(q)
                    || name.toLowerCase().contains(q))) continue;
            rows.add(p);
            sum += p.getAmount();
            model.addRow(new Object[]{"INV-" + String.format("%05d", p.getPaymentId()), Format.orDash(name), p.getCustomerTrn(),
                    p.getShipmentId(), s == null ? "—" : s.getZone(), Format.money(p.getAmount()), status, "View"});
        }
        totals.setText(rows.size() + " invoice(s)  •  " + Format.money(sum));
    }

    private void view(int row) {
        Shipment s = shipments.get(rows.get(row).getShipmentId());
        if (s == null) { UI.warn(this, "The shipment for this invoice could not be found."); return; }
        DocumentViewer.show(this, "Invoice – " + s.getTrackingNumber(), frame.getPaymentController().getInvoiceText(s),
                "Invoice_" + s.getTrackingNumber() + ".txt");
    }
}
