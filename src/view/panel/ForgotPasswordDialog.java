package view.panel;

import controller.PasswordResetController;
import controller.PasswordResetController.Channel;
import controller.PasswordResetController.SendResult;
import model.Customer;
import util.Messenger;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * ForgotPasswordDialog
 * --------------------
 * Three steps in one window:
 *   1. Find your account   – TRN or e-mail
 *   2. Choose where to send the code – e-mail or text message
 *   3. Enter the code      – with a live 5-minute countdown and "Resend code"
 *
 * show(...) returns the customer once a correct code is entered (they are then
 * signed in and must choose a new password), or null if the window is closed.
 */
public class ForgotPasswordDialog extends JDialog {

    private final PasswordResetController controller;
    private final CardLayout cards = new CardLayout();
    private final JPanel body = new JPanel(cards);

    private Customer customer;
    private Customer result;
    private Channel channel = Channel.EMAIL;
    private LocalDateTime expiresAt;
    private LocalDateTime resendAt;

    // step 1
    private final JTextField account = UI.field("e.g. 123456789 or you@gmail.com");
    private final JLabel error1 = errorLabel();
    // step 2
    private final JRadioButton byEmail = new JRadioButton();
    private final JRadioButton bySms = new JRadioButton();
    private final JLabel error2 = errorLabel();
    private final JButton send = UI.primaryButton("Send code", "send");
    // step 3
    private final JLabel sentTo = UI.label(" ");
    private final JTextField code = UI.field("6-digit code");
    private final JLabel countdown = UI.muted(" ");
    private final JLabel error3 = errorLabel();
    private final JPanel demoHolder = new JPanel(new BorderLayout());
    private final JButton resend = UI.linkButton("Resend code");
    private final JButton verify = UI.primaryButton("Verify and sign in");
    private final Timer timer = new Timer(1000, e -> tick());

    public static Customer show(Component parent, PasswordResetController controller) {
        ForgotPasswordDialog d = new ForgotPasswordDialog(SwingUtilities.getWindowAncestor(parent), controller);
        d.setVisible(true);   // blocks until closed
        return d.result;
    }

