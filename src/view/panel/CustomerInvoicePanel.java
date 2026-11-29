package view.panel;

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
 * CustomerInvoicePanel  ("My invoices")
 * --------------------
 * The customer's invoices from the payments table, with filters, search and
 * a "Pay now" action (card or store credit) on unpaid ones.
 */
public class CustomerInvoicePanel extends JPanel {

    private final SmartShipMainFrame frame;
    private Customer customer;

    private final DefaultTableModel model = UI.modelWithButton(4, "Invoice #", "Amount", "Status", "Date", "Actions");
    private final JTable table = UI.table(model, "doc|No invoices found|Invoices appear once a package has been processed.");
    private final List<Payment> rows = new ArrayList<>();
    private final Map<String, Shipment> shipments = new HashMap<>();
    private List<Payment> all = new ArrayList<>();
    private final UI.Chips status = UI.chips(new String[]{"All", "Unpaid", "Paid"}, s -> filter());
    private final UI.Chips dates = UI.chips(CustomerViewShipmentsPanel.DATES, s -> filter());
    private final JTextField search = UI.searchField("Find an invoice");

    public CustomerInvoicePanel(SmartShipMainFrame frame, Customer customer) {
        this.frame = frame;
        this.customer = customer;
        setLayout(new BorderLayout());

        dates.setSelected("All Time");
        UI.onChange(search, this::filter);
        new ButtonColumn(table, 4, this::action);

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        titleRow.setOpaque(false);
        titleRow.add(new JLabel(Icons.get("doc", 24, Theme.PRIMARY_DARK)));
        titleRow.add(UI.title("Invoice history"));
        head.add(titleRow, BorderLayout.WEST);
        head.add(status, BorderLayout.EAST);

        JPanel dateRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        dateRow.setOpaque(false);
        dateRow.add(UI.label("Issued   "));
        dateRow.add(dates);

        JPanel controls = new JPanel();
        controls.setOpaque(false);
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        search.setMaximumSize(new Dimension(Integer.MAX_VALUE, FlatComboBoxUI.HEIGHT));
        for (JComponent c : new JComponent[]{head, search, dateRow}) {
            c.setAlignmentX(LEFT_ALIGNMENT);
            controls.add(c);
            controls.add(Box.createVerticalStrut(16));
        }

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(Theme.CARD);
        JPanel card = UI.card(new BorderLayout());
        card.add(controls, BorderLayout.NORTH);
        card.add(sp, BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);
        content.add(UI.banner("Invoices are issued once your package has been processed at our warehouse. "
                + "Pay online by card or with your store credit."), BorderLayout.NORTH);
        content.add(card, BorderLayout.CENTER);

        add(UI.page(UI.header("My invoices", "Review charges, see outstanding balances and pay securely."), content));
        load();
    }

    private void load() {
        shipments.clear();
        for (Shipment s : frame.getShipmentController().getShipmentsByCustomer(customer)) {
            shipments.put(String.valueOf(s.getShipmentId()), s);
        }
        all = frame.getPaymentController().getPaymentsFor(customer).stream()
                .filter(p -> !Payment.VOID.equals(p.getStatus())).toList();
        long unpaid = all.stream().filter(Payment::isUnpaid).count();
        status.setLabel("All", "All (" + all.size() + ")");
        status.setLabel("Unpaid", "Unpaid (" + unpaid + ")");
        status.setLabel("Paid", "Paid (" + (all.size() - unpaid) + ")");
        filter();
    }

    private void filter() {
        model.setRowCount(0);
        rows.clear();
        String q = search.getText().trim().toLowerCase();
        for (Payment p : all) {
            if ("Unpaid".equals(status.getSelected()) && !p.isUnpaid()) continue;
            if ("Paid".equals(status.getSelected()) && !p.isPaid()) continue;
            if (!CustomerViewShipmentsPanel.inDateRange(p.getDateTime(), dates.getSelected())) continue;
            Shipment s = shipments.get(p.getShipmentId());
            String number = "INV-" + String.format("%05d", p.getPaymentId());
            String tracking = s == null ? "Shipment " + p.getShipmentId() : s.getTrackingNumber();
            if (!q.isEmpty() && !(number + " " + tracking).toLowerCase().contains(q)) continue;
            rows.add(p);
            model.addRow(new Object[]{
                    new UI.Cell("doc", number, tracking),
                    UI.twoLine("JMD " + String.format("%,.2f", p.getAmount()), p.isPaid() ? Format.safe(p.getMethod()) : "Due now"),
                    p.getDisplayStatus(),
                    UI.twoLine(Format.dateTime(p.getDateTime()), p.isPaid() ? "Paid" : "Issued"),
                    p.isUnpaid() ? "Pay now" : "View invoice"});
        }
    }

    private void action(int row) {
        Payment p = rows.get(row);
        if (p.isUnpaid()) pay(p);
        else view(p);
    }

    private void view(Payment p) {
        Shipment s = shipments.get(p.getShipmentId());
        if (s == null) { UI.warn(this, "Shipment details not found."); return; }
        DocumentViewer.show(this, "Invoice – " + s.getTrackingNumber(), frame.getPaymentController().getInvoiceText(s),
                "Invoice_" + s.getTrackingNumber() + ".txt");
    }

    private void pay(Payment inv) {
        customer = frame.getCustomerController().refresh(customer);
        Shipment s = shipments.get(inv.getShipmentId());
        String method = PaymentDialog.ask(this, inv, s, customer.getCreditBalance(), false);
        if (method == null) return;

        String err = PaymentDialog.CREDIT.equals(method)
                ? frame.getPaymentController().payWithCredit(customer, inv)
                : frame.getPaymentController().payInvoice(inv, method);
        if (err != null) {
            UI.warn(this, err);
        } else {
            Payment paid = frame.getPaymentController().findPayment(inv.getPaymentId());
            Shipment fresh = frame.getPaymentController().findShipmentFor(inv);
            if (fresh != null && paid != null) {
                DocumentViewer.show(this, "Payment successful – receipt",
                        frame.getPaymentController().getReceiptText(fresh, paid), "Receipt_" + fresh.getTrackingNumber() + ".txt");
            } else {
                UI.info(this, "Payment successful.");
            }
        }
        load();
    }
}
