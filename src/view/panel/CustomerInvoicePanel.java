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

/**
 * CustomerInvoicePanel
 * --------------------
 * Displays invoices for the customer's shipments.
 * Uses PaymentDAO to show invoice status and date from the database.
 */
public class CustomerInvoicePanel extends JPanel {

    private final SmartShipMainFrame mainFrame;
    private final Customer customer;
    private final ShipmentController shipmentController;

    private JTable invoiceTable;
    private DefaultTableModel invoiceModel;

    // DB access for payments
    private final PaymentDAO paymentDAO = new PaymentDAO();

    // --- Palette ---
    private static final Color PRIMARY  = new Color(10, 45, 50);
    private static final Color BG_SOFT  = new Color(240, 245, 244);
    private static final Color FIELD_BG = Color.WHITE;
    private static final Color BORDER   = new Color(205, 212, 215);

    public CustomerInvoicePanel(SmartShipMainFrame mainFrame,
                                Customer customer,
                                ShipmentController shipmentController) {
        this.mainFrame = mainFrame;
        this.customer = customer;
        this.shipmentController = shipmentController;

        initUI();
        loadInvoices();
    }

    // ====================== UI SETUP ======================
    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(BG_SOFT);

        // ===== Header =====
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PRIMARY);
        header.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));

        JLabel title = new JLabel("Invoices");
        title.setFont(new Font("Segoe UI", Font.BOLD, 24));
        title.setForeground(Color.WHITE);
        header.add(title, BorderLayout.WEST);

        JPanel headerBtns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        headerBtns.setOpaque(false);

        JButton refreshBtn = outlineButton("Refresh");
        JButton backBtn    = outlineButton("Back");

        refreshBtn.addActionListener(e -> loadInvoices());
        backBtn.addActionListener(e ->
                mainFrame.switchPanel(new CustomerDashboardPanel(mainFrame, customer)));

        headerBtns.add(refreshBtn);
        headerBtns.add(backBtn);
        header.add(headerBtns, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // ===== Table =====
        JPanel invoicePanel = new JPanel(new BorderLayout());

        invoiceModel = new DefaultTableModel(
                new String[]{"Shipment ID", "Amount (JMD)", "Zone",
                        "Status", "Date Issued", "Action"}, 0
        ) {
            @Override public boolean isCellEditable(int row, int col) {
                return col == 5; // Only “Action” column has buttons
            }
        };

        invoiceTable = createStyledTable(invoiceModel);
        JScrollPane scrollPane = new JScrollPane(invoiceTable);
        scrollPane.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        invoicePanel.add(scrollPane, BorderLayout.CENTER);

        add(invoicePanel, BorderLayout.CENTER);

        // === Add “View Invoice” Button Column ===
        Action viewInvoiceAction = new AbstractAction("View Invoice") {
            @Override
            public void actionPerformed(ActionEvent e) {
                int row = Integer.parseInt(e.getActionCommand());
                String shipmentId = invoiceModel.getValueAt(row, 0).toString();
                viewInvoiceFor(shipmentId);
            }
        };
        new ButtonColumn(invoiceTable, viewInvoiceAction, 5);
    }

    // ====================== TABLE STYLE ======================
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

    // ====================== BUTTON STYLE ======================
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

    // ====================== LOAD INVOICES ======================
    private void loadInvoices() {
        invoiceModel.setRowCount(0);

        // always reload from file so it's fresh
        shipmentController.reload();
        List<Shipment> shipments = FileManager.loadShipments();

        for (Shipment s : shipments) {
            if (s.getCustomerTrn() == null ||
                !s.getCustomerTrn().equalsIgnoreCase(customer.getTrn())) {
                continue;
            }

            String shipmentKey = String.valueOf(s.getShipmentId());

            // ---- pull latest payment / invoice from DB ----
            Payment latest = paymentDAO.findLatestForShipment(shipmentKey);

            double amount = (latest != null) ? latest.getAmount() : s.getAmountToPay();

            String status;
            String dateIssued;

            if (latest != null) {
                status = "Completed".equalsIgnoreCase(latest.getStatus())
                        ? "Paid"
                        : "Unpaid";
                dateIssued = latest.getFormattedDate();
            } else {
                // fallback: use shipment info
                status = (s.getStatus() != null &&
                        s.getStatus().equalsIgnoreCase("Paid")) ? "Paid" : "Unpaid";

                dateIssued = (s.getPaymentDate() != null)
                        ? new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm")
                                .format(s.getPaymentDate())
                        : "—";
            }
            // -----------------------------------------------

            invoiceModel.addRow(new Object[]{
                    s.getShipmentId(),
                    String.format("%.2f", amount),
                    s.getZone(),
                    status,
                    dateIssued,
                    "View Invoice"
            });
        }

        if (invoiceModel.getRowCount() == 0) {
            invoiceModel.addRow(new Object[]{"—", "—", "—",
                    "No Invoices Found", "—", ""});
        }
    }

    // ====================== VIEW INVOICE ======================
    private void viewInvoiceFor(String shipmentId) {
        List<Shipment> shipments = FileManager.loadShipments();
        Shipment shipment = shipments.stream()
                .filter(s -> String.valueOf(s.getShipmentId()).equalsIgnoreCase(shipmentId)
                        || (s.getTrackingNumber() != null
                        && s.getTrackingNumber().equalsIgnoreCase(shipmentId)))
                .findFirst()
                .orElse(null);

        if (shipment == null) {
            JOptionPane.showMessageDialog(this,
                    "Invoice not found for this shipment.",
                    "Not Found",
                    JOptionPane.ERROR_MESSAGE);
            return;
        }

        String shipmentKey = String.valueOf(shipment.getShipmentId());
        Payment latest = paymentDAO.findLatestForShipment(shipmentKey);

        double amount = (latest != null) ? latest.getAmount()
                                         : shipment.getAmountToPay();

        String invoiceText = InvoiceGenerator.getOrGenerateInvoice(customer, shipment, amount);

        JTextArea textArea = new JTextArea(invoiceText);
        textArea.setEditable(false);
        textArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        textArea.setCaretPosition(0);

        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(600, 500));

        JOptionPane.showMessageDialog(this, scrollPane,
                "Invoice for Shipment " + shipmentId,
                JOptionPane.INFORMATION_MESSAGE);
    }
}
