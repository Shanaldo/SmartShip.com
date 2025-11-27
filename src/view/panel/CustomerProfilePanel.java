package view.panel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.List;

import controller.CustomerController;
import model.Customer;
import view.SmartShipMainFrame;

public class CustomerProfilePanel extends JPanel {

    public enum Tab {
        PERSONAL, ADDRESS, SECURITY, PICKUP
    }

    private final SmartShipMainFrame mainFrame;
    private final CustomerController customerController;
    private final Customer customer;

    // We are forcing the user to fill address on first login
    private boolean forceAddress = false;
    private Tab startTab = Tab.PERSONAL;

    // References
    private JTabbedPane tabbedPane;
    private JButton backButton;

    // Colors
    private static final Color PRIMARY      = new Color(10, 45, 50);
    private static final Color MAIN_BG      = new Color(245, 248, 250);
    private static final Color CARD_BG      = Color.WHITE;
    private static final Color FIELD_BORDER = new Color(200, 205, 210);

    private static final Color PRIMARY_BTN_BG     = new Color(46, 158, 91);
    private static final Color PRIMARY_BTN_FG     = Color.WHITE;
    private static final Color SECONDARY_BTN_BG   = new Color(230, 230, 230);
    private static final Color SECONDARY_BTN_FG   = new Color(80, 80, 80);

    // Pickup locations (dropdown)
    private static final String[] PICKUP_LOCATIONS = {
            "May Pen",
            "Kingston",
            "Spanish Town",
            "Mandeville",
            "Montego Bay",
            "Negril",
            "Ocho Rios",
            "Portmore",
            "Savanna-la-Mar",
            "Falmouth",
            "St. Ann's Bay",
            "Port Antonio"
    };

    // Personal tab fields
    private JTextField firstNameField;
    private JTextField lastNameField;
    private JTextField phoneField;
    private JTextField emailField;
    private JTextField trnField;
    private JComboBox<String> pickupCombo;

    private JButton personalEnableBtn;
    private JButton personalSaveBtn;

    // Address tab fields (encoded into single Customer.address string)
    private JTextField addr1Field;
    private JTextField addr2Field;
    private JTextField cityField;
    private JTextField stateField;
    private JTextField zipField;
    private JTextField countryField;

    private JButton addressEnableBtn;
    private JButton addressSaveBtn;

    // Security tab fields
    private JPasswordField currentPwdField;
    private JPasswordField newPwdField;
    private JPasswordField confirmPwdField;

    private JButton securityEnableBtn;
    private JButton securitySaveBtn;

    // --------------------------------------------------------------------
    // Constructors
    // --------------------------------------------------------------------
    public CustomerProfilePanel(SmartShipMainFrame mainFrame,
                                Customer customer,
                                CustomerController customerController) {
        this(mainFrame, customer, customerController, Tab.PERSONAL, false);
    }

    // used from LoginPanel when we want to force the Address tab
    public CustomerProfilePanel(SmartShipMainFrame mainFrame,
                                Customer customer,
                                CustomerController customerController,
                                Tab startTab,
                                boolean forceAddress) {
        this.mainFrame = mainFrame;
        this.customer = customer;
        this.customerController = customerController;
        this.startTab = startTab;
        this.forceAddress = forceAddress;

        setLayout(new BorderLayout());
        setBackground(MAIN_BG);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildTabs(), BorderLayout.CENTER);

