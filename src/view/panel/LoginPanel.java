package view.panel;

import controller.UserController;
import model.*;
import network.SmartShipClient;
import view.SmartShipMainFrame;
import view.util.ChangePasswordDialog;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * LoginPanel
 * ----------
 * One login screen for every role. Customers use their TRN or full name;
 * staff use their username or ID; drivers use their licence number.
 *
 * Login goes through SmartShipServer when it is running, otherwise straight
 * to the database. It runs in the background (SwingWorker) so the window
 * doesn't freeze while the password is checked.
 */
public class LoginPanel extends JPanel {

    private final SmartShipMainFrame frame;
    private final JTextField idField = UI.field("TRN, username or licence #");
    private final JPasswordField pwField = UI.passwordField("Password");
    private final JButton loginBtn = UI.primaryButton("Log in");
    private final JLabel message = new JLabel(" ");
    private final JLabel serverStatus = UI.muted("Checking server…");

    public LoginPanel(SmartShipMainFrame frame) {
        this.frame = frame;
        setLayout(new GridLayout(1, 2));
        add(buildBrandSide());
        add(buildFormSide());
        checkServer();
    }

    // ---------------- Left: brand ----------------
    private JComponent buildBrandSide() {
        JPanel side = new view.util.LoginArt(new GridBagLayout());
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("<html>Ship smarter<br>across Jamaica.</html>");
        title.setFont(Theme.bold(34));
        title.setForeground(Color.WHITE);
        text.add(title);
        text.add(Box.createVerticalStrut(18));
        for (String line : new String[]{
                "Create shipments and get an instant quote",
                "Track every package from warehouse to door",
                "Pay invoices online or with store credit",
                "Get help fast through support tickets"}) {
            JLabel l = new JLabel(line, view.util.Icons.get("checkCircle", 18, new Color(255, 255, 255, 220)), SwingConstants.LEFT);
            l.setIconTextGap(10);
            l.setFont(Theme.regular(15));
            l.setForeground(new Color(255, 255, 255, 215));
            l.setBorder(new EmptyBorder(5, 0, 5, 0));
            text.add(l);
        }
        // heading sits top-left over the night sky; the scene shows underneath
        GridBagConstraints gc = new GridBagConstraints();
        gc.anchor = GridBagConstraints.NORTHWEST;
        gc.weightx = 1;
        gc.weighty = 1;
        gc.insets = new Insets(70, 64, 0, 40);
        side.add(text, gc);
        return side;
    }

    // ---------------- Right: form ----------------
    private JComponent buildFormSide() {
        JPanel side = new JPanel(new GridBagLayout());
        side.setBackground(Theme.CARD);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(360, 470));

        Image logo = SmartShipMainFrame.loadImage("/image/SmartShipJA.png");
        JLabel logoLabel = logo != null
                ? new JLabel(new ImageIcon(tint(logo.getScaledInstance(260, 78, Image.SCALE_SMOOTH))))
                : new JLabel("SmartShip Jamaica");
        logoLabel.setFont(Theme.bold(26));
        logoLabel.setForeground(Theme.PRIMARY);
        form.add(left(logoLabel));
        form.add(Box.createVerticalStrut(22));

        JLabel welcome = new JLabel("Welcome back");
        welcome.setFont(Theme.bold(22));
        welcome.setForeground(Theme.TEXT);
        form.add(left(welcome));
        form.add(left(UI.muted("Log in to manage your shipments.")));
        form.add(Box.createVerticalStrut(20));

