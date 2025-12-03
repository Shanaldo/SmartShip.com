package view.panel;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

import controller.*;
import model.*;
import view.SmartShipMainFrame;
import java.io.*;
import java.net.Socket;

/*
 * LoginPanel 
 * ---------------
 */
public class LoginPanel extends JPanel {

    private JTextField usernameField;
    private JPasswordField passwordField;
    private JButton loginButton, signupButton, clearButton;
    private JLabel messageLabel;

    // Networking
    private Socket socket;
    private ObjectOutputStream out;
    private ObjectInputStream in;

    private final SmartShipMainFrame mainFrame;
    private final UserController userController;
    private final CustomerController customerController;

    // Theme colors
    private static final Color PRIMARY          = new Color(14, 107, 74);
    private static final Color ACCENT           = new Color(14, 107, 74);
    private static final Color GRADIENT_TOP     = new Color(230, 250, 240);
    private static final Color GRADIENT_BOTTOM  = new Color(205, 245, 225);
    private static final Font  PLACEHOLDER_FONT = new Font("Segoe UI Light", Font.ITALIC, 13);

    // ----------------------------------------------------
    // Constructors
    // ----------------------------------------------------
    public LoginPanel(SmartShipMainFrame mainFrame,
                      UserController userController,
                      CustomerController customerController) {
        this.mainFrame = mainFrame;
        this.userController = userController;
        this.customerController = customerController;

        // connect to the server
        try {
            socket = new Socket("127.0.0.1", 8040);   
            out = new ObjectOutputStream(socket.getOutputStream());
            out.flush();
            in  = new ObjectInputStream(socket.getInputStream());
            System.out.println("[Client] Connected to SmartShip server.");
        } catch (IOException e) {
            e.printStackTrace();
        }

        setLayout(new GridBagLayout());
        setOpaque(false);

        initializeComponents();
        buildLayout();
        registerListeners();
    }

   
    public LoginPanel(SmartShipMainFrame mainFrame, UserController userController) {
        this(mainFrame, userController, mainFrame.getCustomerController());
    }

    public LoginPanel(SmartShipMainFrame mainFrame,
                      UserController userController,
                      ShipmentController shipmentController,
                      PaymentController paymentController) {
        this(mainFrame, userController, mainFrame.getCustomerController());
    }

