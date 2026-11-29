package view.panel;

import model.CreditTransaction;
import model.Customer;
import util.Format;
import util.Validators;
import view.SmartShipMainFrame;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;

/**
 * CustomerCreditPanel
 * -------------------
 * "Manage Credit": the customer's store-credit balance, a top-up form
 * (simulated card), and the history of top-ups and credit payments.
 */
public class CustomerCreditPanel extends JPanel {

    private final SmartShipMainFrame frame;
    private Customer customer;

    private final JLabel balance = new JLabel();
    private final DefaultTableModel model = UI.model("Date", "Type", "Amount", "Details");
    private final JTable table = UI.table(model, "No credit activity yet.");

    public CustomerCreditPanel(SmartShipMainFrame frame, Customer customer) {
        this.frame = frame;
        this.customer = customer;
        setLayout(new BorderLayout());


        // ---- balance card ----
        JPanel balanceCard = new UI.RoundedPanel(14, Theme.PRIMARY_DARK, null);
        balanceCard.setLayout(new BorderLayout(0, 4));
        balanceCard.setBorder(new EmptyBorder(20, 22, 20, 22));
        JLabel cap = new JLabel("AVAILABLE STORE CREDIT");
        cap.setFont(Theme.bold(12));
        cap.setForeground(Theme.alpha(Theme.ON_PRIMARY, 190));
        balance.setFont(Theme.bold(34));
        balance.setForeground(Theme.ON_PRIMARY);
        JLabel hint = new JLabel("<html>Use credit to pay any invoice instantly from the Invoices screen.</html>");
        hint.setFont(Theme.regular(13));
        hint.setForeground(Theme.alpha(Theme.ON_PRIMARY, 190));
        balanceCard.add(cap, BorderLayout.NORTH);
        balanceCard.add(balance, BorderLayout.CENTER);
        balanceCard.add(hint, BorderLayout.SOUTH);

        // ---- top-up card ----
        JPanel topUp = UI.card(new BorderLayout(0, 10));
        topUp.add(UI.title("Top up"), BorderLayout.NORTH);
        JPanel quick = new JPanel(new GridLayout(1, 4, 8, 0));
        quick.setOpaque(false);
        JTextField amount = UI.field("Amount in J$ (min 500)");
        CustomerSignupPanel.limit(amount, "\\d{0,6}(\\.\\d{0,2})?");
        for (int v : new int[]{1000, 2500, 5000, 10000}) {
            JButton b = UI.secondaryButton(String.format("J$%,d", v));
            b.addActionListener(e -> amount.setText(String.valueOf(v)));
            quick.add(b);
        }
        JButton add = UI.primaryButton("Add credit");
        add.addActionListener(e -> topUp(amount));
        JPanel form = new JPanel(new BorderLayout(0, 10));
        form.setOpaque(false);
        form.add(quick, BorderLayout.NORTH);
        form.add(amount, BorderLayout.CENTER);
        form.add(UI.rowRight(add), BorderLayout.SOUTH);
        topUp.add(form, BorderLayout.CENTER);

        JPanel topRow = new JPanel(new GridLayout(1, 2, 16, 0));
        topRow.setOpaque(false);
        topRow.add(balanceCard);
        topRow.add(topUp);

        JPanel history = new JPanel(new BorderLayout(0, 8));
        history.setOpaque(false);
        history.add(UI.title("Activity"), BorderLayout.NORTH);
        history.add(UI.tableCard(table), BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);
        content.add(topRow, BorderLayout.NORTH);
        content.add(history, BorderLayout.CENTER);

        add(UI.page(UI.header("Store Credit", "Pre-pay for your shipments."), content));
        load();
    }

    private void load() {
        customer = frame.getCustomerController().refresh(customer);
        balance.setText(Format.money(customer.getCreditBalance()));
        model.setRowCount(0);
        for (CreditTransaction t : frame.getCustomerController().getCreditHistory(customer)) {
            String amt = (t.getAmount() >= 0 ? "+ " : "– ") + Format.money(Math.abs(t.getAmount()));
            model.addRow(new Object[]{Format.dateTime(t.getCreatedAt()), t.getType(), amt, t.getNote()});
        }
    }

    private void topUp(JTextField amountField) {
        double amount;
        try {
            amount = Double.parseDouble(amountField.getText().trim());
        } catch (Exception e) {
            UI.warn(this, "Enter an amount, e.g. 2500.");
            return;
        }
        if (amount < 500) { UI.warn(this, "The minimum top-up is J$500.00."); return; }

        // Simulated card entry
        JTextField number = UI.field("1234 5678 9012 3456");
        JTextField expiry = UI.field("MM/YY");
        JPasswordField cvv = UI.passwordField("CVV");
        CustomerSignupPanel.limit(number, "[\\d ]{0,23}");
        CustomerSignupPanel.limit(expiry, "[\\d/]{0,5}");
        CustomerSignupPanel.limit(cvv, "\\d{0,4}");
        UI.Form f = new UI.Form()
                .addWide(UI.label("Top up " + Format.money(amount) + " by card"))
                .add("Card number", number).add("Expiry", expiry).add("CVV", cvv)
                .addWide(UI.muted("Test card: 4242 4242 4242 4242 – details are never stored."));

        while (UI.formDialog(this, "Card payment", f.panel())) {
            String digits = number.getText().replaceAll("\\D", "");
            if (!Validators.isCardNumber(digits)) { UI.warn(this, "That card number is not valid."); continue; }
            if (!Validators.isCardExpiry(expiry.getText())) { UI.warn(this, "Enter a valid expiry date (MM/YY)."); continue; }
            if (!new String(cvv.getPassword()).matches("\\d{3,4}")) { UI.warn(this, "CVV must be 3 or 4 digits."); continue; }

            String err = frame.getCustomerController().topUpCredit(customer, amount, digits.substring(digits.length() - 4));
            if (err != null) { UI.warn(this, err); return; }
            UI.info(this, Format.money(amount) + " has been added to your store credit.");
            amountField.setText("");
            load();
            return;
        }
    }
}
