package view.util;

import util.Validators;

import javax.swing.*;
import java.awt.*;

/**
 * ChangePasswordDialog
 * --------------------
 * One password-change form for every role (customer, clerk, manager, driver).
 * The caller passes a {@link Changer} that does the real work, so this class
 * only handles the form and the strength / match checks.
 */
public final class ChangePasswordDialog {

    /** Performs the change. Returns null on success, or an error message. */
    @FunctionalInterface
    public interface Changer {
        String change(String currentPassword, String newPassword);
    }

    private ChangePasswordDialog() {}

    /**
     * @param forced if true the dialog explains that a default password must be replaced,
     *               and keeps asking until it succeeds.
     * @return true if the password was changed.
     */
    public static boolean show(Component parent, boolean forced, Changer changer) {
        while (true) {
            JPasswordField current = UI.passwordField("Current password");
            JPasswordField next    = UI.passwordField("New password");
            JPasswordField confirm = UI.passwordField("Repeat new password");
            JLabel strength = UI.muted(" ");
            next.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                void upd() { showStrength(strength, new String(next.getPassword())); }
                public void insertUpdate(javax.swing.event.DocumentEvent e) { upd(); }
                public void removeUpdate(javax.swing.event.DocumentEvent e) { upd(); }
                public void changedUpdate(javax.swing.event.DocumentEvent e) { upd(); }
            });

            UI.Form form = new UI.Form();
            if (forced) {
                JLabel note = new JLabel("<html><b>You are using a default password.</b><br>"
                        + "Please choose a new one before continuing.</html>");
                note.setForeground(Theme.WARNING);
                form.addWide(note);
            }
            form.add("Current password", current)
                .add("New password", next)
                .addWide(strength)
                .add("Confirm new password", confirm)
                .addWide(UI.muted("<html><div style='width:300px'>" + Validators.PASSWORD_RULES + "</div></html>"));

            if (!UI.formDialog(parent, "Change Password", form.panel())) {
                if (forced) {
                    UI.warn(parent, "You need to change the default password to continue.");
                    continue;
                }
                return false;
            }

            String cur = new String(current.getPassword());
            String nw  = new String(next.getPassword());
            String cf  = new String(confirm.getPassword());

            if (!nw.equals(cf)) { UI.warn(parent, "The new passwords do not match."); continue; }
            if (!Validators.isStrongPassword(nw)) { UI.warn(parent, Validators.PASSWORD_RULES); continue; }
            if (nw.equals(cur)) { UI.warn(parent, "The new password must be different from the current one."); continue; }

            String error = changer.change(cur, nw);
            if (error == null) {
                UI.info(parent, "Password changed successfully.");
                return true;
            }
            UI.warn(parent, error);
        }
    }

    /**
     * "Choose a new password" after signing in with a one-time code: no current
     * password, and it can't be skipped. setter returns null on success or an error.
     */
    public static boolean chooseNew(Component parent, java.util.function.Function<String, String> setter) {
        while (true) {
            JPasswordField next    = UI.passwordField("New password");
            JPasswordField confirm = UI.passwordField("Repeat new password");
            JLabel strength = UI.muted(" ");
            next.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                void upd() { showStrength(strength, new String(next.getPassword())); }
                public void insertUpdate(javax.swing.event.DocumentEvent e) { upd(); }
                public void removeUpdate(javax.swing.event.DocumentEvent e) { upd(); }
                public void changedUpdate(javax.swing.event.DocumentEvent e) { upd(); }
            });
            UI.Form form = new UI.Form();
            form.addWide(UI.banner("You signed in with a one-time code. Choose a new password to continue."));
            form.add("New password", next)
                .addWide(strength)
                .add("Confirm new password", confirm)
                .addWide(UI.muted("<html><div style='width:300px'>" + Validators.PASSWORD_RULES + "</div></html>"));

            if (!UI.formDialog(parent, "Choose a new password", form.panel())) {
                UI.warn(parent, "You need to choose a new password to continue.");
                continue;
            }
            String nw = new String(next.getPassword());
            if (!nw.equals(new String(confirm.getPassword()))) { UI.warn(parent, "The new passwords do not match."); continue; }
            if (!Validators.isStrongPassword(nw)) { UI.warn(parent, Validators.PASSWORD_RULES); continue; }
            String error = setter.apply(nw);
            if (error == null) {
                UI.info(parent, "Your new password is saved. Use it the next time you log in.");
                return true;
            }
            UI.warn(parent, error);
            if (error.contains("expired")) return false;
        }
    }

    /** Live "Weak / Medium / Strong" label used here and on the signup screen. */
    public static void showStrength(JLabel label, String pw) {
        int score = Validators.passwordScore(pw);
        if (pw.isEmpty())      { label.setText(" "); return; }
        if (score < 50)        { label.setText("Strength: Weak");   label.setForeground(Theme.DANGER); }
        else if (score < 100)  { label.setText("Strength: Medium"); label.setForeground(Theme.WARNING); }
        else                   { label.setText("Strength: Strong"); label.setForeground(Theme.SUCCESS); }
    }
}
