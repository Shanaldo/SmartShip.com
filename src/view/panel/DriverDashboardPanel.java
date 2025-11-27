package view.panel;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.stream.Collectors;

import controller.DriverController;
import model.Driver;
import model.Shipment;
import model.Payment;
import storage.FileManager;
import storage.PaymentDAO;
import view.SmartShipMainFrame;

public class DriverDashboardPanel extends JPanel {

    // ---- Theme ----
    private static final Color PRIMARY   = new Color(7, 52, 60); 
    private static final Color MAIN_BG   = new Color(245, 248, 250);
    private static final Color SIDEBAR_BG = new Color(23, 56, 58);

    private final SmartShipMainFrame mainFrame;
    private final DriverController driverController;
    private final Driver driver;

    // Payment DAO so driver view can read from DB
    private final PaymentDAO paymentDAO = new PaymentDAO();

    // sidebar buttons
    private JButton btnOverview;
    private JButton btnProfile;
    private JButton btnHistory;
    private JButton btnLogout;

    // cards
    private JPanel contentCardPanel;
    private CardLayout cardLayout;

    // overview
    private JTable overviewTable;
    private DefaultTableModel overviewModel;
    private JLabel lblSummaryCapacity;
    private JLabel lblSummaryStatus;
    private JLabel lblSummaryAssigned;

    // history
    private JTable historyTable;
    private DefaultTableModel historyModel;

    // profile / password change
    private JLabel lblProfileName;
    private JLabel lblProfileLicence;
    private JLabel lblProfileVehicle;
    private JLabel lblProfilePhone;
    private JLabel lblProfileStatus;

    private JPanel passwordFormPanel;
    private JButton btnShowPasswordForm;
    private JPasswordField currentPasswordField;
    private JPasswordField newPasswordField;
    private JPasswordField confirmPasswordField;
    private JButton btnUpdatePassword;

    private boolean passwordChangeRequired;

    // ---------- constructors ----------

    // default: force change if still using default password
    public DriverDashboardPanel(SmartShipMainFrame mainFrame, Driver driver) {
        this(mainFrame, driver, "driver123".equals(driver.getPassword()));
    }

    public DriverDashboardPanel(SmartShipMainFrame mainFrame,
                                Driver driver,
                                boolean forcePasswordChange) {
        this.mainFrame = mainFrame;
        this.driver = driver;
        this.driverController = mainFrame.getDriverController();
        this.passwordChangeRequired = forcePasswordChange;

        setLayout(new BorderLayout());
        setBackground(MAIN_BG);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildMain(), BorderLayout.CENTER);

        loadOverviewData();
        loadHistoryData();

