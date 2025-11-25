package view.panel;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.awt.event.*;
import controller.*;
import model.*;
import view.SmartShipMainFrame;

/**
 * CustomerSignupPanel
 *
 * Allows new customers to register for a SmartShip Jamaica account.
 * Features:
 *  - Inline field validation and clear feedback messages.
 *  - Password strength indicator with live updates.
 *  - Placeholder text for a clean, guided user experience.
 *  - Plain-text password storage (for simplicity, not production use).
 *
 * Designed for clarity, safety, and user-friendliness.
 */
public class CustomerSignupPanel extends JPanel {

    // === Placeholder constants (used for guidance and reset) ===
    private static final String PH_USERNAME = "John Doe";
    private static final String PH_TRN = "123456789";
    private static final String PH_PHONE = "876-555-1234";
    private static final String PH_EMAIL = "example@gmail.com";

    // === UI Components ===
    private JTextField usernameField, emailField, trnField, phoneField;
    private JPasswordField passwordField, confirmPasswordField;
    private JLabel messageLabel, passwordHintLabel, passwordStrengthLabel;
    private JButton signupBtn, clearBtn, backBtn;

    // === References to controllers and main frame ===
    private final SmartShipMainFrame mainFrame;
    private final UserController userController;
    private final CustomerController customerController;

    // === Constructor ===
    public CustomerSignupPanel(SmartShipMainFrame mainFrame,
                               UserController userController,
                               CustomerController customerController) {
        this.mainFrame = mainFrame;
        this.userController = userController;
        this.customerController = customerController;

        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(20, 50, 20, 50));