        form.add(left(UI.label("Username / TRN / Licence #")));
        form.add(Box.createVerticalStrut(5));
        form.add(stretch(idField));
        form.add(Box.createVerticalStrut(12));
        JPanel pwRow = new JPanel(new BorderLayout());
        pwRow.setOpaque(false);
        pwRow.add(UI.label("Password"), BorderLayout.WEST);
        JButton forgot = linkButton("Forgot password?");
        forgot.addActionListener(e -> forgotPassword());
        pwRow.add(forgot, BorderLayout.EAST);
        pwRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, pwRow.getPreferredSize().height));
        form.add(left(pwRow));
        form.add(Box.createVerticalStrut(5));
        form.add(stretch(pwField));
        form.add(Box.createVerticalStrut(10));

        message.setFont(Theme.regular(13));
        form.add(left(message));
        form.add(Box.createVerticalStrut(10));

        form.add(stretch(loginBtn));
        form.add(Box.createVerticalStrut(10));

        JPanel signupRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        signupRow.setOpaque(false);
        signupRow.add(UI.muted("New customer?  "));
        JButton signup = linkButton("Create an account");
        signupRow.add(signup);
        form.add(left(signupRow));

        form.add(Box.createVerticalStrut(24));
        form.add(left(serverStatus));

        side.add(form);

        loginBtn.addActionListener(e -> doLogin());
        pwField.addActionListener(e -> doLogin());
        idField.addActionListener(e -> pwField.requestFocusInWindow());
        signup.addActionListener(e -> frame.switchPanel(new CustomerSignupPanel(frame)));
        return side;
    }

    /**
     * Re-colours the logo to the current palette, keeping its shape. Works whether the
     * picture has a white or a transparent background: dark pixels become the brand
     * colour, white pixels become see-through.
     */
    private static Image tint(Image src) {
        java.awt.image.BufferedImage img = new java.awt.image.BufferedImage(260, 78, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        g.drawImage(new ImageIcon(src).getImage(), 0, 0, null);
        g.dispose();
        Color brand = Theme.isDark() ? Theme.TEXT : Theme.PRIMARY_DARK;
        for (int y = 0; y < img.getHeight(); y++) {
            for (int x = 0; x < img.getWidth(); x++) {
                int argb = img.getRGB(x, y);
                int a = argb >>> 24, r = (argb >> 16) & 255, gr = (argb >> 8) & 255, b = argb & 255;
                double ink = 1 - (0.299 * r + 0.587 * gr + 0.114 * b) / 255.0;   // 0 = white, 1 = black
                int alpha = (int) Math.round(a * Math.min(1, ink * 1.6));
                img.setRGB(x, y, (alpha << 24) | (brand.getRGB() & 0xFFFFFF));
            }
        }
        return img;
    }

    private static JComponent left(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private static JComponent stretch(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        c.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        c.setPreferredSize(new Dimension(360, 40));
        return c;
    }

    private static JButton linkButton(String text) {
        JButton b = new JButton(text);
        b.setFont(Theme.bold(12));
        b.setForeground(Theme.PRIMARY);
        b.setBorder(BorderFactory.createEmptyBorder());
        b.setContentAreaFilled(false);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private void showMessage(String text, Color color) {
        message.setText(text);
        message.setForeground(color);
    }

    // ---------------- Logic ----------------

    private void checkServer() {
        new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() { return SmartShipClient.isConnected(); }
            @Override protected void done() {
                boolean ok;
                try { ok = get(); } catch (Exception e) { ok = false; }
                serverStatus.setText(ok ? "●  Connected to SmartShip server"
                                        : "●  Server offline – signing in directly to the database");
                serverStatus.setForeground(ok ? Theme.SUCCESS : Theme.TEXT_MUTED);
            }
        }.execute();
    }

    private void doLogin() {
        String id = idField.getText().trim();
        String pw = new String(pwField.getPassword());
        if (id.isEmpty() || pw.isEmpty()) {
            showMessage("Please enter your username / TRN and password.", Theme.DANGER);
            return;
        }
        loginBtn.setEnabled(false);
        loginBtn.setText("Signing in…");
        showMessage(" ", Theme.TEXT);

        UserController users = frame.getUserController();
        new SwingWorker<UserController.LoginResult, Void>() {
            @Override protected UserController.LoginResult doInBackground() {
                return SmartShipClient.login(id, pw, users);
            }
            @Override protected void done() {
                loginBtn.setEnabled(true);
                loginBtn.setText("Log in");
                UserController.LoginResult r;
                try { r = get(); } catch (Exception e) { r = new UserController.LoginResult(null, e.getMessage()); }
                if (!r.ok()) {
                    showMessage(r.message(), Theme.DANGER);
                    pwField.setText("");
                    return;
                }
                openFor(r.user());
            }
        }.execute();
    }

    /**
     * "Forgot password?": a one-time code by e-mail or text. A correct code signs the
     * customer in, and they must choose a new password before doing anything else.
     */
    private void forgotPassword() {
        controller.PasswordResetController resets = frame.getPasswordResetController();
        Customer c = ForgotPasswordDialog.show(this, resets);
        if (c == null) return;
        frame.goHome(c);
        SwingUtilities.invokeLater(() -> {
            if (!ChangePasswordDialog.chooseNew(frame, nw -> resets.setNewPassword(c, nw))) frame.logout();
        });
    }

    private void openFor(Object user) {
        // Customers must have an address before they can ship anything
        frame.goHome(user);     // opens the address form first if a customer has no address yet
        if (user instanceof Customer c && !c.hasAddress()) {
            UI.info(frame, "Welcome, " + c.getUsername() + "! Please add your address to finish setting up your account.");
            return;
        }

        // Staff and drivers given a default password must choose their own
        UserController users = frame.getUserController();
        if (users.usesDefaultPassword(user)) {
            SwingUtilities.invokeLater(() -> ChangePasswordDialog.show(frame, true, (cur, nw) -> {
                if (user instanceof Clerk c)   return users.changeClerkPassword(c, cur, nw);
                if (user instanceof Manager m) return users.changeManagerPassword(m, cur, nw);
                if (user instanceof Driver d)  return frame.getDriverController().changePassword(d, cur, nw);
                return null;
            }));
        }
    }
}
