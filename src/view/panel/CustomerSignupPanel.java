package view.panel;

import util.Validators;
import view.SmartShipMainFrame;
import view.util.ChangePasswordDialog;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.*;

/**
 * CustomerSignupPanel
 * -------------------
 * New customer registration with live password-strength feedback.
 * All the rules are checked by CustomerController.register(...).
 */
public class CustomerSignupPanel extends JPanel {

    private final SmartShipMainFrame frame;

    private final JTextField nameField  = UI.field("e.g. John Brown");
    private final JTextField trnField   = UI.field("9 digits");
    private final JTextField phoneField = UI.field("876-555-1234");
    private final JTextField emailField = UI.field("you@gmail.com");
    private final JPasswordField pwField      = UI.passwordField("Create a password");
    private final JPasswordField confirmField = UI.passwordField("Repeat the password");
    private final JLabel strength = UI.muted(" ");
    private final JLabel message = new JLabel(" ");

    public CustomerSignupPanel(SmartShipMainFrame frame) {
        this.frame = frame;
        setLayout(new BorderLayout());

        JButton back = UI.headerButton("← Back to login");
        back.addActionListener(e -> frame.logout());
        JPanel header = UI.header("Create your SmartShip account", "It only takes a minute.", back);

        limit(trnField, "\\d{0,9}");
        limit(phoneField, "[\\d-]{0,12}");

        pwField.getDocument().addDocumentListener(new DocumentListener() {
            void upd() { ChangePasswordDialog.showStrength(strength, new String(pwField.getPassword())); }
            public void insertUpdate(DocumentEvent e) { upd(); }
            public void removeUpdate(DocumentEvent e) { upd(); }
            public void changedUpdate(DocumentEvent e) { upd(); }
        });

        UI.Form form = new UI.Form()
                .add("Full name", nameField)
                .add("TRN", trnField)
                .add("Phone number", phoneField)
                .add("Email address", emailField)
                .add("Password", pwField)
                .addWide(strength)
                .add("Confirm password", confirmField)
                .addWide(UI.muted("<html><div style='width:380px'>" + Validators.PASSWORD_RULES + "</div></html>"));

        JButton create = UI.primaryButton("Create account");
        JButton clear = UI.secondaryButton("Clear");
        create.addActionListener(e -> handleSignup());
        clear.addActionListener(e -> clear());
        confirmField.addActionListener(e -> handleSignup());

        message.setFont(Theme.bold(13));
        form.addWide(message);
        form.addWide(UI.row(create, clear));

        JPanel card = UI.card(new BorderLayout());
        card.setBorder(new EmptyBorder(24, 30, 24, 30));
        card.add(form.panel());
        card.setPreferredSize(new Dimension(560, 520));

        JPanel center = new JPanel(new GridBagLayout());
        center.setBackground(Theme.BACKGROUND);
        center.add(card);

        add(header, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
    }

    private void handleSignup() {
        String error = frame.getCustomerController().register(
                nameField.getText(), trnField.getText(), phoneField.getText(), emailField.getText(),
                new String(pwField.getPassword()), new String(confirmField.getPassword()));
        if (error != null) {
            message.setText(error);
            message.setForeground(Theme.DANGER);
            return;
        }
        UI.info(this, "Your account has been created.\nLog in with your TRN (" + trnField.getText().trim()
                + ") or your full name.");
        frame.logout();
    }

    private void clear() {
        for (JTextField f : new JTextField[]{nameField, trnField, phoneField, emailField, pwField, confirmField}) {
            f.setText("");
        }
        message.setText(" ");
    }

    /** Only lets the field contain text that matches the pattern (e.g. digits only). */
    static void limit(JTextField field, String regex) {
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override public void insertString(FilterBypass fb, int off, String s, AttributeSet a) throws BadLocationException {
                replace(fb, off, 0, s, a);
            }
            @Override public void replace(FilterBypass fb, int off, int len, String s, AttributeSet a) throws BadLocationException {
                String cur = fb.getDocument().getText(0, fb.getDocument().getLength());
                String next = cur.substring(0, off) + (s == null ? "" : s) + cur.substring(off + len);
                if (next.matches(regex)) super.replace(fb, off, len, s, a);
            }
        });
    }
}
