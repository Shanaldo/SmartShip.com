package view.panel;

import model.Customer;
import model.Payment;
import model.Shipment;
import util.Format;
import view.SmartShipMainFrame;
import view.util.*;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * CustomerPaymentPanel
 * --------------------
 * Payment history: every completed payment with a "Receipt" button.
 */
public class CustomerPaymentPanel extends JPanel {

    private final SmartShipMainFrame frame;
    private final DefaultTableModel model = UI.modelWithButton(5, "Receipt #", "Shipment", "Amount", "Method", "Paid on", "");
    private final JTable table = UI.table(model, "No payments yet.");
    private final List<Payment> rows = new ArrayList<>();

    public CustomerPaymentPanel(SmartShipMainFrame frame, Customer customer) {
        this.frame = frame;
        setLayout(new BorderLayout());

        new ButtonColumn(table, 5, this::viewReceipt);

        double total = 0;
        for (Payment p : frame.getPaymentController().getPaymentsFor(customer)) {
            if (!p.isPaid()) continue;
            rows.add(p);
            total += p.getAmount();
            model.addRow(new Object[]{"RCPT-" + String.format("%05d", p.getPaymentId()), p.getShipmentId(),
                    Format.money(p.getAmount()), p.getMethod(), Format.dateTime(p.getDateTime()), "Receipt"});
        }

        JLabel summary = UI.label(rows.size() + " payment(s)  •  Total paid: " + Format.money(total));
        summary.setFont(Theme.bold(14));

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setOpaque(false);
        content.add(summary, BorderLayout.NORTH);
        content.add(UI.tableCard(table), BorderLayout.CENTER);
        add(UI.page(UI.header("Payment History", "Receipts can be printed or saved."), content));
    }

    private void viewReceipt(int row) {
        Payment p = rows.get(row);
        Shipment s = frame.getPaymentController().findShipmentFor(p);
        if (s == null) { UI.warn(this, "The shipment for this payment could not be found."); return; }
        DocumentViewer.show(this, "Receipt – " + s.getTrackingNumber(), frame.getPaymentController().getReceiptText(s, p),
                "Receipt_" + s.getTrackingNumber() + ".txt");
    }
}
