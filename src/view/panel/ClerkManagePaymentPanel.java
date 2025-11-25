package view.panel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;
import java.awt.event.ActionEvent;

import controller.PaymentController;
import controller.ShipmentController;
import model.Clerk;
import model.Customer;
import model.Payment;
import model.Shipment;
import storage.FileManager;
import storage.ReceiptGenerator;
import view.SmartShipMainFrame;
import view.util.ButtonColumn;


/**
 * ClerkManagePaymentPanel
 * -----------------------
 * For in-store payments handled by a clerk at pickup/collection.
 *
 * Features:
 *  - View ALL unpaid invoices, or filter by TRN and/or Tracking #
 *  - Process Cash or Card payments (Tap/Insert + PIN)
 *  - Updates payments.txt and shipments.txt through PaymentController
 *  - Shows Completed payments in a History tab
 */
public class ClerkManagePaymentPanel extends JPanel {

    private final SmartShipMainFrame mainFrame;
    private final Clerk clerk;
    private final ShipmentController shipmentController;
    private final PaymentController paymentController;

    private JTable unpaidTable, historyTable;
    private DefaultTableModel unpaidModel, historyModel;

    private JTextField trnField, trackingField;

    // Palette
    private static final Color PRIMARY = new Color(14, 107, 74);
    private static final Color BG_SOFT = new Color(240, 245, 244);
    private static final Color FIELD_BG = Color.WHITE;
    private static final Color BORDER = new Color(205, 212, 215);

    public ClerkManagePaymentPanel(SmartShipMainFrame mainFrame,
                                   Clerk clerk,
                                   ShipmentController shipmentController) {
        this.mainFrame = mainFrame;
        this.clerk = clerk;
        this.shipmentController = shipmentController;
        this.paymentController = mainFrame.getPaymentController();

        initUI();
        loadUnpaidInvoices(null, null);
        loadPaymentHistory(null);
    }

    // ---------------- UI ----------------
    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(BG_SOFT);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel title = new JLabel("Manage Payments", JLabel.LEFT);
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(PRIMARY);
        header.add(title, BorderLayout.WEST);

        JButton backBtn = makeSecondaryButton("← Back");
        backBtn.addActionListener(e ->
                mainFrame.switchPanel(new ClerkDashboardPanel(mainFrame, clerk)));
        header.add(backBtn, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);

        // Filters row
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        filters.setOpaque(false);

        trnField = new JTextField(14);
        trackingField = new JTextField(16);

        JButton searchBtn = makePrimaryButton("Search");
        JButton resetBtn  = makeSecondaryButton("Reset");
        JButton refreshBtn = makeSecondaryButton("⟳ Refresh");

        filters.add(new JLabel("TRN:"));
        filters.add(trnField);
        filters.add(new JLabel("Tracking #:"));
        filters.add(trackingField);
        filters.add(searchBtn);
        filters.add(resetBtn);
        filters.add(refreshBtn);

        add(filters, BorderLayout.SOUTH);

        // Tabs
        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(new Font("Segoe UI", Font.BOLD, 14));

        // Unpaid
        JPanel unpaidPanel = new JPanel(new BorderLayout());
        unpaidPanel.setOpaque(false);

