package view.panel;

import controller.ShipmentController;
import model.Manager;
import model.Shipment;
import view.SmartShipMainFrame;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.io.File;
import java.io.PrintWriter;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;

public class ManagerReportsPanel extends JPanel {

    // Theme
    private static final Color PRIMARY    = new Color(10, 45, 50);
    private static final Color MAIN_BG    = new Color(245, 248, 250);
    private static final Color CARD_BG    = Color.WHITE;
    private static final Color BORDER     = new Color(210, 215, 220);
    private static final Color TABLE_GRID = new Color(232, 235, 238);

    private final SmartShipMainFrame mainFrame;
    private final Manager manager;
    private final ShipmentController shipmentController;

    // Summary labels
    private JLabel totalShipmentsLabel;
    private JLabel deliveredShipmentsLabel;
    private JLabel totalRevenueLabel;

    // Period filter
    private JComboBox<String> periodBox;

    // Table
    private JTable table;
    private DefaultTableModel model;

    private final SimpleDateFormat dateFmt = new SimpleDateFormat("yyyy-MM-dd");
    private final NumberFormat currencyFmt = NumberFormat.getCurrencyInstance(Locale.US);

    public ManagerReportsPanel(SmartShipMainFrame mainFrame,
                               Manager manager,
                               ShipmentController shipmentController) {
        this.mainFrame = mainFrame;
        this.manager = manager;
        this.shipmentController = shipmentController;

        setLayout(new BorderLayout());
        setBackground(MAIN_BG);

        add(buildHeader(), BorderLayout.NORTH);
        add(buildContent(), BorderLayout.CENTER);

        loadData();   // initial load = All
    }

    // =========================================================
    // HEADER
    // =========================================================
    private JComponent buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(PRIMARY);
        header.setBorder(new EmptyBorder(10, 18, 10, 18));

        JLabel title = new JLabel("Reports & Summary");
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

        // -------- Summary cards --------
        JPanel summaryRow = new JPanel(new GridLayout(1, 3, 12, 0));
        summaryRow.setOpaque(false);

        totalShipmentsLabel    = createSummaryCard(summaryRow, "Total Shipments");
        deliveredShipmentsLabel = createSummaryCard(summaryRow, "Delivered Shipments");
        totalRevenueLabel      = createSummaryCard(summaryRow, "Total Revenue");

        root.add(summaryRow, BorderLayout.NORTH);

        // -------- Center (filters + table) --------
        JPanel center = new JPanel(new BorderLayout());
        center.setOpaque(false);
        center.setBorder(new EmptyBorder(12, 0, 0, 0));

        // Filter bar: All / Today / This Week / This Month
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
        filters.setOpaque(false);

        filters.add(new JLabel("Period:"));

        periodBox = new JComboBox<>(new String[] {
                "All",
                "Today",
                "This Week",
                "This Month"
        });
        filters.add(periodBox);

        JButton applyFilter = makePrimaryButton("Apply");
        JButton resetFilter = makeOutlineButton("Reset");

        applyFilter.addActionListener(e -> loadData());
        resetFilter.addActionListener(e -> {
            periodBox.setSelectedIndex(0);
            loadData();
        });

        filters.add(applyFilter);
        filters.add(resetFilter);

        center.add(filters, BorderLayout.NORTH);

        // Table
        model = new DefaultTableModel(new String[]{
                "ID", "Tracking #", "Customer", "Status", "Payment Date", "Amount Paid", "Driver"
        }, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };

