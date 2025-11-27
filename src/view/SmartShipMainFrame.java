package view;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

import controller.*;
import view.panel.*;

/**
 * SmartShipMainFrame
 *
 * Main window + system tray support
 */
public class SmartShipMainFrame extends JFrame {

    // Controllers
    private final UserController userController;
    private final CustomerController customerController;
    private final ShipmentController shipmentController;
    private final PaymentController paymentController;
    private final DriverController driverController;

    private JPanel currentPanel;

    // Tray
    private TrayIcon trayIcon;
    private PopupMenu trayMenu;

    public SmartShipMainFrame() {
        this.userController = new UserController();
        this.customerController = new CustomerController();
        this.shipmentController = new ShipmentController();
        this.paymentController = new PaymentController();
        this.driverController = new DriverController();

        initializeFrame();
        initializeSystemTray();
        registerWindowListener();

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
        setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);

        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        ImageIcon icon = loadAppIcon();
        if (icon != null) {
            setIconImage(icon.getImage());
        }
    }

    // ===============================
    // Icon loaders (fixed)
    // ===============================
    private ImageIcon loadAppIcon() {
        // Try to load from classpath: /image/app.png
        try {
            java.net.URL url = getClass().getResource("/image/app.png");
            if (url != null) {
                return new ImageIcon(url);
            }
        } catch (Exception ignored) {}

        // Fallback: try relative file path "image/app.png"
        try {
            java.io.File f = new java.io.File("image/app.png");
            if (f.exists()) {
                return new ImageIcon(f.getAbsolutePath());
            }
        } catch (Exception ignored) {}

        System.err.println("[SmartShip] App icon not found.");
        return null;
    }

    private Image loadTrayImage() {
        ImageIcon icon = loadAppIcon();
        if (icon == null) {
            return null;
        }
        // Scale to a small tray size (Windows 16x16 or 24x24)
        int size = 16;
        return icon.getImage().getScaledInstance(size, size, Image.SCALE_SMOOTH);
    }
    
    // ===============================
    // System Tray
    // ===============================
    private void initializeSystemTray() {
        if (!SystemTray.isSupported()) {
            System.err.println("[SmartShip] System tray not supported.");
            return;
        }

        Image trayImage = loadTrayImage();
        if (trayImage == null) {
            System.err.println("[SmartShip] Tray image missing, tray icon disabled.");
            return;  // <-- prevents crash
        }

        SystemTray tray = SystemTray.getSystemTray();
        trayMenu = new PopupMenu();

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

        trayIcon = new TrayIcon(trayImage, "SmartShip Jamaica", trayMenu);
        trayIcon.setImageAutoSize(true);

        trayIcon.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override
            public void mouseClicked(java.awt.event.MouseEvent e) {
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

    // ===============================
    // Minimize to tray
    // ===============================
    private void registerWindowListener() {
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (SystemTray.isSupported()) {
                    setVisible(false);
                    JOptionPane.showMessageDialog(
                            null,
                            "SmartShip Jamaica is running in the system tray.",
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
    // Panels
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
    // Getters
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
    // Main
    // ===============================
    public static void main(String[] args) {
        SwingUtilities.invokeLater(SmartShipMainFrame::new);
    }
}
