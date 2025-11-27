package view.panel;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.util.List;

import controller.ShipmentController;
import model.Customer;
import model.Payment;
import model.Shipment;
import storage.FileManager;
import storage.PaymentDAO;
import storage.ReceiptGenerator;
import view.SmartShipMainFrame;
import view.util.ButtonColumn;

/**
 * CustomerPaymentHistoryPanel
 * ---------------------------
 * Shows all completed payments for the logged-in customer.
 * Data is loaded from the payments table via PaymentDAO.
 */
public class CustomerPaymentPanel extends JPanel {

    private final SmartShipMainFrame mainFrame;
    private final Customer customer;
    private final ShipmentController shipmentController;
    private final PaymentDAO paymentDAO = new PaymentDAO();

    private JTable historyTable;
    private DefaultTableModel historyModel;

    // Palette
    private static final Color PRIMARY  = new Color(10, 45, 50);
    private static final Color BG_SOFT  = new Color(240, 245, 244);
    private static final Color FIELD_BG = Color.WHITE;
    private static final Color BORDER   = new Color(205, 212, 215);

    public CustomerPaymentPanel(SmartShipMainFrame mainFrame,
                                       Customer customer,
                                       ShipmentController shipmentController) {
        this.mainFrame = mainFrame;
        this.customer = customer;
        this.shipmentController = shipmentController;

        initUI();
        loadHistory();
    }

    // ====================== UI ======================
    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(BG_SOFT);

        // Header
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

        refreshBtn.addActionListener(e -> loadHistory());
        backBtn.addActionListener(e ->
                mainFrame.switchPanel(new CustomerDashboardPanel(mainFrame, customer)));

        headerBtns.add(refreshBtn);
        headerBtns.add(backBtn);
        header.add(headerBtns, BorderLayout.EAST);

        add(header, BorderLayout.NORTH);

        // Table
        historyModel = new DefaultTableModel(
                new String[]{"Shipment ID", "Amount (JMD)", "Method",
                        "Status", "Date", "Action"}, 0
        ) {
            @Override public boolean isCellEditable(int row, int col) {
                return col == 5;
            }
        };

        historyTable = createStyledTable(historyModel);
        JScrollPane scrollPane = new JScrollPane(historyTable);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        add(scrollPane, BorderLayout.CENTER);

        // Button column for "View Receipt"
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

    // ====================== DATA LOADING ======================
    private void loadHistory() {
        historyModel.setRowCount(0);

        // Completed payments for this customer from DB
        List<Payment> payments = paymentDAO.findCompleted(customer.getTrn());

        if (payments.isEmpty()) {
            historyModel.addRow(new Object[]{"—", "—", "—", "—",
                    "No Payment History", ""});
            return;
        }

        for (Payment p : payments) {
            historyModel.addRow(new Object[]{
                    p.getShipmentId(),
                    String.format("%.2f", p.getAmount()),
                    safe(p.getMethod()),
                    safe(p.getStatus()),
                    p.getFormattedDate(),
                    "View Receipt"
            });
        }
    }

    // ====================== VIEW RECEIPT ======================
    private void viewReceiptFor(String shipmentId) {
        // Find the shipment in file (shipments are still file-backed)
        List<Shipment> shipments = FileManager.loadShipments();
        Shipment shipment = shipments.stream()
                .filter(s -> String.valueOf(s.getShipmentId()).equalsIgnoreCase(shipmentId)
                        || (s.getTrackingNumber() != null
                        && s.getTrackingNumber().equalsIgnoreCase(shipmentId)))
                .findFirst()
                .orElse(null);

        // Find matching payment again (by shipment and TRN)
        Payment payment = paymentDAO.findCompleted(customer.getTrn()).stream()
                .filter(p -> p.getShipmentId().equalsIgnoreCase(shipmentId))
                .findFirst()
                .orElse(null);

        if (shipment == null || payment == null) {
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
                "Receipt for Shipment " + shipmentId,
                JOptionPane.INFORMATION_MESSAGE);
    }

    private String safe(String s) {
        return (s == null) ? "" : s;
    }
}