        if (passwordChangeRequired) {
            forcePasswordChangeOnFirstLogin();
        }
    }

    // ================= HEADER =================
    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(MAIN_BG);
        header.setBorder(new EmptyBorder(18, 24, 12, 24));

        JLabel title = new JLabel("Welcome, " + driver.getFullName() + "!", SwingConstants.CENTER);
        title.setForeground(new Color(0, 120, 80));
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));

        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        refreshBtn.setBackground(Color.WHITE);
        refreshBtn.setForeground(PRIMARY);
        refreshBtn.setFocusPainted(false);
        refreshBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        refreshBtn.setBorder(BorderFactory.createEmptyBorder(6, 18, 6, 18));
        refreshBtn.addActionListener(e -> {
            loadOverviewData();
            loadHistoryData();
            refreshProfileInfo();
            JOptionPane.showMessageDialog(this,
                    "Dashboard refreshed.",
                    "Refreshed",
                    JOptionPane.INFORMATION_MESSAGE);
        });

        header.add(title, BorderLayout.CENTER);
        header.add(refreshBtn, BorderLayout.EAST);

        return header;
    }

    // ================= MAIN LAYOUT =================
    private JComponent buildMain() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MAIN_BG);

        root.add(buildSidebar(), BorderLayout.WEST);
        root.add(buildContentCards(), BorderLayout.CENTER);

        return root;
    }

    // ================= SIDEBAR =================
    private JComponent buildSidebar() {
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(SIDEBAR_BG);
        sidebar.setPreferredSize(new Dimension(260, 0));
        sidebar.setBorder(new EmptyBorder(20, 20, 20, 20));

        // Brand
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(4, 4, 14, 4));

        JLabel brand = new JLabel(
                "<html><div style='text-align:center;'>"
                        + "<span style='color:white;font-weight:bold;font-size:20pt;'>SmartShip Driver</span>"
                        + "</div></html>",
                SwingConstants.CENTER
        );
        header.add(brand, BorderLayout.CENTER);
        sidebar.add(header, BorderLayout.NORTH);

        // Nav buttons
        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        nav.setBorder(new EmptyBorder(6, 8, 6, 8));

        btnOverview = sidebarButton("Overview", e -> showCard("overview"));
        btnProfile  = sidebarButton("Profile",  e -> showCard("profile"));
        btnHistory  = sidebarButton("History",  e -> showCard("history"));

        nav.add(btnOverview);
        nav.add(Box.createVerticalStrut(14));
        nav.add(btnProfile);
        nav.add(Box.createVerticalStrut(14));
        nav.add(btnHistory);
        nav.add(Box.createVerticalGlue());

        sidebar.add(nav, BorderLayout.CENTER);

        // Logout
        btnLogout = sidebarButton("Logout", e -> {
            if (JOptionPane.showConfirmDialog(
                    this,
                    "Log out of Driver console?",
                    "Confirm Logout",
                    JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                mainFrame.switchPanel(new LoginPanel(
                        mainFrame,
                        mainFrame.getUserController(),
                        mainFrame.getCustomerController()));
            }
        });

        btnLogout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.setBorder(new EmptyBorder(14, 8, 8, 8));
        bottom.add(btnLogout);
        sidebar.add(bottom, BorderLayout.SOUTH);

        return sidebar;
    }

    /**
     * Sidebar button style.
     */
    private JButton sidebarButton(String text, ActionListener action) {
        JButton btn = new JButton(text);
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        btn.setFocusPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setBorderPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setFont(new Font("Segoe UI", Font.PLAIN, 16));

        Color normalBg = new Color(255, 255, 255, 36);
        Color hoverBg  = new Color(255, 255, 255, 84);
        btn.setForeground(Color.WHITE);
        btn.setBackground(normalBg);
        btn.addActionListener(action);

        btn.setUI(new javax.swing.plaf.basic.BasicButtonUI() {
            @Override
            public void paint(Graphics g, JComponent c) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(btn.getBackground());
                g2.fillRoundRect(0, 0, c.getWidth(), c.getHeight(), 14, 14);
                g2.setColor(btn.getForeground());
                FontMetrics fm = g2.getFontMetrics();
                int x = (c.getWidth() - fm.stringWidth(btn.getText())) / 2;
                int y = (c.getHeight() + fm.getAscent()) / 2 - 2;
                g2.drawString(btn.getText(), x, y);
                g2.dispose();
            }
        });

        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                btn.setBackground(hoverBg);
                btn.repaint();
            }
            @Override public void mouseExited(MouseEvent e) {
                btn.setBackground(normalBg);
                btn.repaint();
            }
        });

        return btn;
    }

    // ================= CARD CONTAINER =================
    private JComponent buildContentCards() {
        contentCardPanel = new JPanel();
        cardLayout = new CardLayout();
        contentCardPanel.setLayout(cardLayout);
        contentCardPanel.setBackground(MAIN_BG);

        contentCardPanel.add(buildOverviewCard(), "overview");
        contentCardPanel.add(buildProfileCard(),  "profile");
        contentCardPanel.add(buildHistoryCard(),  "history");

        return contentCardPanel;
    }

    private void showCard(String name) {
        cardLayout.show(contentCardPanel, name);
    }

    // ================= OVERVIEW CARD =================
    private JComponent buildOverviewCard() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MAIN_BG);
        root.setBorder(new EmptyBorder(18, 18, 18, 18));

        // summary
        JPanel summaryCard = createRoundedCard();
        summaryCard.setLayout(new GridLayout(3, 2, 10, 4));

        summaryCard.add(summaryLabel("Driver:"));
        summaryCard.add(summaryValue(driver.getFullName()));

        summaryCard.add(summaryLabel("Licence #:"));
        summaryCard.add(summaryValue(driver.getLicenseNumber()));

        summaryCard.add(summaryLabel("Vehicle:"));
        summaryCard.add(summaryValue(driver.getVehicleType()));

        lblSummaryCapacity = summaryValue("");
        lblSummaryAssigned = summaryValue("");
        lblSummaryStatus   = summaryValue("");

        JPanel secondRow = createRoundedCard();
        secondRow.setLayout(new GridLayout(3, 2, 10, 4));
        secondRow.add(summaryLabel("Capacity:"));
        secondRow.add(lblSummaryCapacity);
        secondRow.add(summaryLabel("Assigned Packages:"));
        secondRow.add(lblSummaryAssigned);
        secondRow.add(summaryLabel("Status:"));
        secondRow.add(lblSummaryStatus);

        JPanel top = new JPanel(new GridLayout(1, 2, 16, 0));
        top.setOpaque(false);
        top.add(summaryCard);
        top.add(secondRow);

        root.add(top, BorderLayout.NORTH);

        // table
        overviewModel = new DefaultTableModel(new String[]{
                "ID", "Tracking #", "Customer", "Origin", "Destination",
                "Weight (kg)", "Status", "Paid (JMD)"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        overviewTable = createStyledTable(overviewModel);
        JScrollPane scroll = new JScrollPane(overviewTable);
        scroll.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        root.add(scroll, BorderLayout.CENTER);

        // bottom actions
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 10));
        actions.setOpaque(false);

        JButton btnReady = makePrimaryButton("Mark Ready for Pickup");
        JButton btnTransit = makePrimaryButton("Mark In Transit");
        JButton btnDelivered = makePrimaryButton("Mark Delivered");

        btnReady.addActionListener(e -> updateShipmentStatusFromOverview("Ready for Pickup"));
        btnTransit.addActionListener(e -> updateShipmentStatusFromOverview("In Transit"));
        btnDelivered.addActionListener(e -> updateShipmentStatusFromOverview("Delivered"));

        actions.add(btnReady);
        actions.add(btnTransit);
        actions.add(btnDelivered);

        root.add(actions, BorderLayout.SOUTH);

        return root;
    }

    // ================= PROFILE CARD =================
    private JComponent buildProfileCard() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MAIN_BG);
        root.setBorder(new EmptyBorder(18, 18, 18, 18));

        // info card
        JPanel infoCard = createRoundedCard();
        infoCard.setLayout(new GridLayout(5, 2, 8, 8));

        lblProfileName    = profileValueLabel();
        lblProfileLicence = profileValueLabel();
        lblProfileVehicle = profileValueLabel();
        lblProfilePhone   = profileValueLabel();
        lblProfileStatus  = profileValueLabel();

        infoCard.add(profileLabel("Driver:"));
        infoCard.add(lblProfileName);
        infoCard.add(profileLabel("Licence #:"));
        infoCard.add(lblProfileLicence);
        infoCard.add(profileLabel("Vehicle Type:"));
        infoCard.add(lblProfileVehicle);
        infoCard.add(profileLabel("Phone:"));
        infoCard.add(lblProfilePhone);
        infoCard.add(profileLabel("Status:"));
        infoCard.add(lblProfileStatus);

        root.add(infoCard, BorderLayout.NORTH);

        // password change area
        JPanel wrapper = createRoundedCard();
        wrapper.setLayout(new BorderLayout());
        wrapper.setBorder(new EmptyBorder(16, 40, 24, 40));

        btnShowPasswordForm = makePrimaryButton("Change Password");
        btnShowPasswordForm.setPreferredSize(new Dimension(220, 36));
        btnShowPasswordForm.addActionListener(e -> togglePasswordFormVisibility());

        JPanel topBtnPanel = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 10));
        topBtnPanel.setOpaque(false);
        topBtnPanel.add(btnShowPasswordForm);

        wrapper.add(topBtnPanel, BorderLayout.NORTH);

        passwordFormPanel = new JPanel(new GridBagLayout());
        passwordFormPanel.setOpaque(false);
        passwordFormPanel.setVisible(false);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6, 6, 6, 6);
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridx = 0;
        gbc.gridy = 0;

        currentPasswordField = new JPasswordField(18);
        newPasswordField     = new JPasswordField(18);
        confirmPasswordField = new JPasswordField(18);
        stylePasswordField(currentPasswordField);
        stylePasswordField(newPasswordField);
        stylePasswordField(confirmPasswordField);

        passwordFormPanel.add(new JLabel("Current Password:"), gbc);
        gbc.gridx = 1;
        passwordFormPanel.add(currentPasswordField, gbc);

        gbc.gridy++; gbc.gridx = 0;
        passwordFormPanel.add(new JLabel("New Password:"), gbc);
        gbc.gridx = 1;
        passwordFormPanel.add(newPasswordField, gbc);

        gbc.gridy++; gbc.gridx = 0;
        passwordFormPanel.add(new JLabel("Confirm New Password:"), gbc);
        gbc.gridx = 1;
        passwordFormPanel.add(confirmPasswordField, gbc);

        gbc.gridy++; gbc.gridx = 0; gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.CENTER;
        btnUpdatePassword = makePrimaryButton("Update Password");
        passwordFormPanel.add(btnUpdatePassword, gbc);

        btnUpdatePassword.addActionListener(this::handlePasswordUpdate);

        wrapper.add(passwordFormPanel, BorderLayout.CENTER);

        root.add(wrapper, BorderLayout.CENTER);

        refreshProfileInfo();
        return root;
    }

    // ================= HISTORY CARD =================
    private JComponent buildHistoryCard() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(MAIN_BG);
        root.setBorder(new EmptyBorder(18, 18, 18, 18));

        JPanel headerCard = createRoundedCard();
        headerCard.setLayout(new BorderLayout());
        JLabel title = new JLabel("Completed / Cancelled Shipments", SwingConstants.LEFT);
        title.setFont(new Font("Segoe UI", Font.BOLD, 16));
        headerCard.add(title, BorderLayout.WEST);

        root.add(headerCard, BorderLayout.NORTH);

        historyModel = new DefaultTableModel(new String[]{
                "ID", "Tracking #", "Customer", "Origin", "Destination",
                "Weight (kg)", "Status", "Paid (JMD)"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        historyTable = createStyledTable(historyModel);
        JScrollPane scroll = new JScrollPane(historyTable);
        scroll.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        root.add(scroll, BorderLayout.CENTER);

        return root;
    }

    // ================= DATA LOADING =================
    private void loadOverviewData() {
        if (overviewModel == null) return;
        overviewModel.setRowCount(0);

        List<Shipment> all = FileManager.loadShipments();

        List<Shipment> assigned = all.stream()
                .filter(s -> s.getDriverLicense() != null
                        && s.getDriverLicense().equalsIgnoreCase(driver.getLicenseNumber())
                        && !"Delivered".equalsIgnoreCase(s.getStatus())
                        && !"Cancelled".equalsIgnoreCase(s.getStatus()))
                .collect(Collectors.toList());

        for (Shipment s : assigned) {
            String customerName = (s.getCustomer() != null && s.getCustomer().getUsername() != null)
                    ? s.getCustomer().getUsername() : "";

            // --- pull latest payment amount from DB ---
            String shipmentKey = String.valueOf(s.getShipmentId());
            double paidAmount = 0.0;
            Payment latest = paymentDAO.findLatestForShipment(shipmentKey);
            if (latest != null && "Completed".equalsIgnoreCase(latest.getStatus())) {
                paidAmount = latest.getAmount();
            } else if (s.getAmountPaid() > 0) {
                // fallback to file if DB not found for some reason
                paidAmount = s.getAmountPaid();
            }
            String paidStr = String.format("%.2f", paidAmount);
            // ----------------------------------------------

            overviewModel.addRow(new Object[] {
                    s.getShipmentId(),
                    safe(s.getTrackingNumber()),
                    customerName,
                    safe(s.getSenderAddress()),
                    safe(s.getRecipientAddress()),
                    String.format("%.2f", s.getWeight()),
                    safe(s.getStatus()),
                    paidStr
            });
        }

        lblSummaryCapacity.setText(driver.getVehicleCapacity() + " packages max");
        lblSummaryAssigned.setText(assigned.size() + " assigned");
        lblSummaryStatus.setText(driver.getStatus());
    }

    private void loadHistoryData() {
        if (historyModel == null) return;
        historyModel.setRowCount(0);

        List<Shipment> all = FileManager.loadShipments();

        List<Shipment> done = all.stream()
                .filter(s -> s.getDriverLicense() != null
                        && s.getDriverLicense().equalsIgnoreCase(driver.getLicenseNumber())
                        && ("Delivered".equalsIgnoreCase(s.getStatus()) ||
                            "Cancelled".equalsIgnoreCase(s.getStatus())))
                .collect(Collectors.toList());

        for (Shipment s : done) {
            String customerName = (s.getCustomer() != null && s.getCustomer().getUsername() != null)
                    ? s.getCustomer().getUsername() : "";

            // --- read payment from DB for history as well ---
            String shipmentKey = String.valueOf(s.getShipmentId());
            double paidAmount = 0.0;
            Payment latest = paymentDAO.findLatestForShipment(shipmentKey);
            if (latest != null && "Completed".equalsIgnoreCase(latest.getStatus())) {
                paidAmount = latest.getAmount();
            } else if (s.getAmountPaid() > 0) {
                paidAmount = s.getAmountPaid();
            }
            String paidStr = String.format("%.2f", paidAmount);
            // -----------------------------------------------------

            historyModel.addRow(new Object[] {
                    s.getShipmentId(),
                    safe(s.getTrackingNumber()),
                    customerName,
                    safe(s.getSenderAddress()),
                    safe(s.getRecipientAddress()),
                    String.format("%.2f", s.getWeight()),
                    safe(s.getStatus()),
                    paidStr
            });
        }
    }

    private void refreshProfileInfo() {
        if (lblProfileName == null) return;
        lblProfileName.setText(driver.getFullName());
        lblProfileLicence.setText(driver.getLicenseNumber());
        lblProfileVehicle.setText(driver.getVehicleType());
        lblProfilePhone.setText(driver.getPhoneNumber());
        lblProfileStatus.setText(driver.getStatus());
    }

    // ================= STATUS UPDATES =================
    private void updateShipmentStatusFromOverview(String newStatus) {
        if (passwordChangeRequired) {
            JOptionPane.showMessageDialog(this,
                    "Please change your default password before updating shipments.",
                    "Password Change Required",
                    JOptionPane.WARNING_MESSAGE);
            showCard("profile");
            return;
        }

        int row = overviewTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this,
                    "Please select a shipment first.",
                    "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Object idVal = overviewModel.getValueAt(row, 0);
        if (idVal == null) return;

        int shipmentId;
        try {
            shipmentId = Integer.parseInt(idVal.toString());
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this,
                    "Invalid shipment ID.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        List<Shipment> all = FileManager.loadShipments();
        boolean changed = false;

        for (Shipment s : all) {
            if (s.getShipmentId() == shipmentId) {
                s.setStatus(newStatus);
                changed = true;
                break;
            }
        }

        if (changed) {
            FileManager.saveShipments(all);
            loadOverviewData();
            loadHistoryData();
            JOptionPane.showMessageDialog(this,
                    "Shipment status updated to \"" + newStatus + "\".",
                    "Success", JOptionPane.INFORMATION_MESSAGE);
        } else {
            JOptionPane.showMessageDialog(this,
                    "Shipment not found in file.",
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ================= PASSWORD CHANGE =================
    private void togglePasswordFormVisibility() {
        boolean show = !passwordFormPanel.isVisible();
        passwordFormPanel.setVisible(show);
        revalidate();
        repaint();
    }

    private void handlePasswordUpdate(ActionEvent e) {
        String current = new String(currentPasswordField.getPassword()).trim();
        String newPw   = new String(newPasswordField.getPassword()).trim();
        String confirm = new String(confirmPasswordField.getPassword()).trim();

        if (current.isEmpty() || newPw.isEmpty() || confirm.isEmpty()) {
            JOptionPane.showMessageDialog(this,
                    "All password fields are required.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!driver.getPassword().equals(current)) {
            JOptionPane.showMessageDialog(this,
                    "Current password is incorrect.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!newPw.equals(confirm)) {
            JOptionPane.showMessageDialog(this,
                    "New passwords do not match.",
                    "Validation Error", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Strong password rule: at least 8 chars, must contain letters AND digits
        if (!isStrongPassword(newPw)) {
            JOptionPane.showMessageDialog(this,
                    "Password must be at least 8 characters and contain\n" +
                            "both letters and numbers.",
                    "Weak Password", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // update model + persist
        driver.setPassword(newPw);
        driverController.updateDriver(driver);

        passwordChangeRequired = false;
        currentPasswordField.setText("");
        newPasswordField.setText("");
        confirmPasswordField.setText("");
        passwordFormPanel.setVisible(false);

        JOptionPane.showMessageDialog(this,
                "Password updated successfully.",
                "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    private boolean isStrongPassword(String pw) {
        if (pw.length() < 8) return false;
        boolean hasLetter = false, hasDigit = false;
        for (char c : pw.toCharArray()) {
            if (Character.isLetter(c)) hasLetter = true;
            if (Character.isDigit(c))  hasDigit  = true;
        }
        return hasLetter && hasDigit;
    }

    private void forcePasswordChangeOnFirstLogin() {
        SwingUtilities.invokeLater(() -> {
            JOptionPane.showMessageDialog(this,
                    "You are using the default driver password.\n" +
                            "For your security, please create a new password now.",
                    "Password Change Required",
                    JOptionPane.WARNING_MESSAGE);
            showCard("profile");
            passwordFormPanel.setVisible(true);
        });
    }

    // ================= HELPERS =================
    private JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(26);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setGridColor(new Color(230, 233, 238));
        table.setShowVerticalLines(false);
        table.setSelectionBackground(PRIMARY);
        table.setSelectionForeground(Color.WHITE);

        JTableHeader th = table.getTableHeader();
        th.setFont(new Font("Segoe UI", Font.BOLD, 13));
        th.setBackground(Color.WHITE);
        th.setBorder(BorderFactory.createLineBorder(new Color(210, 215, 220)));
        th.setReorderingAllowed(false);

        return table;
    }

    private JButton makePrimaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(Color.WHITE);
        b.setBackground(PRIMARY);
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        b.setContentAreaFilled(false);
        b.setOpaque(true);
        b.setBorder(BorderFactory.createEmptyBorder(8, 24, 8, 24));

        b.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                if (b.isEnabled()) b.setBackground(PRIMARY.brighter());
            }
            @Override public void mouseExited(MouseEvent e) {
                if (b.isEnabled()) b.setBackground(PRIMARY);
            }
        });

        return b;
    }

    private JPanel createRoundedCard() {
        JPanel p = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();

                g2.setColor(new Color(0, 0, 0, 20));
                g2.fillRoundRect(4, 4, w - 8, h - 8, 18, 18);

                g2.setPaint(new GradientPaint(0, 0, Color.WHITE,
                        0, h, new Color(245, 248, 250)));
                g2.fillRoundRect(0, 0, w - 8, h - 8, 18, 18);

                g2.dispose();
                super.paintComponent(g);
            }
        };
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(18, 20, 18, 20));
        return p;
    }

    private JLabel summaryLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 13));
        l.setForeground(new Color(70, 70, 70));
        return l;
    }

    private JLabel summaryValue(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        l.setForeground(new Color(40, 40, 40));
        return l;
    }

    private JLabel profileLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Segoe UI", Font.BOLD, 14));
        l.setForeground(new Color(60, 60, 60));
        return l;
    }

    private JLabel profileValueLabel() {
        JLabel l = new JLabel();
        l.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        l.setForeground(new Color(40, 40, 40));
        return l;
    }

    private void stylePasswordField(JPasswordField field) {
        field.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(200, 200, 200), 1, true),
                BorderFactory.createEmptyBorder(4, 8, 4, 8)
        ));
    }

    private String safe(String s) {
        return (s == null) ? "" : s;
    }
}