    // ----------------------------------------------------
    // Background
    // ----------------------------------------------------
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setPaint(new GradientPaint(0, 0, GRADIENT_TOP, 0, getHeight(), GRADIENT_BOTTOM));
        g2.fillRect(0, 0, getWidth(), getHeight());
        g2.dispose();
    }

    // ----------------------------------------------------
    // UI setup
    // ----------------------------------------------------
    private void initializeComponents() {
        usernameField = createTextField("Enter your username or TRN");
        passwordField = createPasswordField("Enter your password");

        loginButton  = createButton("Login", PRIMARY, Color.WHITE);
        signupButton = createButton("Sign Up", ACCENT, Color.WHITE);
        clearButton  = createOutlinedButton("Clear", PRIMARY);

        messageLabel = new JLabel(" ", JLabel.CENTER);
        messageLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
    }

    private void buildLayout() {
        JPanel card = new JPanel(new GridBagLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2d = (Graphics2D) g.create();

                g2d.setColor(new Color(0, 0, 0, 30));
                g2d.fillRoundRect(5, 5, getWidth() - 10, getHeight() - 10, 25, 25);

                g2d.setColor(Color.WHITE);
                g2d.fillRoundRect(0, 0, getWidth() - 10, getHeight() - 10, 25, 25);

                g2d.dispose();
            }
        };

        card.setPreferredSize(new Dimension(510, 460));
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(30, 40, 30, 40));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;


        ImageIcon rawLogo = new ImageIcon("src/image/SmartShipJA.png");
        Image scaledImage = rawLogo.getImage().getScaledInstance(310, 90, Image.SCALE_SMOOTH);
        ImageIcon logo = new ImageIcon(scaledImage);

        JLabel logoLabel = new JLabel(logo);
        logoLabel.setHorizontalAlignment(JLabel.CENTER);
        card.add(logoLabel, gbc);

        gbc.gridy++;
        JLabel title = new JLabel("___________________________________", JLabel.CENTER);
        title.setFont(new Font("Segoe UI Semibold", Font.BOLD, 22));
        title.setForeground(PRIMARY);
        card.add(title, gbc);

        gbc.gridy++;
        card.add(messageLabel, gbc);

        
        gbc.gridwidth = 1;
        gbc.gridy++;
        gbc.gridx = 0;
        JLabel userLabel = new JLabel("Username or TRN:");
        userLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        card.add(userLabel, gbc);

        gbc.gridx = 1;
        card.add(usernameField, gbc);

        gbc.gridy++;
        gbc.gridx = 0;
        JLabel passLabel = new JLabel("Password:");
        passLabel.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        card.add(passLabel, gbc);

        gbc.gridx = 1;
        card.add(passwordField, gbc);

        
        gbc.gridy++;
        gbc.gridx = 0;
        gbc.gridwidth = 2;

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 18, 8));
        buttons.setOpaque(false);
        buttons.add(loginButton);
        buttons.add(clearButton);
        buttons.add(signupButton);
        card.add(buttons, gbc);

        add(card);
    }

    // ----------------------------------------------------
    // Styled components
    // ----------------------------------------------------
    private JButton createButton(String text, Color bg, Color fg) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setBackground(bg);
        b.setForeground(fg);
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(true);
        b.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(95, 35));

        b.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) { b.setBackground(bg.brighter()); }
            @Override
            public void mouseExited (MouseEvent e) { b.setBackground(bg); }
        });

        return b;
    }

    private JButton createOutlinedButton(String text, Color outline) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setForeground(outline);
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(true);
        b.setBackground(Color.WHITE);
        b.setBorder(BorderFactory.createLineBorder(outline, 1, true));
        b.setPreferredSize(new Dimension(95, 35));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        b.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) { b.setBackground(new Color(245, 245, 245)); }
            @Override
            public void mouseExited (MouseEvent e) { b.setBackground(Color.WHITE); }
        });

        return b;
    }

    private JTextField createTextField(String placeholder) {
        JTextField field = new JTextField(20) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty() && !isFocusOwner()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setFont(PLACEHOLDER_FONT);
                    g2.setColor(new Color(150, 150, 150));
                    FontMetrics fm = g2.getFontMetrics();
                    int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(placeholder, 10, y);
                    g2.dispose();
                }
            }
        };
        styleInputField(field);
        return field;
    }

    private JPasswordField createPasswordField(String placeholder) {
        JPasswordField field = new JPasswordField(20) {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getPassword().length == 0 && !isFocusOwner()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setFont(PLACEHOLDER_FONT);
                    g2.setColor(new Color(150, 150, 150));
                    FontMetrics fm = g2.getFontMetrics();
                    int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
                    g2.drawString(placeholder, 10, y);
                    g2.dispose();
                }
            }
        };
        styleInputField(field);
        return field;
    }

    private void styleInputField(JTextField field) {
        field.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        field.setForeground(Color.BLACK);
        field.setBackground(Color.WHITE);
        field.setCaretColor(new Color(40, 120, 80));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200), 1, true),
                BorderFactory.createEmptyBorder(8, 10, 8, 10)
        ));
        field.setOpaque(true);

        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) { field.repaint(); }
            @Override
            public void focusLost  (FocusEvent e) { field.repaint(); }
        });
    }

    // ----------------------------------------------------
    // Logic
    // ----------------------------------------------------
    private void registerListeners() {
        loginButton.addActionListener(e -> handleLogin());
        clearButton.addActionListener(e -> clearFields());
        signupButton.addActionListener(e ->
                mainFrame.switchPanel(new CustomerSignupPanel(mainFrame, userController, customerController))
        );
        passwordField.addActionListener(e -> handleLogin());
    }

    private void handleLogin() {
        String identifier = usernameField.getText().trim();
        String password   = new String(passwordField.getPassword()).trim();

        if (identifier.isEmpty() || password.isEmpty()) {
            showMessage("Please enter valid credentials.", Color.RED);
            return;
        }

        Object user = requestLoginFromServer(identifier, password);

        // ================= CUSTOMER =================
        if (user instanceof Customer c) {

            boolean missingAddress =
                    c.getAddress() == null ||
                    c.getAddress().trim().isEmpty();

            if (missingAddress) {
      
                showMessage(
                        "Welcome, " + c.getUsername() + "! Please complete your address.",
                        new Color(255, 140, 0)
                );

                new Timer(700, e -> mainFrame.switchPanel(
                        new CustomerProfilePanel(
                                mainFrame,
                                c,
                                mainFrame.getCustomerController(),
                                CustomerProfilePanel.Tab.ADDRESS,
                                true
                        )
                )) {{
                    setRepeats(false);
                    start();
                }};
            } else {
          
                showMessage("Welcome, " + c.getUsername() + "!", new Color(0, 128, 0));
                new Timer(700, e -> mainFrame.switchPanel(
                        new CustomerDashboardPanel(mainFrame, c)
                )) {{
                    setRepeats(false);
                    start();
                }};
            }
            return;
        }

        // ================= CLERK =================
        if (user instanceof Clerk clerk) {
            showMessage("Welcome back, Clerk " + clerk.getName() + "!", new Color(0, 128, 0));
            new Timer(700, e -> mainFrame.switchPanel(
                    new ClerkDashboardPanel(mainFrame, clerk)
            )) {{
                setRepeats(false);
                start();
            }};
            return;
        }

        // ================= MANAGER =================
        if (user instanceof Manager m) {
            showMessage("Welcome, Manager " + m.getName() + "!", new Color(0, 128, 0));
            new Timer(700, e -> mainFrame.switchPanel(
                    new ManagerDashboardPanel(mainFrame, m)
            )) {{
                setRepeats(false);
                start();
            }};
            return;
        }

        // ================= DRIVER via UserController =================
        if (user instanceof Driver dFromUserController) {
            handleDriverLogin(dFromUserController, password);
            return;
        }

        // ================= DRIVER fallback via DriverController =================
        DriverController driverController = mainFrame.getDriverController();

        for (Driver d : driverController.getAllDrivers()) {
            if (d.getUsername().equalsIgnoreCase(identifier)
                    && d.getPassword().equals(password)) {
                handleDriverLogin(d, password);
                return;
            }
        }

        // ================= FAIL =================
        showMessage("Invalid credentials. Try again.", Color.RED);
    }

    private void handleDriverLogin(Driver d, String passwordUsed) {
        boolean usingDefault =
                "driver123".equals(passwordUsed) ||
                passwordUsed.equalsIgnoreCase(d.getLicenseNumber());

        if (usingDefault) {
            showMessage(
                    "Welcome " + d.getFullName()
                            + " — please change your default password.",
                    new Color(255, 140, 0)
            );
        } else {
            showMessage("Welcome, Driver " + d.getFullName() + "!", new Color(0, 128, 0));
        }

        boolean forcePasswordChange = usingDefault;

        new Timer(700, e -> mainFrame.switchPanel(
                new DriverDashboardPanel(mainFrame, d)
        )) {{
            setRepeats(false);
            start();
        }};
    }

    private void clearFields() {
        usernameField.setText("");
        passwordField.setText("");
        showMessage(" ", Color.BLACK);
        usernameField.repaint();
        passwordField.repaint();
    }

    private void showMessage(String text, Color color) {
        messageLabel.setText(text);
        messageLabel.setForeground(color);
    }

    // ----------------------------------------------------
    // Networking helper
    // ----------------------------------------------------
    private Object requestLoginFromServer(String identifier, String password) {
        if (socket == null || out == null || in == null) {
            try {
                userController.reloadCustomers();
            } catch (Exception ignored) {}
            return userController.login(identifier, password);
        }

        try {
            out.writeUTF("LOGIN");
            out.writeUTF(identifier);
            out.writeUTF(password);
            out.flush();

   
            boolean success = in.readBoolean();
            if (!success) {
                return null;
            }

            String role = in.readUTF();

            switch (role) {
                case "CUSTOMER":
                    return (Customer) in.readObject();
                case "CLERK":
                    return (Clerk) in.readObject();
                case "MANAGER":
                    return (Manager) in.readObject();
                case "DRIVER":
                    return (Driver) in.readObject();
                default:
                    return null;
            }

        } catch (Exception e) {
            e.printStackTrace();
            try {
                userController.reloadCustomers();
            } catch (Exception ignored) {}
            return userController.login(identifier, password);
        }
    }
}
