package view.panel;

import model.Clerk;
import model.Customer;
import model.Payment;
import model.Shipment;
import util.Format;
import view.SmartShipMainFrame;
import view.util.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * ClerkManagePaymentPanel
 * -----------------------
 * The counter: find a customer's unpaid invoice, take payment by cash, card
 * or their store credit, and print the receipt. The History tab lists all
 * completed payments.
 */
public class ClerkManagePaymentPanel extends JPanel {

    private final SmartShipMainFrame frame;

    private final DefaultTableModel unpaidModel = UI.model("Invoice #", "Customer", "TRN", "Shipment", "Tracking #", "Amount", "Issued");
    private final JTable unpaidTable = UI.table(unpaidModel, "No unpaid invoices. ✓");
    private final List<Payment> unpaidRows = new ArrayList<>();

    private final DefaultTableModel paidModel = UI.modelWithButton(6, "Receipt #", "Customer", "TRN", "Shipment", "Amount", "Method", "");
    private final JTable paidTable = UI.table(paidModel, "No payments yet.");
    private final List<Payment> paidRows = new ArrayList<>();

    private final Map<String, Shipment> shipments = new HashMap<>();
    private final JTextField search = UI.searchField("TRN, name or tracking #");

    public ClerkManagePaymentPanel(SmartShipMainFrame frame, Clerk clerk) {
        this.frame = frame;
        setLayout(new BorderLayout());

        JButton refresh = UI.headerButton("Refresh");
        refresh.addActionListener(e -> load());

        search.setColumns(22);
        search.addActionListener(e -> load());
        JButton go = UI.secondaryButton("Search");
        JButton clear = UI.secondaryButton("Clear");
        go.addActionListener(e -> load());
        clear.addActionListener(e -> { search.setText(""); load(); });

        JButton take = UI.primaryButton("Take payment");
        take.addActionListener(e -> takePayment());
        unpaidTable.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { if (e.getClickCount() == 2) takePayment(); }
        });

        JPanel unpaidTab = new JPanel(new BorderLayout(0, 8));
        unpaidTab.setOpaque(false);
        unpaidTab.setBorder(new EmptyBorder(10, 0, 0, 0));
        unpaidTab.add(UI.tableCard(unpaidTable), BorderLayout.CENTER);
        unpaidTab.add(UI.rowRight(UI.muted("Tip: double-click an invoice to take payment."), take), BorderLayout.SOUTH);

        new ButtonColumn(paidTable, 6, this::viewReceipt);
        JPanel paidTab = new JPanel(new BorderLayout());
        paidTab.setOpaque(false);
        paidTab.setBorder(new EmptyBorder(10, 0, 0, 0));
        paidTab.add(UI.tableCard(paidTable));

        JTabbedPane tabs = UI.tabs();
        tabs.addTab("Unpaid invoices", unpaidTab);
        tabs.addTab("Payment history", paidTab);

        JPanel content = new JPanel(new BorderLayout(0, 6));
        content.setOpaque(false);
        content.add(UI.toolbar(new JComponent[]{search, go, clear}), BorderLayout.NORTH);
        content.add(tabs, BorderLayout.CENTER);

        add(UI.page(UI.header("Take Payments", "Cash, card or store credit at the counter.", refresh), content));
        load();
    }

    private boolean matches(Payment p, Shipment s, String q) {
        if (q.isEmpty()) return true;
        return Format.safe(p.getCustomerTrn()).contains(q)
                || (s != null && (s.getCustomerName().toLowerCase().contains(q)
                                  || Format.safe(s.getTrackingNumber()).toLowerCase().contains(q)))
                || Format.safe(p.getShipmentId()).equals(q);
    }

    private void load() {
        shipments.clear();
        for (Shipment s : frame.getShipmentController().getAllShipments()) {
            shipments.put(String.valueOf(s.getShipmentId()), s);
        }
        String q = search.getText().trim().toLowerCase();

        unpaidModel.setRowCount(0);
        unpaidRows.clear();
        paidModel.setRowCount(0);
        paidRows.clear();
        for (Payment p : frame.getPaymentController().getAllPayments()) {
            Shipment s = shipments.get(p.getShipmentId());
            if (!matches(p, s, q)) continue;
            String name = s == null ? "—" : s.getCustomerName();
            if (p.isUnpaid()) {
                unpaidRows.add(p);
                unpaidModel.addRow(new Object[]{inv(p), name, p.getCustomerTrn(), p.getShipmentId(),
                        s == null ? "—" : s.getTrackingNumber(), Format.money(p.getAmount()), Format.dateTime(p.getDateTime())});
            } else if (p.isPaid()) {
                paidRows.add(p);
                paidModel.addRow(new Object[]{"RCPT-" + String.format("%05d", p.getPaymentId()), name, p.getCustomerTrn(),
                        p.getShipmentId(), Format.money(p.getAmount()), p.getMethod(), "Receipt"});
            }
        }
    }

    private static String inv(Payment p) { return "INV-" + String.format("%05d", p.getPaymentId()); }

    private void takePayment() {
        int i = UI.selectedModelRow(unpaidTable);
        if (i < 0) { UI.warn(this, "Select an unpaid invoice first."); return; }
        Payment inv = unpaidRows.get(i);
        Shipment s = shipments.get(inv.getShipmentId());
        Customer c = (s != null && s.getCustomer() != null) ? frame.getCustomerController().refresh(s.getCustomer()) : null;

        String method = PaymentDialog.ask(this, inv, s, c == null ? -1 : c.getCreditBalance(), true);
        if (method == null) return;

        String err = (PaymentDialog.CREDIT.equals(method) && c != null)
                ? frame.getPaymentController().payWithCredit(c, inv)
                : frame.getPaymentController().payInvoice(inv, method);
        if (err != null) { UI.warn(this, err); load(); return; }

        Payment paid = frame.getPaymentController().findPayment(inv.getPaymentId());
        Shipment fresh = frame.getPaymentController().findShipmentFor(inv);
        if (fresh != null && paid != null) {
            DocumentViewer.show(this, "Payment recorded – receipt",
                    frame.getPaymentController().getReceiptText(fresh, paid), "Receipt_" + fresh.getTrackingNumber() + ".txt");
        } else {
            UI.info(this, "Payment recorded.");
        }
        load();
    }

    private void viewReceipt(int row) {
        Payment p = paidRows.get(row);
        Shipment s = shipments.get(p.getShipmentId());
        if (s == null) { UI.warn(this, "The shipment for this payment could not be found."); return; }
        DocumentViewer.show(this, "Receipt – " + s.getTrackingNumber(), frame.getPaymentController().getReceiptText(s, p),
                "Receipt_" + s.getTrackingNumber() + ".txt");
    }
}
