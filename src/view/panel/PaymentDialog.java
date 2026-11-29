package view.panel;

import controller.PaymentController;
import model.Payment;
import model.Shipment;
import util.Format;
import util.Validators;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * PaymentDialog
 * -------------
 * Shared checkout window used by customers (card or store credit) and clerks
 * at the counter (cash or card).
 *
 * The card terminal is SIMULATED: the number is checked with the Luhn
 * algorithm and the expiry date is checked, but only the last four digits
 * are kept ("Card ending 4242"). No card details are ever stored.
 *
 * The dialog only collects the method; the caller then calls
 * PaymentController.payInvoice(...) or payWithCredit(...).
 */
public final class PaymentDialog {

    public static final String CREDIT = PaymentController.METHOD_CREDIT;

    private PaymentDialog() {}

    /**
     * @param creditBalance customer's credit, or a negative number to hide the store-credit option
     * @param allowCash     true for the clerk's counter
     * @return the payment method text, or null if cancelled
     */
    public static String ask(Component parent, Payment invoice, Shipment shipment,
                             double creditBalance, boolean allowCash) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog d = new JDialog(owner, "Pay invoice", Dialog.ModalityType.APPLICATION_MODAL);
        final String[] result = {null};

        // ---- summary ----
        JPanel summary = new UI.RoundedPanel(12, Theme.PRIMARY_LIGHT, null);
        summary.setLayout(new BorderLayout());
        summary.setBorder(new EmptyBorder(12, 16, 12, 16));
        summary.add(UI.muted("INV-" + String.format("%05d", invoice.getPaymentId())
                + "  •  Shipment " + invoice.getShipmentId()
                + (shipment == null ? "" : "  •  " + shipment.getTrackingNumber())), BorderLayout.NORTH);
        JLabel amount = new JLabel(Format.money(invoice.getAmount()));
        amount.setFont(Theme.bold(28));
        amount.setForeground(Theme.PRIMARY_DARK);
        summary.add(amount, BorderLayout.CENTER);

        // ---- method choice ----
        ButtonGroup group = new ButtonGroup();
        JRadioButton card = radio("Debit / credit card", group);
        JRadioButton cash = radio("Cash", group);
        JRadioButton credit = radio("Store credit (balance " + Format.money(Math.max(0, creditBalance)) + ")", group);
        JPanel methods = new JPanel(new GridLayout(0, 1, 0, 2));
        methods.setOpaque(false);
        methods.add(card);
        if (allowCash) methods.add(cash);
        if (creditBalance >= 0) {
            methods.add(credit);
            if (creditBalance < invoice.getAmount()) {
                credit.setEnabled(false);
                credit.setText(credit.getText() + " – not enough");
            }
        }

        // ---- card form ----
        JTextField number = UI.field("1234 5678 9012 3456");
        JTextField expiry = UI.field("MM/YY");
        JPasswordField cvv = UI.passwordField("CVV");
        JTextField holder = UI.field("Name on card");
        CustomerSignupPanel.limit(number, "[\\d ]{0,23}");
        CustomerSignupPanel.limit(expiry, "[\\d/]{0,5}");
        CustomerSignupPanel.limit(cvv, "\\d{0,4}");
        UI.Form cardForm = new UI.Form().add("Card number", number).add("Expiry", expiry).add("CVV", cvv).add("Name on card", holder);
        cardForm.addWide(UI.muted("Test card: 4242 4242 4242 4242 – details are checked but never stored."));

        // ---- cash form ----
        JTextField tendered = UI.field("Amount received");
        JLabel change = UI.label(" ");
        CustomerSignupPanel.limit(tendered, "\\d{0,7}(\\.\\d{0,2})?");
        tendered.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            void upd() {
                try {
                    double t = Double.parseDouble(tendered.getText());
                    double c = t - invoice.getAmount();
                    change.setText(c >= 0 ? "Change due: " + Format.money(c) : "Short by " + Format.money(-c));
                    change.setForeground(c >= 0 ? Theme.SUCCESS : Theme.DANGER);
                } catch (Exception e) { change.setText(" "); }
            }
            public void insertUpdate(javax.swing.event.DocumentEvent e) { upd(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { upd(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { upd(); }
        });
        UI.Form cashForm = new UI.Form().add("Cash received (J$)", tendered).addWide(change);

        JLabel creditInfo = UI.label("<html>" + Format.money(invoice.getAmount()) + " will be taken from your store credit.<br>"
                + "Balance after payment: <b>" + Format.money(creditBalance - invoice.getAmount()) + "</b></html>");

        CardLayout cards = new CardLayout();
        JPanel details = new JPanel(cards);
        details.setOpaque(false);
        details.add(cardForm.panel(), "card");
        details.add(cashForm.panel(), "cash");
        details.add(creditInfo, "credit");
        card.addActionListener(e -> cards.show(details, "card"));
        cash.addActionListener(e -> cards.show(details, "cash"));
        credit.addActionListener(e -> cards.show(details, "credit"));
        card.setSelected(true);

        // ---- buttons ----
        JButton pay = UI.primaryButton("Pay " + Format.money(invoice.getAmount()));
        JButton cancel = UI.secondaryButton("Cancel");
        cancel.addActionListener(e -> d.dispose());
        pay.addActionListener(e -> {
            if (card.isSelected()) {
                String digits = number.getText().replaceAll("\\D", "");
                if (!Validators.isCardNumber(digits)) { UI.warn(d, "That card number is not valid."); return; }
                if (!Validators.isCardExpiry(expiry.getText())) { UI.warn(d, "Enter a valid expiry date (MM/YY) that is not in the past."); return; }
                if (!new String(cvv.getPassword()).matches("\\d{3,4}")) { UI.warn(d, "CVV must be 3 or 4 digits."); return; }
                if (Validators.isBlank(holder.getText())) { UI.warn(d, "Enter the name on the card."); return; }
                result[0] = "Card ending " + digits.substring(digits.length() - 4);
            } else if (cash.isSelected()) {
                double t;
                try { t = Double.parseDouble(tendered.getText()); } catch (Exception ex) { t = 0; }
                if (t < invoice.getAmount()) { UI.warn(d, "Cash received is less than the amount due."); return; }
                result[0] = PaymentController.METHOD_CASH;
            } else {
                result[0] = CREDIT;
            }
            d.dispose();
        });

        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBorder(new EmptyBorder(18, 20, 16, 20));
        root.setBackground(Theme.CARD);
        JPanel middle = new JPanel(new BorderLayout(0, 12));
        middle.setOpaque(false);
        middle.add(methods, BorderLayout.NORTH);
        middle.add(details, BorderLayout.CENTER);
        root.add(summary, BorderLayout.NORTH);
        root.add(middle, BorderLayout.CENTER);
        root.add(UI.rowRight(cancel, pay), BorderLayout.SOUTH);

        d.setContentPane(root);
        d.setSize(470, 520);
        d.setLocationRelativeTo(parent);
        d.getRootPane().setDefaultButton(pay);
        d.setVisible(true);
        return result[0];
    }

    private static JRadioButton radio(String text, ButtonGroup g) {
        JRadioButton r = new JRadioButton(text);
        r.setFont(Theme.regular(14));
        r.setOpaque(false);
        g.add(r);
        return r;
    }
}
