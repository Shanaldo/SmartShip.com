package view;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

import controller.*;
import view.panel.*;

/**
 * SmartShipMainFrame
 *
 * The main application window for SmartShip Jamaica.
 * Handles all screen switching (login, dashboards, etc.)
 * and now supports minimizing to the system tray.
 */
public class SmartShipMainFrame extends JFrame {

    // ===============================
    // Controllers shared across panels
    // ===============================
    private final UserController userController;
    private final CustomerController customerController;
    private final ShipmentController shipmentController;
    private final PaymentController paymentController;
    private final DriverController driverController;

    // Current panel on screen
    private JPanel currentPanel;

    // ===============================
    // System tray support
    // ===============================
    private TrayIcon trayIcon;
    private PopupMenu trayMenu;

    /**
     * Constructor: sets up controllers, frame, and tray support.
     */
    public SmartShipMainFrame() {
        // Initialize controllers (shared across app)
        this.userController = new UserController();
        this.customerController = new CustomerController();
        this.shipmentController = new ShipmentController();
        this.paymentController = new PaymentController();
        this.driverController = new DriverController();   

        // Build the app window
        initializeFrame();
        initializeSystemTray();
        registerWindowListener();

        // Load initial panel (login)
        loadInitialPanel();
    }

    // ===============================
    // Window setup
    // ===============================
    private void initializeFrame() {
        setTitle("SmartShip Jamaica");
        setLayout(new BorderLayout());
        setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null);
        setResizable(false);
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE); // handled by listener

        // Use native OS look and feel
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        // Load app icon (if available)
        ImageIcon icon = loadAppIcon();
        if (icon != null) {
            setIconImage(icon.getImage());
        }
    }

    private ImageIcon loadAppIcon() {
        try {
            return new ImageIcon("image/app.png");
        } catch (Exception e) {
            System.err.println("[SmartShip] App icon not found.");
            return null;
        }
    }

    // ===============================
    // System Tray Integration
    // ===============================
    private void initializeSystemTray() {
        if (!SystemTray.isSupported()) {
            System.err.println("[SmartShip] System tray not supported on this system.");
            return;
        }

        SystemTray tray = SystemTray.getSystemTray();
        trayMenu = new PopupMenu();

        // Tray menu items
        MenuItem openItem = new MenuItem("Open");
        openItem.addActionListener(e -> {
            setVisible(true);
            setExtendedState(JFrame.NORMAL);
            toFront();
        });

        MenuItem aboutItem = new MenuItem("About");
        aboutItem.addActionListener(e -> JOptionPane.showMessageDialog(this,
                "SmartShip Jamaica\nA logistics management system for Customers, Clerks, and Managers.",
                "About SmartShip",
                JOptionPane.INFORMATION_MESSAGE));

        MenuItem exitItem = new MenuItem("Exit");
        exitItem.addActionListener(e -> {
            tray.remove(trayIcon);
            System.exit(0);
        });

        trayMenu.add(openItem);
        trayMenu.add(aboutItem);
        trayMenu.add(exitItem);

        // Tray icon image
        Image image = Toolkit.getDefaultToolkit().getImage("image/app.png");
        trayIcon = new TrayIcon(image, "SmartShip Jamaica", trayMenu);
        trayIcon.setImageAutoSize(true);

        // Restore on double-click
        trayIcon.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    setVisible(true);
                    setExtendedState(JFrame.NORMAL);
                    toFront();
                }
            }
        });

        try {
            tray.add(trayIcon);
            System.out.println("[SmartShip] Tray icon added successfully.");
        } catch (AWTException e) {
            System.err.println("[SmartShip] Error adding tray icon: " + e.getMessage());
        }
    }

    private void registerWindowListener() {
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (SystemTray.isSupported()) {
                    setVisible(false);
                    JOptionPane.showMessageDialog(
                            null,
                            "SmartShip Jamaica is still running in your system tray.",
                            "Minimized to Tray",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                } else {
                    System.exit(0);
                }
            }
        });
    }

    // ===============================
    // Panel switching logic
    // ===============================
    private void loadInitialPanel() {
        switchPanel(new LoginPanel(this, userController, customerController));
        setVisible(true);
    }

    public void switchPanel(JPanel newPanel) {
        if (currentPanel != null) {
            remove(currentPanel);
        }
        currentPanel = newPanel;
        add(currentPanel, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    // ===============================
    // Controller Getters
    // ===============================
    public UserController getUserController() {
        return userController;
    }

    public CustomerController getCustomerController() {
        return customerController;
    }

    public ShipmentController getShipmentController() {
        return shipmentController;
    }

    public PaymentController getPaymentController() {
        return paymentController;
    }

    public DriverController getDriverController() {   
        return driverController;
    }

    // ===============================
    // Entry Point
    // ===============================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(SmartShipMainFrame::new);
    }
}
