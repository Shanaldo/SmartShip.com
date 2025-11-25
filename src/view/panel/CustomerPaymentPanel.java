package view.panel;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.List;

import controller.*;
import model.*;
import storage.*;
import view.SmartShipMainFrame;
import view.util.ButtonColumn;

public class CustomerPaymentPanel extends JPanel {

    private final SmartShipMainFrame mainFrame;
    private final Customer customer;

    @SuppressWarnings("unused")
    private final ShipmentController shipmentController;
    @SuppressWarnings("unused")
    private final PaymentController paymentController;

    private JTable historyTable;
    private DefaultTableModel historyModel;

    // --- Palette ---
    private static final Color PRIMARY  = new Color(10, 45, 50);
    private static final Color BG_SOFT  = new Color(240, 245, 244);
    private static final Color FIELD_BG = Color.WHITE;
    private static final Color BORDER   = new Color(205, 212, 215);

    public CustomerPaymentPanel(SmartShipMainFrame mainFrame,
                                Customer customer,
                                ShipmentController shipmentController,
                                PaymentController paymentController) {
        this.mainFrame = mainFrame;
        this.customer = customer;
        this.shipmentController = shipmentController;
        this.paymentController  = paymentController;

        initUI();
        loadPaymentHistory();
    }

    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(BG_SOFT);

        // ===== Header =====
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PRIMARY);
        header.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));

        JLabel title = new JLabel("Payment History");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(Color.WHITE);
        header.add(title, BorderLayout.WEST);

        JPanel headerBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        headerBtns.setOpaque(false);

        JButton refreshBtn = outlineButton("Refresh");
        JButton backBtn    = outlineButton("Back");

        refreshBtn.addActionListener(e -> loadPaymentHistory());
        backBtn.addActionListener(e -> mainFrame.switchPanel(new CustomerDashboardPanel(mainFrame, customer)));

        headerBtns.add(refreshBtn);
        headerBtns.add(backBtn);
        header.add(headerBtns, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // ===== History Table =====
        JPanel historyPanel = new JPanel(new BorderLayout());

        historyModel = new DefaultTableModel(
                new String[]{"Shipment ID", "Amount (JMD)", "Method", "Status", "Date", "Action"}, 0
        ) {
            @Override public boolean isCellEditable(int row, int col) {
                return col == 5; // Only “Action” column is editable (button)
            }
        };

        historyTable = createStyledTable(historyModel);
        JScrollPane historyScroll = new JScrollPane(historyTable);
        historyScroll.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        historyPanel.add(historyScroll, BorderLayout.CENTER);
        add(historyPanel, BorderLayout.CENTER);

        // === Add “View Receipt” Button Column ===
        Action viewReceiptAction = new AbstractAction("View Receipt") {
            @Override
            public void actionPerformed(ActionEvent e) {
                int row = Integer.parseInt(e.getActionCommand());
                String shipmentId = historyModel.getValueAt(row, 0).toString();
                viewReceiptFor(shipmentId);
            }
        };
        new ButtonColumn(historyTable, viewReceiptAction, 5);
    }

    // ---- Table Styling ----
    private JTable createStyledTable(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setRowHeight(28);
        table.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        table.setGridColor(new Color(232, 235, 238));
        table.setShowVerticalLines(false);
        table.setSelectionBackground(PRIMARY);
        table.setSelectionForeground(Color.WHITE);

        JTableHeader th = table.getTableHeader();
        th.setFont(new Font("Segoe UI", Font.BOLD, 13));
        th.setBackground(FIELD_BG);
        th.setBorder(BorderFactory.createLineBorder(BORDER));
        th.setReorderingAllowed(false);
        th.setResizingAllowed(false);

        return table;
    }

    // ---- Buttons ----
    private JButton outlineButton(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(PRIMARY);
        b.setBackground(Color.WHITE);
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(PRIMARY),
                BorderFactory.createEmptyBorder(6, 14, 6, 14)
        ));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    // ===================== DATA LOADER =====================
    private void loadPaymentHistory() {
        historyModel.setRowCount(0);
        List<Payment> payments = FileManager.loadPayments();

        for (Payment p : payments) {
            if (p.getCustomerTrn() != null &&
                p.getCustomerTrn().equalsIgnoreCase(customer.getTrn()) &&
                p.getStatus().equalsIgnoreCase("Completed")) {

                historyModel.addRow(new Object[]{
                        p.getShipmentId(),
                        String.format("%.2f", p.getAmount()),
                        p.getMethod(),
                        p.getStatus(),
                        p.getFormattedDate(),
                        "View Receipt"
                });
            }
        }

        if (historyModel.getRowCount() == 0) {
            historyModel.addRow(new Object[]{"—", "—", "—", "—", "No Payment History", ""});
        }
    }

    // ===================== VIEW RECEIPT =====================
    private void viewReceiptFor(String shipmentId) {
        List<Shipment> shipments = FileManager.loadShipments();
        Shipment shipment = shipments.stream()
                .filter(s -> String.valueOf(s.getShipmentId()).equalsIgnoreCase(shipmentId)
                        || (s.getTrackingNumber() != null && s.getTrackingNumber().equalsIgnoreCase(shipmentId)))
                .findFirst()
                .orElse(null);

        List<Payment> payments = FileManager.loadPayments();
        Payment payment = payments.stream()
                .filter(p -> p.getShipmentId().equalsIgnoreCase(shipmentId))
                .findFirst()
                .orElse(null);

        if (shipment == null || payment == null) {
            JOptionPane.showMessageDialog(this,
                    "Receipt not found for this shipment.",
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
