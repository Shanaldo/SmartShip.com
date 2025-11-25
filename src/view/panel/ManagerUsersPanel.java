package view.panel;

import controller.UserController;
import model.Clerk;
import model.Customer;
import model.Manager;
import view.SmartShipMainFrame;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;

public class ManagerUsersPanel extends JPanel {

    // ===== Theme =====
    private static final Color PRIMARY    = new Color(10, 45, 50);
    private static final Color MAIN_BG    = new Color(245, 248, 250);
    private static final Color CARD_BG    = Color.WHITE;
    private static final Color BORDER     = new Color(210, 215, 220);
    private static final Color TABLE_GRID = new Color(232, 235, 238);

    private final SmartShipMainFrame mainFrame;
    private final Manager manager;
    private final UserController userController;

    // Clerks
    private JTable clerkTable;
    private DefaultTableModel clerkModel;
    private final List<Clerk> allClerks      = new ArrayList<>(); // full list
    private final List<Clerk> visibleClerks  = new ArrayList<>(); // filtered list
    private JTextField clerkSearchField;

    // Customers
    private JTable customerTable;
    private DefaultTableModel customerModel;
    private final List<Customer> allCustomers     = new ArrayList<>();
    private final List<Customer> visibleCustomers = new ArrayList<>();
    private JTextField customerSearchField;

    // =========================================================
    // Constructor
    // =========================================================
    public ManagerUsersPanel(SmartShipMainFrame mainFrame,
                             Manager manager,
                             UserController userController) {
        this.mainFrame = mainFrame;
        this.manager = manager;
        this.userController = userController;

        setLayout(new BorderLayout());
        setBackground(MAIN_BG);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);