        unpaidModel = new DefaultTableModel(
                new String[]{"TRN", "Shipment ID / Tracking #", "Amount (JMD)", "Status"}, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        unpaidTable = createStyledTable(unpaidModel);

        JScrollPane unpaidScroll = new JScrollPane(unpaidTable);
        unpaidScroll.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));

        JButton takePaymentBtn = makePrimaryButton("Take Payment");
        takePaymentBtn.addActionListener(e -> handlePayment());

        JPanel unpaidBottom = new JPanel(new FlowLayout(FlowLayout.CENTER, 12, 8));
        unpaidBottom.setOpaque(false);
        unpaidBottom.add(takePaymentBtn);

        unpaidPanel.add(unpaidScroll, BorderLayout.CENTER);
        unpaidPanel.add(unpaidBottom, BorderLayout.SOUTH);

        tabs.addTab("Unpaid", unpaidPanel);

        // History
        JPanel histPanel = new JPanel(new BorderLayout());
        histPanel.setOpaque(false);

        historyModel = new DefaultTableModel(
        new String[]{"TRN", "Shipment ID / Tracking #", "Amount (JMD)", "Method", "Status", "Date/Time", "Action"}, 0) {
        @Override public boolean isCellEditable(int r, int c) {
            return c == 6; // Only Action column is clickable
        }
    };

        historyTable = createStyledTable(historyModel);

        JScrollPane histScroll = new JScrollPane(historyTable);
        histScroll.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));

        histPanel.add(histScroll, BorderLayout.CENTER);

        // === Add "View Receipt" button to history table ===
        Action viewReceiptAction = new AbstractAction("View Receipt") {
            @Override
            public void actionPerformed(ActionEvent e) {
                int row = Integer.parseInt(e.getActionCommand());
                String shipmentId = historyModel.getValueAt(row, 1).toString();
                String trn = historyModel.getValueAt(row, 0).toString();
                viewReceiptFor(trn, shipmentId);
            }
        };
        new ButtonColumn(historyTable, viewReceiptAction, 6);

        tabs.addTab("History", histPanel);

        add(tabs, BorderLayout.CENTER);

        // Actions
        searchBtn.addActionListener(e -> {
            String trn = blankToNull(trnField.getText());
            String tracking = blankToNull(trackingField.getText());
            loadUnpaidInvoices(trn, tracking);
            loadPaymentHistory(trn);
        });

        resetBtn.addActionListener(e -> {
            trnField.setText("");
            trackingField.setText("");
            loadUnpaidInvoices(null, null);
            loadPaymentHistory(null);
        });

        refreshBtn.addActionListener(e -> {
            shipmentController.reload(); // sync in-memory list
            loadUnpaidInvoices(blankToNull(trnField.getText()), blankToNull(trackingField.getText()));
            loadPaymentHistory(blankToNull(trnField.getText()));
        });
    }

    private JTable createStyledTable(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(26);
        t.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        t.setGridColor(new Color(232, 235, 238));
        t.setShowVerticalLines(false);
        t.setSelectionBackground(PRIMARY);
        t.setSelectionForeground(Color.WHITE);

        JTableHeader th = t.getTableHeader();
        th.setFont(new Font("Segoe UI", Font.BOLD, 13));
        th.setBackground(FIELD_BG);
        th.setBorder(BorderFactory.createLineBorder(BORDER));
        th.setReorderingAllowed(false);
        th.setResizingAllowed(false);

        return t;
    }

    private JButton makePrimaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setBackground(PRIMARY);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        return b;
    }

    private JButton makeSecondaryButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        b.setBackground(new Color(230, 240, 240));
        b.setForeground(new Color(30, 50, 60));
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        return b;
    }

    private String blankToNull(String s) {
        return (s == null || s.trim().isEmpty()) ? null : s.trim();
    }

    // ---------------- Data loaders ----------------
    private void loadUnpaidInvoices(String filterTrn, String filterTracking) {
        unpaidModel.setRowCount(0);
        List<Payment> payments = FileManager.loadPayments();

        List<Payment> filtered = payments.stream()
                .filter(p -> "Unpaid".equalsIgnoreCase(p.getStatus()))
                .filter(p -> filterTrn == null || filterTrn.equalsIgnoreCase(p.getCustomerTrn()))
                .filter(p -> {
                    if (filterTracking == null) return true;
                    String sid = p.getShipmentId();
                    return sid != null && sid.equalsIgnoreCase(filterTracking);
                })
                .collect(Collectors.toList());

        if (filtered.isEmpty()) {
            unpaidModel.addRow(new Object[]{"—", "—", "—", "No Pending Payments"});
            return;
        }

        for (Payment p : filtered) {
            unpaidModel.addRow(new Object[]{
                    safe(p.getCustomerTrn()),
                    safe(p.getShipmentId()),
                    String.format("%.2f", p.getAmount()),
                    p.getStatus()
            });
        }
    }

    private void loadPaymentHistory(String filterTrn) {
        historyModel.setRowCount(0);
        List<Payment> payments = FileManager.loadPayments();

        List<Payment> filtered = payments.stream()
                .filter(p -> "Completed".equalsIgnoreCase(p.getStatus()))
                .filter(p -> filterTrn == null || filterTrn.equalsIgnoreCase(p.getCustomerTrn()))
                .collect(Collectors.toList());

        if (filtered.isEmpty()) {
            historyModel.addRow(new Object[]{"—", "—", "—", "—", "—", "No Payment History"});
            return;
        }

        for (Payment p : filtered) {
            historyModel.addRow(new Object[]{
                    safe(p.getCustomerTrn()),
                    safe(p.getShipmentId()),
                    String.format("%.2f", p.getAmount()),
                    safe(p.getMethod()),
                    p.getStatus(),
                    p.getFormattedDate(),
                    "View Receipt"
            });
        }
    }

    // ---------------- Payment flow ----------------
    private void handlePayment() {
        int row = unpaidTable.getSelectedRow();
        if (row == -1) {
            JOptionPane.showMessageDialog(this, "Select an invoice first.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }

        Object trnVal = unpaidModel.getValueAt(row, 0);
        Object shipVal = unpaidModel.getValueAt(row, 1);
        Object amtVal = unpaidModel.getValueAt(row, 2);

        if (trnVal == null || "—".equals(trnVal) || shipVal == null || "—".equals(shipVal)) {
            JOptionPane.showMessageDialog(this, "No valid unpaid invoice on this row.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String trn = String.valueOf(trnVal);
        String shipmentId = String.valueOf(shipVal);

        double amount;
        try {
            amount = Double.parseDouble(String.valueOf(amtVal).replace(",", "").replace("$", ""));
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid invoice amount.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Confirm
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Take payment of $" + String.format("%.2f", amount) + " for shipment " + shipmentId + " (TRN " + trn + ")?",
                "Confirm Payment", JOptionPane.YES_NO_OPTION
        );
        if (confirm != JOptionPane.YES_OPTION) return;

        // Choose method
        String[] methods = {"Cash", "Card"};
        String method = (String) JOptionPane.showInputDialog(
                this, "Choose payment method:", "Payment Method",
                JOptionPane.PLAIN_MESSAGE, null, methods, "Cash");
        if (method == null) return;

        // If card, ask Tap/Insert + optional PIN on Insert
        if ("Card".equalsIgnoreCase(method)) {
            int choice = JOptionPane.showOptionDialog(
                    this, "Tap or Insert card?", "Card Type",
                    JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE,
                    null, new Object[]{"Tap", "Insert"}, "Tap");
            if (choice == JOptionPane.CLOSED_OPTION) return;

            if (choice == 1) {
                JPasswordField pinField = new JPasswordField(4);
                pinField.setEchoChar('•');
                ((javax.swing.text.AbstractDocument) pinField.getDocument())
                        .setDocumentFilter(new javax.swing.text.DocumentFilter() {
                            @Override
                            public void insertString(FilterBypass fb, int o, String s, javax.swing.text.AttributeSet a)
                                    throws javax.swing.text.BadLocationException {
                                if (s == null) return;
                                String n = fb.getDocument().getText(0, fb.getDocument().getLength()) + s;
                                if (n.matches("\\d{0,4}")) super.insertString(fb, o, s, a);
                            }
                            @Override
                            public void replace(FilterBypass fb, int o, int l, String s, javax.swing.text.AttributeSet a)
                                    throws javax.swing.text.BadLocationException {
                                if (s == null) return;
                                String cur = fb.getDocument().getText(0, fb.getDocument().getLength());
                                String n = cur.substring(0, o) + s + cur.substring(o + l);
                                if (n.matches("\\d{0,4}")) super.replace(fb, o, l, s, a);
                            }
                        });

                int r = JOptionPane.showConfirmDialog(this, pinField, "Enter 4-Digit PIN",
                        JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
                if (r != JOptionPane.OK_OPTION) return;

                String pin = new String(pinField.getPassword());
                if (!pin.matches("\\d{4}")) {
                    JOptionPane.showMessageDialog(this, "PIN must be 4 digits.", "Invalid PIN", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                JOptionPane.showMessageDialog(this, "PIN accepted. Processing…", "Processing",
                        JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "Card tapped successfully.", "Authorized",
                        JOptionPane.INFORMATION_MESSAGE);
            }
        }

        // Resolve the customer object by TRN (for PaymentController API)
        Customer customer = FileManager.loadCustomers().stream()
                .filter(c -> Objects.equals(trn, c.getTrn()))
                .findFirst()
                .orElse(null);

        if (customer == null) {
            // If customer record missing, try to derive from shipment (if present)
            Shipment s = shipmentController.findShipmentByTracking(shipmentId);
            if (s != null && s.getCustomer() != null &&
                trn.equalsIgnoreCase(s.getCustomer().getTrn())) {
                customer = s.getCustomer();
            }
        }

        if (customer == null) {
            JOptionPane.showMessageDialog(this,
                    "Could not find customer with TRN " + trn + ". Payment not processed.",
                    "Customer Missing", JOptionPane.ERROR_MESSAGE);
            return;
        }

        // Process (controller updates payments + shipments, writes amount+timestamp)
        paymentController.processPayment(customer, shipmentId, amount, method);

        // Refresh
        shipmentController.reload();
        loadUnpaidInvoices(blankToNull(trnField.getText()), blankToNull(trackingField.getText()));
        loadPaymentHistory(blankToNull(trnField.getText()));

        JOptionPane.showMessageDialog(this,
                "Payment recorded via " + method + ".", "Payment Complete",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private String safe(String s) { return s == null ? "" : s; }
   
    private void viewReceiptFor(String trn, String shipmentId) {
        Customer customer = FileManager.loadCustomers().stream()
                .filter(c -> trn.equalsIgnoreCase(c.getTrn()))
                .findFirst()
                .orElse(null);

        Shipment shipment = FileManager.loadShipments().stream()
                .filter(s -> String.valueOf(s.getShipmentId()).equalsIgnoreCase(shipmentId)
                        || (s.getTrackingNumber() != null && s.getTrackingNumber().equalsIgnoreCase(shipmentId)))
                .findFirst()
                .orElse(null);

        Payment payment = FileManager.loadPayments().stream()
                .filter(p -> p.getShipmentId().equalsIgnoreCase(shipmentId)
                        && p.getCustomerTrn().equalsIgnoreCase(trn))
                .findFirst()
                .orElse(null);

        if (customer == null || shipment == null || payment == null) {
            JOptionPane.showMessageDialog(this,
                    "Receipt data incomplete or missing.",
                    "Not Found",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        String receiptText = ReceiptGenerator.getOrGenerateReceipt(customer, shipment, payment);

        JTextArea textArea = new JTextArea(receiptText);
        textArea.setEditable(false);
        textArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        textArea.setCaretPosition(0);

        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(600, 500));

        JOptionPane.showMessageDialog(this, scrollPane,
                "Receipt for Shipment " + shipmentId, JOptionPane.INFORMATION_MESSAGE);
            }

}