        initializeComponents();
        addComponentsToPanel();
        registerListeners();
    }

    // === Initialize all components and visual hints ===
    private void initializeComponents() {
        usernameField = createPlaceholderField(PH_USERNAME);
        emailField = createPlaceholderField(PH_EMAIL);

        trnField = new JTextField(15);
        trnField.setDocument(new LengthRestrictedDocument(9, true)); // Only digits, 9 max
        trnField = attachPlaceholder(trnField, PH_TRN);

        phoneField = new JTextField(15);
        phoneField.setDocument(new LengthRestrictedDocument(12, false)); // Allows digits and hyphens
        phoneField = attachPlaceholder(phoneField, PH_PHONE);

        passwordField = new JPasswordField(15);
        confirmPasswordField = new JPasswordField(15);

        // Password hint (rules)
        passwordHintLabel = new JLabel("<html>"
                + "At least one uppercase letter<br>"
                + "At least one lowercase letter<br>"
                + "At least one number<br>"
                + "At least one special character (!@#$%^&*())<br>"
                + "Minimum 8 characters"
                + "</html>");
        passwordHintLabel.setFont(new Font("Segoe UI", Font.ITALIC, 11));
        passwordHintLabel.setForeground(Color.GRAY);

        passwordStrengthLabel = new JLabel("");
        passwordStrengthLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));

        messageLabel = new JLabel(" ", JLabel.CENTER);
        messageLabel.setFont(new Font("Segoe UI", Font.BOLD, 13));

        signupBtn = new JButton("Sign Up");
        clearBtn = new JButton("Clear");
        backBtn = new JButton("Back to Login");
    }

    // === Add all components to panel with GridBagLayout ===
    private void addComponentsToPanel() {
        JLabel title = new JLabel("Create Customer Account", JLabel.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        add(title, BorderLayout.NORTH);

        JPanel formPanel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 10, 6, 10);
        gbc.anchor = GridBagConstraints.WEST;
        int row = 0;

        // Username
        gbc.gridx = 0; gbc.gridy = row;
        formPanel.add(new JLabel("Full Name (First & Last):"), gbc);
        gbc.gridx = 1;
        formPanel.add(usernameField, gbc);

        // TRN
        gbc.gridx = 0; gbc.gridy = ++row;
        formPanel.add(new JLabel("TRN:"), gbc);
        gbc.gridx = 1;
        formPanel.add(trnField, gbc);

        // Phone
        gbc.gridx = 0; gbc.gridy = ++row;
        formPanel.add(new JLabel("Phone Number:"), gbc);
        gbc.gridx = 1;
        formPanel.add(phoneField, gbc);

        // Email
        gbc.gridx = 0; gbc.gridy = ++row;
        formPanel.add(new JLabel("Email Address:"), gbc);
        gbc.gridx = 1;
        formPanel.add(emailField, gbc);

        // Password
        gbc.gridx = 0; gbc.gridy = ++row;
        formPanel.add(new JLabel("Password:"), gbc);
        gbc.gridx = 1;
        formPanel.add(passwordField, gbc);
        gbc.gridx = 2;
        formPanel.add(passwordStrengthLabel, gbc);

        // Password hint
        gbc.gridx = 1; gbc.gridy = ++row;
        formPanel.add(passwordHintLabel, gbc);

        // Confirm Password
        gbc.gridx = 0; gbc.gridy = ++row;
        formPanel.add(new JLabel("Confirm Password:"), gbc);
        gbc.gridx = 1;
        formPanel.add(confirmPasswordField, gbc);

        // Validation feedback label
        gbc.gridx = 0; gbc.gridy = ++row;
        gbc.gridwidth = 3;
        gbc.anchor = GridBagConstraints.CENTER;
        formPanel.add(messageLabel, gbc);

        add(formPanel, BorderLayout.CENTER);

        // Bottom control buttons
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 5));
        buttonPanel.add(signupBtn);
        buttonPanel.add(clearBtn);
        buttonPanel.add(backBtn);
        add(buttonPanel, BorderLayout.SOUTH);
    }

    // === Register event listeners ===
    private void registerListeners() {
        // Live password strength monitor
        passwordField.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { updatePasswordStrength(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { updatePasswordStrength(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { updatePasswordStrength(); }
        });

        // Signup logic trigger
        signupBtn.addActionListener(e -> handleSignup());

        // Clear form
        clearBtn.addActionListener(e -> clearFields());

        // Navigate back to login screen
        backBtn.addActionListener(e ->
                mainFrame.switchPanel(new LoginPanel(mainFrame, userController, customerController))
        );
    }

    // === Signup Logic ===
    private void handleSignup() {
        showMessage(" ", Color.BLACK);

        // Read field values, ignoring placeholders
        String username = readFieldValue(usernameField, PH_USERNAME);
        String password = new String(passwordField.getPassword());
        String confirmPassword = new String(confirmPasswordField.getPassword());
        String email = readFieldValue(emailField, PH_EMAIL);
        String trn = readFieldValue(trnField, PH_TRN);
        String phone = readFieldValue(phoneField, PH_PHONE);

        // --- Validation sequence ---
        if (username.isEmpty() || password.isEmpty() || confirmPassword.isEmpty()
                || email.isEmpty() || trn.isEmpty() || phone.isEmpty()) {
            showMessage("All fields are required.", Color.RED);
            return;
        }

        if (!username.matches("^[A-Z][a-z]+\\s[A-Z][a-z]+$")) {
            showMessage("Enter first & last name (capitalize both).", Color.RED);
            return;
        }

        if (!trn.matches("^\\d{9}$")) {
            showMessage("TRN must be exactly 9 digits.", Color.RED);
            return;
        }

        if (!phone.matches("^(\\d{10}|\\d{3}-\\d{3}-\\d{4})$")) {
            showMessage("Phone must be 10 digits or 876-555-1234 format.", Color.RED);
            return;
        }

        if (!email.matches("^[A-Za-z0-9._%+-]+@(gmail|yahoo|outlook|hotmail|icloud)\\.[A-Za-z]{2,6}$")) {
            showMessage("Invalid or unsupported email domain.", Color.RED);
            return;
        }

        if (!password.equals(confirmPassword)) {
            showMessage("Passwords do not match.", Color.RED);
            return;
        }

        if (!password.matches("^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[!@#$%^&*()]).{8,}$")) {
            showMessage("Weak password: follow password rules.", Color.RED);
            return;
        }

        // --- Check for duplicates ---
        boolean exists = customerController.getAllCustomers().stream()
                .anyMatch(c -> c.getTrn().equals(trn));
        if (exists) {
            showMessage("An account already exists with this TRN.", Color.RED);
            return;
        }

        // --- Create and save new customer ---
        Customer newCustomer = new Customer(username, password, email, trn, phone);
        boolean success = customerController.addCustomer(newCustomer);

        if (!success) {
            showMessage("Signup failed. Please try again.", Color.RED);
            return;
        }

        // --- Success: Notify and redirect ---
        showMessage("Signup successful! Redirecting...", new Color(0, 128, 0));

        // Reload customers so login recognizes new accounts immediately
        userController.reloadCustomers();

        Timer timer = new Timer(1000, e ->
                mainFrame.switchPanel(new LoginPanel(mainFrame, userController, customerController))
        );
        timer.setRepeats(false);
        timer.start();

        clearFields();
    }

    // === Password Strength Indicator ===
    private void updatePasswordStrength() {
        String password = new String(passwordField.getPassword());
        if (password.isEmpty()) {
            passwordStrengthLabel.setText("");
            return;
        }

        int strength = calculatePasswordStrength(password);
        if (strength < 30) {
            passwordStrengthLabel.setText("Weak");
            passwordStrengthLabel.setForeground(Color.RED);
        } else if (strength < 75) {
            passwordStrengthLabel.setText("Medium");
            passwordStrengthLabel.setForeground(Color.ORANGE);
        } else {
            passwordStrengthLabel.setText("Strong");
            passwordStrengthLabel.setForeground(new Color(0, 128, 0));
        }
    }

    /** Calculates a rough score for password complexity. */
    private int calculatePasswordStrength(String password) {
        int score = 0;
        if (password.length() >= 8) score += 30;
        if (password.matches(".*[A-Z].*")) score += 20;
        if (password.matches(".*[a-z].*")) score += 20;
        if (password.matches(".*[0-9].*")) score += 15;
        if (password.matches(".*[!@#$%^&*()].*")) score += 15;
        return Math.min(score, 100);
    }

    // === Utility Methods ===

    /** Reads user input safely, ignoring placeholder defaults. */
    private String readFieldValue(JTextField field, String placeholder) {
        String text = field.getText();
        return (text == null || text.equals(placeholder)) ? "" : text.trim();
    }

    /** Displays a message below the form. */
    private void showMessage(String text, Color color) {
        messageLabel.setText(text);
        messageLabel.setForeground(color);
    }

    /** Resets all fields and visual hints to default state. */
    private void clearFields() {
        usernameField.setText(PH_USERNAME);
        usernameField.setForeground(Color.GRAY);
        trnField.setText(PH_TRN);
        trnField.setForeground(Color.GRAY);
        phoneField.setText(PH_PHONE);
        phoneField.setForeground(Color.GRAY);
        emailField.setText(PH_EMAIL);
        emailField.setForeground(Color.GRAY);
        passwordField.setText("");
        confirmPasswordField.setText("");
        passwordStrengthLabel.setText("");
        showMessage(" ", Color.BLACK);
    }

    // === Input Restriction Helper Class ===
    /**
     * A custom PlainDocument that restricts text length and content type.
     * - numericOnly: allows digits only
     * - otherwise allows digits and hyphens
     */
    class LengthRestrictedDocument extends PlainDocument {
        private final int maxLength;
        private final boolean numericOnly;

        public LengthRestrictedDocument(int maxLength, boolean numericOnly) {
            this.maxLength = maxLength;
            this.numericOnly = numericOnly;
        }

        @Override
        public void insertString(int offset, String str, AttributeSet attr) throws BadLocationException {
            if (str == null) return;
            String allowedRegex = numericOnly ? "\\d*" : "[\\d-]*";
            if (!str.matches(allowedRegex)) return;
            if ((getLength() + str.length()) <= maxLength) {
                super.insertString(offset, str, attr);
            }
        }
    }

    // === Placeholder Logic ===
    /** Creates a text field with automatic placeholder behavior. */
    private JTextField createPlaceholderField(String placeholder) {
        JTextField field = new JTextField(15);
        field.putClientProperty("isPlaceholderActive", true);
        field.setForeground(Color.GRAY);
        field.setText(placeholder);

        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (Boolean.TRUE.equals(field.getClientProperty("isPlaceholderActive"))) {
                    field.setText("");
                    field.setForeground(Color.BLACK);
                    field.putClientProperty("isPlaceholderActive", false);
                }
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (field.getText().isEmpty()) {
                    field.setText(placeholder);
                    field.setForeground(Color.GRAY);
                    field.putClientProperty("isPlaceholderActive", true);
                }
            }
        });
        return field;
    }

    /** Attaches placeholder support to an existing text field. */
    private JTextField attachPlaceholder(JTextField field, String placeholder) {
        field.setForeground(Color.GRAY);
        field.setText(placeholder);
        field.putClientProperty("isPlaceholderActive", true);

        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                if (Boolean.TRUE.equals(field.getClientProperty("isPlaceholderActive"))) {
                    field.setText("");
                    field.setForeground(Color.BLACK);
                    field.putClientProperty("isPlaceholderActive", false);
                }
            }

            @Override
            public void focusLost(FocusEvent e) {
                if (field.getText().isEmpty()) {
                    field.setText(placeholder);
                    field.setForeground(Color.GRAY);
                    field.putClientProperty("isPlaceholderActive", true);
                }
            }
        });
        return field;
    }
}
