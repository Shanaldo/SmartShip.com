package view.panel;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.text.SimpleDateFormat;
import java.util.List;
import java.util.stream.Collectors;

import controller.*;
import model.*;
import storage.FileManager;
import storage.InvoiceGenerator;
import view.SmartShipMainFrame;
import view.util.ButtonColumn;

/**
 * ClerkInvoicePanel
 * -----------------
 * Displays all invoices for clerks with filter + search options.
 */
public class ClerkInvoicePanel extends JPanel {

    private final SmartShipMainFrame mainFrame;
    private final Clerk clerk;
    private final ShipmentController shipmentController;
    private final PaymentController paymentController;

    private JTable invoiceTable;
    private DefaultTableModel invoiceModel;
    private JComboBox<String> filterBox;
    private JTextField searchField;

    private static final Color PRIMARY  = new Color(10, 45, 50);
    private static final Color BG_SOFT  = new Color(240, 245, 244);
    private static final Color FIELD_BG = Color.WHITE;
    private static final Color BORDER   = new Color(205, 212, 215);

    public ClerkInvoicePanel(SmartShipMainFrame mainFrame, Clerk clerk,
                             ShipmentController shipmentController,
                             PaymentController paymentController) {
        this.mainFrame = mainFrame;
        this.clerk = clerk;
        this.shipmentController = shipmentController;
        this.paymentController  = paymentController;

        initUI();
        loadInvoices("All", "");
    }

    // ==================== UI ====================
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

        // Filter Dropdown
        filterBox = new JComboBox<>(new String[]{"All", "Paid", "Unpaid"});
        filterBox.setFont(new Font("Segoe UI", Font.PLAIN, 13));

        // Search Field
        searchField = new JTextField(15);
        searchField.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        searchField.setToolTipText("Search by Shipment ID or Customer TRN");

        JButton searchBtn = outlineButton("Search");
        JButton refreshBtn = outlineButton("Refresh");
        JButton backBtn    = outlineButton("Back");

        searchBtn.addActionListener(e ->
                loadInvoices((String) filterBox.getSelectedItem(), searchField.getText().trim()));
        refreshBtn.addActionListener(e ->
                loadInvoices((String) filterBox.getSelectedItem(), ""));
        backBtn.addActionListener(e ->
                mainFrame.switchPanel(new ClerkDashboardPanel(mainFrame, clerk)));

        headerBtns.add(new JLabel("Filter:"));
        headerBtns.add(filterBox);
        headerBtns.add(new JLabel("Search:"));
        headerBtns.add(searchField);
        headerBtns.add(searchBtn);
        headerBtns.add(refreshBtn);
        headerBtns.add(backBtn);

        header.add(headerBtns, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // ===== Table =====
        JPanel tablePanel = new JPanel(new BorderLayout());
        invoiceModel = new DefaultTableModel(
                new String[]{"Shipment ID", "Customer TRN", "Amount Due (JMD)", "Zone", "Status", "Date Issued", "Action"}, 0
        ) {
            @Override public boolean isCellEditable(int row, int col) {
                return col == 6; // only the button column is editable
            }
        };

        invoiceTable = createStyledTable(invoiceModel);
        JScrollPane scroll = new JScrollPane(invoiceTable);
        scroll.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        tablePanel.add(scroll, BorderLayout.CENTER);
        add(tablePanel, BorderLayout.CENTER);

        // ===== View Invoice Button =====
        Action viewInvoiceAction = new AbstractAction("View Invoice") {
            @Override
            public void actionPerformed(ActionEvent e) {
                int row = Integer.parseInt(e.getActionCommand());
                String shipmentId = invoiceModel.getValueAt(row, 0).toString();
                viewInvoiceFor(shipmentId);
            }
        };
        new ButtonColumn(invoiceTable, viewInvoiceAction, 6);
    }

    // ==================== TABLE STYLE ====================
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

    // ==================== LOAD INVOICES ====================
    private void loadInvoices(String filter, String searchTerm) {
        invoiceModel.setRowCount(0);
        List<Shipment> shipments = FileManager.loadShipments();

        // Filter by status
        if (!"All".equalsIgnoreCase(filter)) {
            shipments = shipments.stream()
                    .filter(s -> s.getStatus() != null && s.getStatus().equalsIgnoreCase(filter))
                    .collect(Collectors.toList());
        }

        // Search filter
        if (searchTerm != null && !searchTerm.isBlank()) {
            shipments = shipments.stream()
                    .filter(s ->
                            String.valueOf(s.getShipmentId()).equalsIgnoreCase(searchTerm)
                                    || (s.getCustomerTrn() != null && s.getCustomerTrn().equalsIgnoreCase(searchTerm)))
                    .collect(Collectors.toList());
        }

        SimpleDateFormat df = new SimpleDateFormat("yyyy-MM-dd HH:mm");

        for (Shipment s : shipments) {
            if (s.getCustomerTrn() == null) continue;

            double amount = s.getAmountToPay();
            String status = s.getStatus() != null ? s.getStatus() : "N/A";
            String dateIssued = (s.getPaymentDate() != null) ? df.format(s.getPaymentDate()) : "—";

            invoiceModel.addRow(new Object[]{
                    s.getShipmentId(),
                    s.getCustomerTrn(),
                    String.format("%.2f", amount),
                    s.getZone(),
                    status,
                    dateIssued,
                    "View Invoice"
            });
        }

        if (invoiceModel.getRowCount() == 0) {
            invoiceModel.addRow(new Object[]{"—", "—", "—", "—", "No Invoices Found", "—", ""});
        }
    }

    // ==================== VIEW INVOICE ====================
    private void viewInvoiceFor(String shipmentId) {
        List<Shipment> shipments = FileManager.loadShipments();
        Shipment shipment = shipments.stream()
                .filter(s -> String.valueOf(s.getShipmentId()).equalsIgnoreCase(shipmentId))
                .findFirst()
                .orElse(null);

        if (shipment == null) {
            JOptionPane.showMessageDialog(this, "Invoice not found for this shipment.",
                    "Not Found", JOptionPane.ERROR_MESSAGE);
            return;
        }

        Customer customer = shipment.getCustomer();
        if (customer == null) {
            JOptionPane.showMessageDialog(this, "Customer info missing for this shipment.",
                    "Missing Data", JOptionPane.WARNING_MESSAGE);
            return;
        }

        double amount = shipment.getAmountToPay();
        String invoiceText = InvoiceGenerator.getOrGenerateInvoice(customer, shipment, amount);

        JTextArea textArea = new JTextArea(invoiceText);
        textArea.setEditable(false);
        textArea.setFont(new Font("Consolas", Font.PLAIN, 13));
        textArea.setCaretPosition(0);

        JScrollPane scrollPane = new JScrollPane(textArea);
        scrollPane.setPreferredSize(new Dimension(600, 500));

        JOptionPane.showMessageDialog(this, scrollPane,
                "Invoice for Shipment " + shipmentId, JOptionPane.INFORMATION_MESSAGE);
    }
}