        table = createStyledTable(model);
        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));

        center.add(scroll, BorderLayout.CENTER);

        root.add(center, BorderLayout.CENTER);

        // -------- Bottom: Export --------
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 10));
        bottom.setOpaque(false);

        JButton exportBtn = makePrimaryButton("Export to CSV");
        exportBtn.addActionListener(this::handleExportCsv);

        bottom.add(exportBtn);
        root.add(bottom, BorderLayout.SOUTH);

        return root;
    }

    private JLabel createSummaryCard(JPanel parentRow, String title) {
        JPanel card = new JPanel(new BorderLayout());
        card.setBackground(CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                new EmptyBorder(10, 12, 10, 12)
        ));

        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        titleLbl.setForeground(new Color(90, 95, 100));

        JLabel valueLbl = new JLabel("0");
        valueLbl.setFont(new Font("Segoe UI", Font.BOLD, 22));
        valueLbl.setForeground(PRIMARY);

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLbl, BorderLayout.CENTER);

        parentRow.add(card);
        return valueLbl;
    }

    private JTable createStyledTable(DefaultTableModel model) {
        JTable t = new JTable(model);
        t.setRowHeight(26);
        t.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        t.setGridColor(TABLE_GRID);
        t.setShowVerticalLines(false);
        t.setSelectionBackground(PRIMARY);
        t.setSelectionForeground(Color.WHITE);

        JTableHeader th = t.getTableHeader();
        th.setFont(new Font("Segoe UI", Font.BOLD, 13));
        th.setBackground(CARD_BG);
        th.setBorder(BorderFactory.createLineBorder(BORDER));
        th.setReorderingAllowed(false);

        return t;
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
    // DATA + FILTERING
    // =========================================================
    private void loadData() {
        model.setRowCount(0);

        List<Shipment> all = shipmentController.getAllShipments();
        if (all == null) all = Collections.emptyList();

        String selectedPeriod = (String) periodBox.getSelectedItem();
        Date today = new Date();

        int totalShipments   = 0;
        int deliveredCount   = 0;
        double totalRevenue  = 0.0;

        for (Shipment s : all) {
            totalShipments++;

            Date payDate = s.getPaymentDate();
            if (!matchesPeriod(payDate, selectedPeriod, today)) {
                // payment date not in filter window → skip from table & revenue
                continue;
            }

            String status = safe(s.getStatus());
            if ("Delivered".equalsIgnoreCase(status)) {
                deliveredCount++;
            }

            double amount = s.getAmountPaid();
            totalRevenue += amount;

            String customerName = "";
            if (s.getCustomer() != null && s.getCustomer().getUsername() != null) {
                customerName = s.getCustomer().getUsername();
            }

            String dateStr = (payDate != null) ? dateFmt.format(payDate) : "";
            String driverLic = safe(s.getDriverLicense());

            model.addRow(new Object[] {
                    s.getShipmentId(),
                    safe(s.getTrackingNumber()),
                    customerName,
                    status,
                    dateStr,
                    currencyFmt.format(amount),
                    driverLic
            });
        }

        totalShipmentsLabel.setText(String.valueOf(totalShipments));
        deliveredShipmentsLabel.setText(String.valueOf(deliveredCount));
        totalRevenueLabel.setText(currencyFmt.format(totalRevenue));
    }

    /**
     * Checks if a payment date falls into the selected period.
     * - "All": always true
     * - "Today": same yyyy-MM-dd
     * - "This Week": within last 7 days (inclusive)
     * - "This Month": same month + year
     */
    private boolean matchesPeriod(Date paymentDate, String period, Date today) {
        if (paymentDate == null) return false;  // unpaid / no date

        if (period == null || "All".equalsIgnoreCase(period)) return true;

        Calendar calPay = Calendar.getInstance();
        calPay.setTime(paymentDate);

        Calendar calToday = Calendar.getInstance();
        calToday.setTime(today);

        if ("Today".equalsIgnoreCase(period)) {
            return calPay.get(Calendar.YEAR)  == calToday.get(Calendar.YEAR) &&
                   calPay.get(Calendar.DAY_OF_YEAR) == calToday.get(Calendar.DAY_OF_YEAR);
        }

        if ("This Week".equalsIgnoreCase(period)) {
            // last 7 days including today
            Calendar weekAgo = Calendar.getInstance();
            weekAgo.setTime(today);
            weekAgo.add(Calendar.DAY_OF_YEAR, -6);

            return !paymentDate.before(weekAgo.getTime()) &&
                   !paymentDate.after(today);
        }

        if ("This Month".equalsIgnoreCase(period)) {
            return calPay.get(Calendar.YEAR)  == calToday.get(Calendar.YEAR) &&
                   calPay.get(Calendar.MONTH) == calToday.get(Calendar.MONTH);
        }

        return true;
    }

    // =========================================================
    // EXPORT
    // =========================================================
    private void handleExportCsv(ActionEvent e) {
        if (model.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this,
                    "There is no data to export for the selected period.",
                    "Nothing to Export",
                    JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export report to CSV");
        int result = chooser.showSaveDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) return;

        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }

        try (PrintWriter pw = new PrintWriter(file, "UTF-8")) {
            // header
            for (int c = 0; c < model.getColumnCount(); c++) {
                if (c > 0) pw.print(",");
                pw.print(model.getColumnName(c));
            }
            pw.println();

            // rows
            for (int r = 0; r < model.getRowCount(); r++) {
                for (int c = 0; c < model.getColumnCount(); c++) {
                    if (c > 0) pw.print(",");
                    Object val = model.getValueAt(r, c);
                    String text = (val == null) ? "" : val.toString().replace(",", " ");
                    pw.print(text);
                }
                pw.println();
            }

            pw.flush();
            JOptionPane.showMessageDialog(this,
                    "Report exported to:\n" + file.getAbsolutePath(),
                    "Export Complete",
                    JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this,
                    "Error exporting CSV: " + ex.getMessage(),
                    "Export Error",
                    JOptionPane.ERROR_MESSAGE);
        }
    }

    // =========================================================
    // UTIL
    // =========================================================
    private String safe(String s) {
        return (s == null) ? "" : s;
    }
}