    private ForgotPasswordDialog(Window owner, PasswordResetController controller) {
        super(owner, "Forgot password", ModalityType.APPLICATION_MODAL);
        this.controller = controller;
        body.setBackground(Theme.CARD);
        body.setBorder(new EmptyBorder(26, 30, 24, 30));
        body.add(stepFind(), "find");
        body.add(stepChannel(), "channel");
        body.add(stepCode(), "code");
        setContentPane(body);
        setSize(500, 470);
        setResizable(false);
        setLocationRelativeTo(owner);
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosed(java.awt.event.WindowEvent e) { timer.stop(); }
        });
    }

    // =====================================================================
    // Step 1 – find the account
    // =====================================================================
    private JComponent stepFind() {
        JButton next = UI.primaryButton("Continue");
        next.addActionListener(e -> findAccount());
        account.addActionListener(e -> findAccount());
        return step("key", "Reset your password",
                "Enter the TRN or e-mail address on your SmartShip account. We'll send you a one-time code.",
                column(UI.stacked("TRN or e-mail", account), error1),
                buttons(cancelButton(), next));
    }

    private void findAccount() {
        error1.setText(" ");
        Customer c = controller.findAccount(account.getText());
        if (c == null) {
            error1.setText("We couldn't find an account with that TRN or e-mail.");
            return;
        }
        if (!c.isActive()) {
            error1.setText("This account is suspended. Please contact a SmartShip branch.");
            return;
        }
        customer = c;
        byEmail.setText("<html><b>E-mail</b><br><span style='color:" + Theme.hex(Theme.TEXT_MUTED) + "'>"
                + Messenger.maskEmail(c.getEmail()) + "</span></html>");
        bySms.setText("<html><b>Text message</b><br><span style='color:" + Theme.hex(Theme.TEXT_MUTED) + "'>"
                + Messenger.maskPhone(c.getPhone()) + "</span></html>");
        cards.show(body, "channel");
    }

    // =====================================================================
    // Step 2 – e-mail or text
    // =====================================================================
    private JComponent stepChannel() {
        ButtonGroup g = new ButtonGroup();
        JPanel options = new JPanel(new GridLayout(2, 1, 0, 10));
        options.setOpaque(false);
        for (JRadioButton r : new JRadioButton[]{byEmail, bySms}) {
            g.add(r);
            r.setOpaque(false);
            r.setFont(Theme.regular(14));
            r.setForeground(Theme.TEXT);
            r.setFocusPainted(false);
            UI.RoundedPanel box = new UI.RoundedPanel(12, Theme.CARD, Theme.BORDER);
            box.setLayout(new BorderLayout());
            box.setBorder(new EmptyBorder(8, 10, 8, 10));
            box.add(r);
            options.add(box);
        }
        byEmail.setSelected(true);
        JButton back = UI.secondaryButton("Back");
        back.addActionListener(e -> cards.show(body, "find"));
        send.addActionListener(e -> sendCode());
        return step("send", "Where should we send your code?",
                "The code works once and expires after 5 minutes.",
                column(options, error2),
                buttons(back, send));
    }

    private void sendCode() {
        channel = bySms.isSelected() ? Channel.SMS : Channel.EMAIL;
        error2.setText(" ");
        error3.setText(" ");
        send.setEnabled(false);
        resend.setEnabled(false);
        send.setText("Sending…");
        new SwingWorker<SendResult, Void>() {
            @Override protected SendResult doInBackground() { return controller.sendCode(customer, channel); }
            @Override protected void done() {
                send.setEnabled(true);
                send.setText("Send code");
                SendResult r;
                try { r = get(); } catch (Exception ex) { r = new SendResult(ex.getMessage(), null, null, null); }
                if (!r.ok()) {
                    (isShowing(error3) ? error3 : error2).setText("<html>" + r.error() + "</html>");
                    resend.setEnabled(true);
                    return;
                }
                showCodeStep(r);
            }
        }.execute();
    }

    private static boolean isShowing(JComponent c) { return c.isShowing(); }

    // =====================================================================
    // Step 3 – enter the code
    // =====================================================================
    private JComponent stepCode() {
        code.setFont(Theme.bold(22));
        code.setHorizontalAlignment(JTextField.CENTER);
        CustomerSignupPanel.limit(code, "\\d{0,6}");
        code.addActionListener(e -> verifyCode());
        verify.addActionListener(e -> verifyCode());
        resend.addActionListener(e -> sendCode());
        demoHolder.setOpaque(false);

        JPanel timerRow = new JPanel(new BorderLayout());
        timerRow.setOpaque(false);
        timerRow.add(countdown, BorderLayout.WEST);
        timerRow.add(resend, BorderLayout.EAST);

        JButton back = UI.secondaryButton("Back");
        back.addActionListener(e -> { timer.stop(); cards.show(body, "channel"); });
        return step("shield", "Enter your code", null,
                column(sentTo, demoHolder, code, timerRow, error3),
                buttons(back, verify));
    }

    private void showCodeStep(SendResult r) {
        expiresAt = r.expiresAt();
        resendAt = LocalDateTime.now().plus(PasswordResetController.RESEND_WAIT);
        sentTo.setText("<html>We sent a 6-digit code to <b>" + r.destination() + "</b>.</html>");
        demoHolder.removeAll();
        if (r.demo()) {
            demoHolder.add(UI.banner("<b>Demo mode</b> – no " + (channel == Channel.EMAIL ? "e-mail" : "SMS")
                    + " service is set up, so nothing was sent. Your code is <b>" + r.demoCode() + "</b>."));
        }
        code.setText("");
        error3.setText(" ");
        verify.setEnabled(true);
        cards.show(body, "code");
        tick();
        timer.restart();
        SwingUtilities.invokeLater(code::requestFocusInWindow);
        body.revalidate();
    }

    /** Updates "Code expires in 4:32" and enables "Resend code" after 60 seconds. */
    private void tick() {
        if (expiresAt == null) return;
        long left = Duration.between(LocalDateTime.now(), expiresAt).getSeconds();
        if (left <= 0) {
            countdown.setText("Code expired");
            countdown.setForeground(Theme.DANGER);
            verify.setEnabled(false);
        } else {
            countdown.setText(String.format("Code expires in %d:%02d", left / 60, left % 60));
            countdown.setForeground(left < 60 ? Theme.WARNING : Theme.TEXT_MUTED);
        }
        long wait = Duration.between(LocalDateTime.now(), resendAt).getSeconds();
        resend.setEnabled(wait <= 0);
        resend.setText(wait > 0 ? "Resend in " + wait + "s" : "Resend code");
    }

    private void verifyCode() {
        String err = controller.verifyCode(customer, code.getText());
        if (err != null) {
            error3.setText(err);
            code.selectAll();
            return;
        }
        result = customer;
        dispose();
    }

    // =====================================================================
    // Layout helpers
    // =====================================================================
    private JComponent step(String icon, String title, String subtitle, JComponent content, JComponent actions) {
        JPanel p = new JPanel(new BorderLayout(0, 18));
        p.setOpaque(false);
        JPanel head = new JPanel();
        head.setOpaque(false);
        head.setLayout(new BoxLayout(head, BoxLayout.Y_AXIS));
        JComponent tile = UI.iconTile(icon, 46, false);
        tile.setAlignmentX(LEFT_ALIGNMENT);
        head.add(tile);
        head.add(Box.createVerticalStrut(14));
        JLabel t = new JLabel(title);
        t.setFont(Theme.bold(20));
        t.setForeground(Theme.TEXT);
        t.setAlignmentX(LEFT_ALIGNMENT);
        head.add(t);
        if (subtitle != null) {
            JLabel s = UI.muted("<html>" + subtitle + "</html>");
            s.setAlignmentX(LEFT_ALIGNMENT);
            head.add(Box.createVerticalStrut(6));
            head.add(s);
        }
        p.add(head, BorderLayout.NORTH);
        JPanel c = new JPanel(new BorderLayout());
        c.setOpaque(false);
        c.add(content, BorderLayout.NORTH);
        p.add(c, BorderLayout.CENTER);
        p.add(actions, BorderLayout.SOUTH);
        return p;
    }

    private static JComponent column(JComponent... items) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        for (JComponent c : items) {
            c.setAlignmentX(LEFT_ALIGNMENT);
            if (c instanceof JTextField) c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
            p.add(c);
            p.add(Box.createVerticalStrut(10));
        }
        return p;
    }

    private static JComponent buttons(JComponent... b) { return UI.rowRight(b); }

    private JButton cancelButton() {
        JButton b = UI.secondaryButton("Cancel");
        b.addActionListener(e -> dispose());
        return b;
    }

    private static JLabel errorLabel() {
        JLabel l = new JLabel(" ");
        l.setFont(Theme.regular(13));
        l.setForeground(Theme.DANGER);
        return l;
    }
}
