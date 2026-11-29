package view;

import controller.*;
import model.*;
import network.SmartShipClient;
import storage.Database;
import storage.SchemaManager;
import view.panel.*;
import view.util.Theme;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.net.URL;

/**
 * SmartShipMainFrame
 * ------------------
 * The application window. It creates ONE instance of each controller and
 * every panel gets them from here, so all screens share the same data.
 *
 * Navigation: panels call switchPanel(...) to change screen, goHome(user)
 * to return to that user's dashboard, and logout() to go back to login.
 */
public class SmartShipMainFrame extends JFrame {

    private final PaymentController paymentController = new PaymentController();
    private final ShipmentController shipmentController = new ShipmentController(paymentController);
    private final UserController userController = new UserController();
    private final CustomerController customerController = new CustomerController();
    private final DriverController driverController = new DriverController();
    private final SupportController supportController = new SupportController();
    private final PasswordResetController passwordResetController = new PasswordResetController();

    private JComponent currentPanel;
    private Object currentUser;     // Customer, Clerk, Manager or Driver – null on the login screen
    private TrayIcon trayIcon;

    public SmartShipMainFrame() {
        setTitle("SmartShip Jamaica");
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
        setMinimumSize(new Dimension(1180, 720));
        setSize(1366, 820);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BACKGROUND);
        setLayout(new BorderLayout());

        Image icon = loadImage("/image/app.png");
        if (icon != null) setIconImage(icon);

        initSystemTray(icon);
        addWindowListener(new WindowAdapter() {
            @Override public void windowClosing(WindowEvent e) { handleClose(); }
        });

        logout();   // start on the login screen
    }

    // ===============================
    // Navigation
    // ===============================
    /**
     * Shows a page. Once someone is logged in, every page is placed inside the
     * AppShell (sidebar + top bar); the login and sign-up screens are shown on their own.
     */
    public void switchPanel(JComponent panel) {
        if (currentPanel != null) remove(currentPanel);
        boolean standalone = currentUser == null || panel instanceof LoginPanel || panel instanceof CustomerSignupPanel;
        currentPanel = standalone ? panel : new AppShell(this, currentUser, panel);
        add(currentPanel, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    public Object getCurrentUser() { return currentUser; }

    /** Opens the overview page for whoever is logged in (and remembers them as the current user). */
    public void goHome(Object user) {
        currentUser = user;
        if (user instanceof Customer c && !c.hasAddress()) {
            switchPanel(new CustomerProfilePanel(this, c, CustomerProfilePanel.Tab.ADDRESS, true));
            return;
        }
        if (user instanceof Customer c)     switchPanel(new CustomerDashboardPanel(this, c));
        else if (user instanceof Clerk c)   switchPanel(new ClerkDashboardPanel(this, c));
        else if (user instanceof Manager m) switchPanel(new ManagerDashboardPanel(this, m));
        else if (user instanceof Driver d)  switchPanel(new DriverDashboardPanel(this, d));
        else logout();
    }

    public void logout() {
        currentUser = null;
        switchPanel(new LoginPanel(this));
    }

    // ===============================
    // Controllers (shared by every panel)
    // ===============================
    public UserController getUserController()         { return userController; }
    public CustomerController getCustomerController() { return customerController; }
    public ShipmentController getShipmentController() { return shipmentController; }
    public PaymentController getPaymentController()   { return paymentController; }
    public DriverController getDriverController()     { return driverController; }
    public SupportController getSupportController()   { return supportController; }
    public PasswordResetController getPasswordResetController() { return passwordResetController; }

    // ===============================
    // Images, tray, closing
    // ===============================

    /** Loads an image from the classpath (works in Eclipse and from a .jar). */
    public static Image loadImage(String path) {
        URL url = SmartShipMainFrame.class.getResource(path);
        if (url != null) return new ImageIcon(url).getImage();
        java.io.File f = new java.io.File("src" + path);      // fallback when run from the project folder
        return f.exists() ? new ImageIcon(f.getAbsolutePath()).getImage() : null;
    }

    private void initSystemTray(Image icon) {
        if (!SystemTray.isSupported() || icon == null) return;
        PopupMenu menu = new PopupMenu();
        MenuItem open = new MenuItem("Open SmartShip");
        open.addActionListener(e -> restoreFromTray());
        MenuItem exit = new MenuItem("Exit");
        exit.addActionListener(e -> exitApp());
        menu.add(open);
        menu.addSeparator();
        menu.add(exit);

        trayIcon = new TrayIcon(icon.getScaledInstance(16, 16, Image.SCALE_SMOOTH), "SmartShip Jamaica", menu);
        trayIcon.setImageAutoSize(true);
        trayIcon.addActionListener(e -> restoreFromTray());   // double-click
        try {
            SystemTray.getSystemTray().add(trayIcon);
        } catch (AWTException e) {
            trayIcon = null;
        }
    }

    private void restoreFromTray() {
        setVisible(true);
        setExtendedState(JFrame.NORMAL);
        toFront();
    }

    private void handleClose() {
        if (trayIcon == null) { exitApp(); return; }
        Object[] options = {"Minimise to tray", "Exit", "Cancel"};
        int choice = JOptionPane.showOptionDialog(this, "Keep SmartShip running in the system tray?",
                "Close SmartShip", JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
        if (choice == 0) {
            setVisible(false);
            trayIcon.displayMessage("SmartShip Jamaica", "Still running – double-click the icon to open.",
                    TrayIcon.MessageType.INFO);
        } else if (choice == 1) {
            exitApp();
        }
    }

    private void exitApp() {
        SmartShipClient.close();
        if (trayIcon != null) SystemTray.getSystemTray().remove(trayIcon);
        dispose();
        System.exit(0);
    }

    // ===============================
    // Start-up
    // ===============================

    /** Sets fonts for standard dialogs so they match the rest of the app. */
    private static void applyLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}
        // every dropdown in the app gets the rounded SmartShip look
        UIManager.put("ComboBoxUI", view.util.FlatComboBoxUI.class.getName());
        UIManager.put("ComboBox.squareButton", Boolean.FALSE);
        // thin rounded scrollbars instead of the grey Windows ones
        UIManager.put("ScrollBarUI", view.util.FlatScrollBarUI.class.getName());
        UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());
        Font f = Theme.regular(13);
        for (String key : new String[]{"OptionPane.messageFont", "OptionPane.buttonFont", "Label.font",
                "TabbedPane.font", "ComboBox.font", "TextField.font", "PasswordField.font", "TextArea.font",
                "Button.font", "List.font", "CheckBox.font", "RadioButton.font", "ToolTip.font", "Spinner.font"}) {
            UIManager.put(key, f);
        }
    }

    /** Makes sure MySQL is reachable and the tables exist. Offers to retry if not. */
    private static boolean prepareDatabase() {
        while (true) {
            String error = SchemaManager.ensureSchema();
            if (error == null) return true;
            int choice = JOptionPane.showOptionDialog(null,
                    "<html><b>SmartShip cannot connect to its database.</b><br><br>"
                            + "Database: " + Database.describe() + "<br>"
                            + "Error: " + error + "<br><br>"
                            + "Start MySQL (USBWebserver) and click Retry.</html>",
                    "Database not available", JOptionPane.DEFAULT_OPTION, JOptionPane.ERROR_MESSAGE,
                    null, new Object[]{"Retry", "Exit"}, "Retry");
            if (choice != 0) return false;
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            applyLookAndFeel();
            if (!prepareDatabase()) System.exit(1);
            new SmartShipMainFrame().setVisible(true);
        });
    }
}