        loadClerks();
        loadCustomers();
    }

    // =========================================================
    // HEADER
    // =========================================================
    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PRIMARY);
        header.setBorder(new EmptyBorder(10, 18, 10, 18));

        JLabel title = new JLabel("Users & Accounts");
        title.setForeground(Color.WHITE);
        title.setFont(new Font("Segoe UI", Font.BOLD, 22));

        JButton backBtn = outlineHeaderButton("← Back");
        backBtn.addActionListener(e ->
                mainFrame.switchPanel(new ManagerDashboardPanel(mainFrame, manager)));

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setOpaque(false);
        right.add(backBtn);

        header.add(title, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private JButton outlineHeaderButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(PRIMARY);
        b.setBackground(Color.WHITE);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(Color.WHITE),
                new EmptyBorder(6, 14, 6, 14)
        ));
        return b;
    }

    // =========================================================
    // MAIN CONTENT
    // =========================================================
    private JComponent buildContent() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MAIN_BG);
        root.setBorder(new EmptyBorder(14, 18, 18, 18));

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        tabs.addTab("Clerks", buildClerksTab());
        tabs.addTab("Customers", buildCustomersTab());

        root.add(tabs, BorderLayout.CENTER);
        return root;
    }

    // ---------------------------------------------------------
    // CLERKS TAB
    // ---------------------------------------------------------
    private JComponent buildClerksTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(MAIN_BG);

        // === Search bar ===
        JPanel searchBar = new JPanel(new BorderLayout(6, 6));
        searchBar.setOpaque(false);
        searchBar.setBorder(new EmptyBorder(0, 0, 6, 0));

        clerkSearchField = new JTextField();
        clerkSearchField.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        clerkSearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filterClerks(); }
            @Override public void removeUpdate(DocumentEvent e) { filterClerks(); }
            @Override public void changedUpdate(DocumentEvent e) { filterClerks(); }
        });

        searchBar.add(new JLabel("Search:"), BorderLayout.WEST);
        searchBar.add(clerkSearchField, BorderLayout.CENTER);

        panel.add(searchBar, BorderLayout.NORTH);

        // === Table ===
        clerkModel = new DefaultTableModel(new String[]{
                "Clerk ID", "Username", "Name", "Phone", "Email", "Status"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        clerkTable = createStyledTable(clerkModel);
        JScrollPane scroll = new JScrollPane(clerkTable);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));

        panel.add(scroll, BorderLayout.CENTER);
        panel.add(buildClerkActions(), BorderLayout.SOUTH);

        return panel;
    }

    private JComponent buildClerkActions() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        actions.setOpaque(false);

        JButton add    = makePrimaryButton("Add Clerk");
        JButton edit   = makePrimaryButton("Edit Clerk");
        JButton remove = makeOutlineButton("Remove Clerk");

        add.addActionListener(this::handleAddClerk);
        edit.addActionListener(this::handleEditClerk);
        remove.addActionListener(this::handleRemoveClerk);

        actions.add(add);
        actions.add(edit);
        actions.add(remove);

        return actions;
    }

    // ---------------------------------------------------------
    // CUSTOMERS TAB
    // ---------------------------------------------------------
    private JComponent buildCustomersTab() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(MAIN_BG);

        // === Search bar ===
        JPanel searchBar = new JPanel(new BorderLayout(6, 6));
        searchBar.setOpaque(false);
        searchBar.setBorder(new EmptyBorder(0, 0, 6, 0));

        customerSearchField = new JTextField();
        customerSearchField.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        customerSearchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { filterCustomers(); }
            @Override public void removeUpdate(DocumentEvent e) { filterCustomers(); }
            @Override public void changedUpdate(DocumentEvent e) { filterCustomers(); }
        });

        searchBar.add(new JLabel("Search:"), BorderLayout.WEST);
        searchBar.add(customerSearchField, BorderLayout.CENTER);

        panel.add(searchBar, BorderLayout.NORTH);

        customerModel = new DefaultTableModel(new String[]{
                "Username", "TRN", "Phone", "Email", "Status"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        customerTable = createStyledTable(customerModel);
        JScrollPane scroll = new JScrollPane(customerTable);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));

        panel.add(scroll, BorderLayout.CENTER);
        panel.add(buildCustomerActions(), BorderLayout.SOUTH);

        return panel;
    }

    private JComponent buildCustomerActions() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        actions.setOpaque(false);

        JButton view = makePrimaryButton("View Details");
        view.addActionListener(this::handleViewCustomerDetails);

        actions.add(view);
        return actions;
    }

    // =========================================================
    // TABLE / BUTTON HELPERS
    // =========================================================
    private JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(26);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setGridColor(TABLE_GRID);
        table.setShowVerticalLines(false);
        table.setSelectionBackground(PRIMARY);
        table.setSelectionForeground(Color.WHITE);

        JTableHeader th = table.getTableHeader();
        th.setFont(new Font("Segoe UI", Font.BOLD, 13));
        th.setBackground(CARD_BG);
        th.setBorder(BorderFactory.createLineBorder(BORDER));
        th.setReorderingAllowed(false);

        return table;
    }

    private JButton makePrimaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(Color.WHITE);
        b.setBackground(PRIMARY);
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        return b;
    }

    private JButton makeOutlineButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(PRIMARY);
        b.setBackground(Color.WHITE);
        b.setFocusPainted(false);
        b.setContentAreaFilled(true);
        b.setOpaque(true);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PRIMARY, 1, true),
                new EmptyBorder(6, 20, 6, 20)
        ));
        return b;
    }

    // =========================================================
    // DATA LOADING + FILTERING
    // =========================================================
    private void loadClerks() {
        allClerks.clear();
        allClerks.addAll(userController.getAllClerks());
        filterClerks();
    }

    private void filterClerks() {
        clerkModel.setRowCount(0);
        visibleClerks.clear();

        String q = clerkSearchField != null ? clerkSearchField.getText().trim().toLowerCase() : "";
        for (Clerk c : allClerks) {
            String id     = safe(c.getClerkId());
            String user   = safe(c.getUsername());
            String name   = safe(c.getName());
            String phone  = safe(c.getPhoneNumber());
            String email  = safe(c.getEmail());
            String status = safe(c.getStatus());

            if (q.isEmpty() ||
                    id.toLowerCase().contains(q) ||
                    user.toLowerCase().contains(q) ||
                    name.toLowerCase().contains(q) ||
                    phone.toLowerCase().contains(q) ||
                    email.toLowerCase().contains(q) ||
                    status.toLowerCase().contains(q)) {

                visibleClerks.add(c);
                clerkModel.addRow(new Object[]{
                        id, user, name, phone, email, status
                });
            }
        }
    }

    private void loadCustomers() {
        allCustomers.clear();
        allCustomers.addAll(userController.getAllCustomers());
        filterCustomers();
    }

    private void filterCustomers() {
        customerModel.setRowCount(0);
        visibleCustomers.clear();

        String q = customerSearchField != null ? customerSearchField.getText().trim().toLowerCase() : "";
        for (Customer c : allCustomers) {
            String username = safe(c.getUsername());
            String trn      = safe(c.getTrn());
            String phone    = safe(c.getPhone());
            String email    = safe(c.getEmail());
            String status   = safe(c.getStatus());

            if (q.isEmpty() ||
                    username.toLowerCase().contains(q) ||
                    trn.toLowerCase().contains(q) ||
                    phone.toLowerCase().contains(q) ||
                    email.toLowerCase().contains(q) ||
                    status.toLowerCase().contains(q)) {

                visibleCustomers.add(c);
                customerModel.addRow(new Object[]{
                        username, trn, phone, email, status
                });
            }
        }
    }

    // =========================================================
    // CLERK ACTIONS
    // =========================================================
    private void handleAddClerk(ActionEvent e) {
        ClerkForm form = new ClerkForm(null);
        int result = JOptionPane.showConfirmDialog(
                this,
                form.getPanel(),
                "Add Clerk",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) return;

        Clerk newClerk = form.buildClerk();
        if (newClerk == null) return;

        boolean ok = userController.addClerk(newClerk);
        if (!ok) {
            JOptionPane.showMessageDialog(this,
                    "A clerk with that username already exists.",
                    "Duplicate Username",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        loadClerks();
    }

    private void handleEditClerk(ActionEvent e) {
        int row = clerkTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a clerk first.",
                    "No Selection",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        Clerk original = visibleClerks.get(row);
        ClerkForm form = new ClerkForm(original);

        int result = JOptionPane.showConfirmDialog(
                this,
                form.getPanel(),
                "Edit Clerk",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE
        );
        if (result != JOptionPane.OK_OPTION) return;

        Clerk updated = form.buildClerk();
        if (updated == null) return;

        updated.setUsername(original.getUsername()); // keep username
        updated.setClerkId(original.getClerkId());   // keep id

        boolean ok = userController.updateClerk(updated);
        if (!ok) {
            JOptionPane.showMessageDialog(this,
                    "Could not update clerk (username not found).",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        loadClerks();
    }

    private void handleRemoveClerk(ActionEvent e) {
        int row = clerkTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a clerk to remove.",
                    "No Selection",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        Clerk c = visibleClerks.get(row);

        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Remove clerk \"" + c.getName() + "\" (" + c.getUsername() + ")?",
                "Confirm Remove",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        boolean ok = userController.removeClerk(c.getUsername());
        if (!ok) {
            JOptionPane.showMessageDialog(this,
                    "Could not remove clerk (username not found).",
                    "Error",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        loadClerks();
    }

    // =========================================================
    // CUSTOMER ACTIONS
    // =========================================================
    private void handleViewCustomerDetails(ActionEvent e) {
        int row = customerTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a customer first.",
                    "No Selection",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }

        Customer c = visibleCustomers.get(row);

        StringBuilder sb = new StringBuilder();
        sb.append("Username: ").append(safe(c.getUsername())).append("\n");
        sb.append("TRN: ").append(safe(c.getTrn())).append("\n");
        sb.append("Phone: ").append(safe(c.getPhone())).append("\n");
        sb.append("Email: ").append(safe(c.getEmail())).append("\n");
        sb.append("Status: ").append(safe(c.getStatus())).append("\n");
        sb.append("Address: ").append(safe(c.getAddress())).append("\n");

        JOptionPane.showMessageDialog(this,
                sb.toString(),
                "Customer Details",
                JOptionPane.INFORMATION_MESSAGE);
    }

    // =========================================================
    // CLERK FORM + VALIDATION  (unchanged, just pasted)
    // =========================================================
    private static class ClerkForm {
        private final JPanel panel;
        private final JTextField usernameField;
        private final JTextField nameField;
        private final JTextField phoneField;
        private final JTextField emailField;

        ClerkForm(Clerk existing) {
            panel = new JPanel(new GridLayout(0, 2, 6, 6));

            usernameField = new JTextField(existing != null ? existing.getUsername() : "");
            nameField     = new JTextField(existing != null ? existing.getName() : "");
            phoneField    = new JTextField(existing != null ? existing.getPhoneNumber() : "");
            emailField    = new JTextField(existing != null ? existing.getEmail() : "");

            ((AbstractDocument) phoneField.getDocument())
                    .setDocumentFilter(new PhoneDocumentFilter());

            // Auto-generate username from name
            nameField.addKeyListener(new java.awt.event.KeyAdapter() {
                @Override
                public void keyReleased(java.awt.event.KeyEvent e) {
                    if (existing != null) return;
                    String name = nameField.getText().trim().toLowerCase();
                    if (name.isEmpty()) return;
                    String generated = name.replaceAll("\\s+", ".");
                    usernameField.setText(generated);
                }
            });

            if (existing != null) {
                usernameField.setEnabled(false);
            } else {
                usernameField.setEditable(false);
                usernameField.setBackground(new Color(235, 235, 235));
            }

            panel.add(new JLabel("Username:"));
            panel.add(usernameField);
            panel.add(new JLabel("Name:"));
            panel.add(nameField);
            panel.add(new JLabel("Phone:"));
            panel.add(phoneField);
            panel.add(new JLabel("Email:"));
            panel.add(emailField);
        }

        JPanel getPanel() { return panel; }

        Clerk buildClerk() {
            String username = usernameField.getText().trim();
            String name     = nameField.getText().trim();
            String phone    = phoneField.getText().trim();
            String email    = emailField.getText().trim();

            if (username.isEmpty() || name.isEmpty()) {
                JOptionPane.showMessageDialog(panel,
                        "Username and name are required.",
                        "Validation Error",
                        JOptionPane.WARNING_MESSAGE);
                return null;
            }

            if (!name.matches("^[A-Z][a-zA-Z]*\\s+[A-Z][a-zA-Z]*(\\s+[A-Z][a-zA-Z]*)*$")) {
                JOptionPane.showMessageDialog(panel,
                        "Name must have first and last name, each starting with a capital letter.\n" +
                                "Example: \"John Brown\" or \"Mary Ann Smith\"",
                        "Validation Error",
                        JOptionPane.WARNING_MESSAGE);
                return null;
            }

            String digitsOnly = phone.replaceAll("\\D", "");
            boolean formatOk =
                    phone.matches("\\d{10}") ||
                            phone.matches("\\d{3}-\\d{3}-\\d{4}");

            if (!(formatOk && digitsOnly.length() == 10)) {
                JOptionPane.showMessageDialog(panel,
                        "Phone must be either 10 digits (e.g. 8761234567)\n" +
                                "or in the format 000-000-0000.",
                        "Validation Error",
                        JOptionPane.WARNING_MESSAGE);
                return null;
            }

            if (!email.isEmpty() &&
                    !email.matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,6}$")) {
                JOptionPane.showMessageDialog(panel,
                        "Please enter a valid email address.",
                        "Validation Error",
                        JOptionPane.WARNING_MESSAGE);
                return null;
            }

            Clerk c = new Clerk();
            c.setUsername(username);
            c.setPassword("clerk123");
            c.setName(name);
            c.setPhoneNumber(phone);
            c.setEmail(email);
            c.setStatus("Active");
            return c;
        }
    }

    /** restrict phone input */
    private static class PhoneDocumentFilter extends DocumentFilter {
        @Override
        public void insertString(FilterBypass fb, int offset, String string,
                                 AttributeSet attr) throws BadLocationException {
            if (string == null) return;
            replace(fb, offset, 0, string, attr);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text,
                            AttributeSet attrs) throws BadLocationException {
            if (text == null) text = "";

            String current = fb.getDocument().getText(0, fb.getDocument().getLength());
            StringBuilder sb = new StringBuilder(current);
            sb.replace(offset, offset + length, text);

            String candidate = sb.toString();

            if (!candidate.matches("[0-9-]*")) return;
            if (candidate.length() > 12) return;

            int digitCount = candidate.replaceAll("\\D", "").length();
            if (digitCount > 10) return;

            super.replace(fb, offset, length, text, attrs);
        }
    }

    // =========================================================
    // UTIL
    // =========================================================
    private String safe(String s) {
        return (s == null) ? "" : s;
    }
}