        populateFromModel();
    }

    // --------------------------------------------------------------------
    // Header
    // --------------------------------------------------------------------
    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PRIMARY);
        header.setBorder(new EmptyBorder(10, 20, 10, 20));

        JLabel title = new JLabel("My Profile");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));

        backButton = new JButton("← Back");
        backButton.setFont(new Font("Segoe UI", Font.BOLD, 13));
        backButton.setForeground(PRIMARY);
        backButton.setBackground(Color.WHITE);
        backButton.setFocusPainted(false);
        backButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        backButton.setBorder(new EmptyBorder(6, 14, 6, 14));

        if (forceAddress) {
            // first-login address mode → can't go back yet until address is filled
            backButton.setEnabled(false);
        } else {
            backButton.addActionListener(e ->
                    mainFrame.switchPanel(new CustomerDashboardPanel(mainFrame, customer)));
        }

        header.add(title, BorderLayout.WEST);
        header.add(backButton, BorderLayout.EAST);
        return header;
    }

    // --------------------------------------------------------------------
    // Tabs
    // --------------------------------------------------------------------
    private JComponent buildTabs() {
        tabbedPane = new JTabbedPane();
        tabbedPane.setFont(new Font("Segoe UI", Font.BOLD, 13));

        tabbedPane.addTab("Personal Info", buildPersonalTab());
        tabbedPane.addTab("Address",       buildAddressTab());
        tabbedPane.addTab("Security",      buildSecurityTab());
        tabbedPane.addTab("Authorized Pickup", buildPickupTab());

        if (forceAddress) {
            // Force them to the Address tab and disable others
            tabbedPane.setSelectedIndex(1);        // Address
            tabbedPane.setEnabledAt(0, false);     // Personal
            tabbedPane.setEnabledAt(2, false);     // Security
            tabbedPane.setEnabledAt(3, false);     // Pickup
        } else {
            // Normal behavior → start on whichever tab they moved to next
            switch (startTab) {
                case ADDRESS  -> tabbedPane.setSelectedIndex(1);
                case SECURITY -> tabbedPane.setSelectedIndex(2);
                case PICKUP   -> tabbedPane.setSelectedIndex(3);
                default       -> tabbedPane.setSelectedIndex(0);
            }
        }

        return tabbedPane;
    }

    // ------------------ Personal Info Tab ------------------
    private JComponent buildPersonalTab() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MAIN_BG);
        root.setBorder(new EmptyBorder(18, 24, 24, 24));

        JLabel heading = new JLabel("Personal Information");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 20));
        heading.setForeground(PRIMARY);

        JLabel sub = new JLabel("Update your personal details and contact information");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(new Color(90, 100, 110));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(heading, BorderLayout.NORTH);
        top.add(sub, BorderLayout.SOUTH);

        root.add(top, BorderLayout.NORTH);

        JPanel card = buildFormCard();
        GridBagConstraints gbc = baseGbc();
        firstNameField = addLabeledField(card, "First Name*", gbc, 0, 0);
        lastNameField  = addLabeledField(card, "Last Name*",  gbc, 1, 0);

        phoneField     = addLabeledField(card, "Phone Number*",   gbc, 0, 1);
        emailField     = addLabeledField(card, "Email Address*",   gbc, 1, 1);

        trnField       = addLabeledField(card, "TRN", gbc, 0, 2);
        trnField.setEditable(false);

        // Pickup dropdown
        pickupCombo    = addLabeledCombo(card, "Pickup Location (Store)", gbc, 0, 3);
        pickupCombo.setEnabled(false);

        root.add(card, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        buttons.setOpaque(false);

        personalEnableBtn = makePrimaryButton("Enable Edit");
        personalSaveBtn   = makeSecondaryButton("Update Profile");
        personalSaveBtn.setEnabled(false);

        personalEnableBtn.addActionListener(this::enablePersonalEdit);
        personalSaveBtn.addActionListener(this::savePersonalInfo);

        buttons.add(personalEnableBtn);
        buttons.add(personalSaveBtn);

        root.add(buttons, BorderLayout.SOUTH);

        setPersonalEditable(false);
        return root;
    }

    // ------------------ Address Tab ------------------
    private JComponent buildAddressTab() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MAIN_BG);
        root.setBorder(new EmptyBorder(18, 24, 24, 24));

        JLabel heading = new JLabel("Address Management");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 20));
        heading.setForeground(PRIMARY);

        JLabel sub = new JLabel("Manage your delivery and billing addresses");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(new Color(90, 100, 110));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(heading, BorderLayout.NORTH);
        top.add(sub, BorderLayout.SOUTH);

        root.add(top, BorderLayout.NORTH);

        JPanel card = buildFormCard();
        GridBagConstraints gbc = baseGbc();

        addr1Field   = addLabeledField(card, "Address Line 1*",  gbc, 0, 0);
        addr2Field   = addLabeledField(card, "Address Line 2",   gbc, 1, 0);
        cityField    = addLabeledField(card, "Parish/City*",     gbc, 0, 1);
        stateField   = addLabeledField(card, "State (if applicable)", gbc, 1, 1);
        zipField     = addLabeledField(card, "ZIP / Postal Code", gbc, 0, 2);
        countryField = addLabeledField(card, "Country*",         gbc, 1, 2);

        root.add(card, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        buttons.setOpaque(false);

        addressEnableBtn = makePrimaryButton("Enable Edit");
        addressSaveBtn   = makeSecondaryButton("Update Address");
        addressSaveBtn.setEnabled(false);

        addressEnableBtn.addActionListener(this::enableAddressEdit);
        addressSaveBtn.addActionListener(this::saveAddressInfo);

        buttons.add(addressEnableBtn);
        buttons.add(addressSaveBtn);

        root.add(buttons, BorderLayout.SOUTH);

        setAddressEditable(false);
        return root;
    }

    // ------------------ Security Tab ------------------
    private JComponent buildSecurityTab() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MAIN_BG);
        root.setBorder(new EmptyBorder(18, 24, 24, 24));

        JLabel heading = new JLabel("Security Settings");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 20));
        heading.setForeground(PRIMARY);

        JLabel sub = new JLabel("Update your password and security preferences");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(new Color(90, 100, 110));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(heading, BorderLayout.NORTH);
        top.add(sub, BorderLayout.SOUTH);

        root.add(top, BorderLayout.NORTH);

        JPanel card = buildFormCard();
        GridBagConstraints gbc = baseGbc();

        currentPwdField = addLabeledPassword(card, "Current Password*", gbc, 0);
        newPwdField     = addLabeledPassword(card, "New Password*",     gbc, 1);
        confirmPwdField = addLabeledPassword(card, "Confirm Password*", gbc, 2);

        root.add(card, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        buttons.setOpaque(false);

        securityEnableBtn = makePrimaryButton("Enable Edit");
        securitySaveBtn   = makeSecondaryButton("Update Password");
        securitySaveBtn.setEnabled(false);

        securityEnableBtn.addActionListener(this::enableSecurityEdit);
        securitySaveBtn.addActionListener(this::saveSecurityInfo);

        buttons.add(securityEnableBtn);
        buttons.add(securitySaveBtn);

        root.add(buttons, BorderLayout.SOUTH);

        setSecurityEditable(false);
        return root;
    }

    // ------------------ Authorized Pickup Tab (placeholder) ------------------
    private JComponent buildPickupTab() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MAIN_BG);
        root.setBorder(new EmptyBorder(18, 24, 24, 24));

        JLabel heading = new JLabel("Authorized Pickup");
        heading.setFont(new Font("Segoe UI", Font.BOLD, 20));
        heading.setForeground(PRIMARY);

        JLabel sub = new JLabel("Manage people who are allowed to collect packages on your behalf.");
        sub.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        sub.setForeground(new Color(90, 100, 110));

        JLabel comingSoon = new JLabel("Authorized pickup management coming soon...", JLabel.CENTER);
        comingSoon.setFont(new Font("Segoe UI", Font.ITALIC, 14));
        comingSoon.setForeground(new Color(110, 110, 120));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(heading, BorderLayout.NORTH);
        top.add(sub, BorderLayout.SOUTH);

        root.add(top, BorderLayout.NORTH);
        root.add(comingSoon, BorderLayout.CENTER);

        return root;
    }

    // --------------------------------------------------------------------
    // Form helpers
    // --------------------------------------------------------------------
    private JPanel buildFormCard() {
        JPanel card = new JPanel(new GridBagLayout());
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(230, 235, 240)),
                new EmptyBorder(20, 20, 20, 20)
        ));
        return card;
    }

    private GridBagConstraints baseGbc() {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 0.5;
        return gbc;
    }

    private JTextField addLabeledField(JPanel parent, String label,
                                       GridBagConstraints gbc, int col, int row) {
        gbc.gridx = col;
        gbc.gridy = row * 2;
        gbc.gridwidth = 1;

        JLabel l = new JLabel(label);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        parent.add(l, gbc);

        gbc.gridy = row * 2 + 1;
        JTextField field = new JTextField();
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FIELD_BORDER),
                new EmptyBorder(4, 6, 4, 6)
        ));
        parent.add(field, gbc);
        return field;
    }

    private JComboBox<String> addLabeledCombo(JPanel parent, String label,
                                              GridBagConstraints gbc, int col, int row) {
        gbc.gridx = col;
        gbc.gridy = row * 2;
        gbc.gridwidth = 2; // make it span nicely

        JLabel l = new JLabel(label);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        parent.add(l, gbc);

        gbc.gridy = row * 2 + 1;
        JComboBox<String> combo = new JComboBox<>(PICKUP_LOCATIONS);
        combo.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        combo.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FIELD_BORDER),
                new EmptyBorder(2, 4, 2, 4)
        ));
        parent.add(combo, gbc);
        return combo;
    }

    private JPasswordField addLabeledPassword(JPanel parent, String label,
                                              GridBagConstraints gbc, int row) {
        gbc.gridx = 0;
        gbc.gridy = row * 2;
        gbc.gridwidth = 2;

        JLabel l = new JLabel(label);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        parent.add(l, gbc);

        gbc.gridy = row * 2 + 1;
        JPasswordField field = new JPasswordField();
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FIELD_BORDER),
                new EmptyBorder(4, 6, 4, 6)
        ));
        parent.add(field, gbc);
        return field;
    }

    private JButton makePrimaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setBackground(new Color(10,45,50));
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(8, 16, 8, 16));
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setBorderPainted(false);
        return b;
    }

    private JButton makeSecondaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        styleSecondaryButton(b);
        return b;
    }

    private void styleSecondaryButton(JButton b) {
        b.setBackground(SECONDARY_BTN_BG);
        b.setForeground(SECONDARY_BTN_FG);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(new EmptyBorder(8, 16, 8, 16));
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setBorderPainted(false);
    }

    // --------------------------------------------------------------------
    // Populate from model
    // --------------------------------------------------------------------
    private void populateFromModel() {
        // Split username into first + last just for display
        String username = safe(customer.getUsername());
        String first = username;
        String last = "";
        if (username.contains(" ")) {
            int space = username.indexOf(' ');
            first = username.substring(0, space);
            last = username.substring(space + 1);
        }

        if (firstNameField != null) firstNameField.setText(first);
        if (lastNameField  != null) lastNameField.setText(last);

        if (phoneField != null) phoneField.setText(safe(customer.getPhone()));
        if (emailField != null) emailField.setText(safe(customer.getEmail()));
        if (trnField   != null) trnField.setText(safe(customer.getTrn()));

        if (pickupCombo != null) {
            // default to first location for now
            pickupCombo.setSelectedIndex(0);
        }

        // Address decoding: we store "a1 | a2 | city | state | zip | country"
        String addr = safe(customer.getAddress());
        String[] parts = addr.split("\\|");
        String a1 = parts.length > 0 ? parts[0].trim() : "";
        String a2 = parts.length > 1 ? parts[1].trim() : "";
        String city = parts.length > 2 ? parts[2].trim() : "";
        String state = parts.length > 3 ? parts[3].trim() : "";
        String zip = parts.length > 4 ? parts[4].trim() : "";
        String country = parts.length > 5 ? parts[5].trim() : "";

        if (addr1Field    != null) addr1Field.setText(a1);
        if (addr2Field    != null) addr2Field.setText(a2);
        if (cityField     != null) cityField.setText(city);
        if (stateField    != null) stateField.setText(state);
        if (zipField      != null) zipField.setText(zip);
        if (countryField  != null) countryField.setText(country);
    }

    // --------------------------------------------------------------------
    // Enable / disable editing
    // --------------------------------------------------------------------
    private void setPersonalEditable(boolean editable) {
        // names and TRN stay read-only
        firstNameField.setEditable(editable);
        lastNameField.setEditable(editable);
        trnField.setEditable(false);

        phoneField.setEditable(editable);
        emailField.setEditable(editable);
        pickupCombo.setEnabled(editable);
    }

    private void setAddressEditable(boolean editable) {
        addr1Field.setEditable(editable);
        addr2Field.setEditable(editable);
        cityField.setEditable(editable);
        stateField.setEditable(editable);
        zipField.setEditable(editable);
        countryField.setEditable(editable);
    }

    private void setSecurityEditable(boolean editable) {
        currentPwdField.setEditable(editable);
        newPwdField.setEditable(editable);
        confirmPwdField.setEditable(editable);
    }

    // --------------------------------------------------------------------
    // Button handlers
    // --------------------------------------------------------------------
    private void enablePersonalEdit(ActionEvent e) {
        setPersonalEditable(true);
        personalSaveBtn.setEnabled(true);
        styleSecondaryButton(personalSaveBtn); 
    }

    private void enableAddressEdit(ActionEvent e) {
        setAddressEditable(true);
        addressSaveBtn.setEnabled(true);
        styleSecondaryButton(addressSaveBtn);
    }

    private void enableSecurityEdit(ActionEvent e) {
        setSecurityEditable(true);
        securitySaveBtn.setEnabled(true);
        styleSecondaryButton(securitySaveBtn);
    }

    // --------------------------------------------------------------------
    // Button handlers
    // --------------------------------------------------------------------
    private void savePersonalInfo(ActionEvent e) {
        String first = firstNameField.getText().trim();
        String last  = lastNameField.getText().trim();
        String phone = phoneField.getText().trim();
        String email = emailField.getText().trim();

        if (first.isEmpty() || last.isEmpty() ||
                phone.isEmpty() || email.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "First name, last name, phone and email are required.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Simple validation for names (letters / spaces / hyphen / apostrophe)
        if (!first.matches("[A-Za-z\\s'-]{2,}") ||
                !last.matches("[A-Za-z\\s'-]{2,}")) {
            JOptionPane.showMessageDialog(this,
                    "Please enter a valid first and last name.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Phone validation (same pattern as Customer.isValidPhone)
        if (!phone.matches("^(\\d{10}|\\d{3}-\\d{3}-\\d{4})$")) {
            JOptionPane.showMessageDialog(this,
                    "Phone must be 10 digits or in the format 876-555-1234.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Email validation (same pattern as Customer.isValidEmail)
        String emailRegex = "^[A-Za-z0-9._%+-]+@(gmail|yahoo|outlook|hotmail|icloud)\\.[A-Za-z]{2,6}$";
        if (!email.matches(emailRegex)) {
            JOptionPane.showMessageDialog(this,
                    "Please enter a valid email (gmail, yahoo, outlook, hotmail, icloud).",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // --- Update model ---
        customer.setUsername(first + " " + last);
        customer.setPhone(phone);
        customer.setEmail(email);

        @SuppressWarnings("unused")
        String pickupLocation = (String) pickupCombo.getSelectedItem();

        // --- Save to DB (and file backup) ---
        boolean ok = customerController.updateCustomer(customer);
        if (!ok) {
            JOptionPane.showMessageDialog(this,
                    "Could not save profile to the database. Please try again.",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        setPersonalEditable(false);
        personalSaveBtn.setEnabled(false);

        JOptionPane.showMessageDialog(this,
                "Profile updated successfully.",
                "Saved", JOptionPane.INFORMATION_MESSAGE);

        // refresh fields from (possibly reloaded) model
        populateFromModel();
    }

    private void saveAddressInfo(ActionEvent e) {
        String a1      = addr1Field.getText().trim();
        String city    = cityField.getText().trim();
        String state   = stateField.getText().trim();
        String country = countryField.getText().trim();

        boolean isJamaica = country.equalsIgnoreCase("jamaica");

        // basic required fields
        if (a1.isEmpty() || city.isEmpty() || country.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "Please fill in all required address fields (*).",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // state required only for non-Jamaica countries
        if (!isJamaica && state.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "State is required for countries outside Jamaica.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String encoded = String.join(" | ",
                a1,
                addr2Field.getText().trim(),
                city,
                state,
                zipField.getText().trim(),
                country
        );

        // --- Save to DB (and file backup) via controller ---
        boolean ok = customerController.updateAddress(customer, encoded);
        if (!ok) {
            JOptionPane.showMessageDialog(this,
                    "Could not save address to the database. Please try again.",
                    "Database Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        setAddressEditable(false);
        addressSaveBtn.setEnabled(false);

        JOptionPane.showMessageDialog(this,
                "Address updated successfully.",
                "Saved", JOptionPane.INFORMATION_MESSAGE);

        // If we were forcing address on first login, unlock everything
        if (forceAddress) {
            forceAddress = false;
            if (tabbedPane != null) {
                tabbedPane.setEnabledAt(0, true);
                tabbedPane.setEnabledAt(2, true);
                tabbedPane.setEnabledAt(3, true);
            }
            if (backButton != null) {
                backButton.setEnabled(true);
                backButton.addActionListener(ev ->
                        mainFrame.switchPanel(new CustomerDashboardPanel(mainFrame, customer)));
            }
        }
    }

    private void saveSecurityInfo(ActionEvent e) {
        String current = new String(currentPwdField.getPassword());
        String newPwd  = new String(newPwdField.getPassword());
        String confirm = new String(confirmPwdField.getPassword());

        if (newPwd.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "New password cannot be empty.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (!newPwd.equals(confirm)) {
            JOptionPane.showMessageDialog(this,
                    "New password and confirmation do not match.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // --- Update DB (and file backup) via controller ---
        boolean ok = customerController.changePassword(customer, current, newPwd);
        if (!ok) {
            JOptionPane.showMessageDialog(this,
                    "Current password is incorrect or database error occurred.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        setSecurityEditable(false);
        securitySaveBtn.setEnabled(false);
        currentPwdField.setText("");
        newPwdField.setText("");
        confirmPwdField.setText("");

        JOptionPane.showMessageDialog(this,
                "Password updated successfully.",
                "Saved", JOptionPane.INFORMATION_MESSAGE);
    }

    // --------------------------------------------------------------------
    // Persistence helper (update single customer and save file)
    // --------------------------------------------------------------------
    private void persistCustomer() {
        List<Customer> all = customerController.getAllCustomers();
        for (int i = 0; i < all.size(); i++) {
            if (all.get(i).getTrn().equalsIgnoreCase(customer.getTrn())) {
                all.set(i, customer);
                break;
            }
        }
        customerController.reloadCustomers();
    }

    private String safe(String s) {
        return (s == null) ? "" : s;
    }
}
