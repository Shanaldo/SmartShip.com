package view.panel;

import model.Manager;
import model.Payment;
import model.Shipment;
import model.ShipmentStatus;
import util.Format;
import view.SmartShipMainFrame;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.List;

/**
 * ManagerReportsPanel
 * -------------------
 * Revenue and shipment figures for a chosen period, broken down by zone and
 * service type, with the payment list underneath and CSV export.
 *
 * Revenue comes from completed rows in the payments table (the original
 * read it from shipments.txt, which was usually zero after a reload).
 */
public class ManagerReportsPanel extends JPanel {

    private static final String[] PERIODS = {"Today", "Last 7 days", "This month", "This year", "All time"};

    private final SmartShipMainFrame frame;
    private final JComboBox<String> period = UI.combo(PERIODS);
    private final JLabel revenue = new JLabel(), paymentsCount = new JLabel(), created = new JLabel(), delivered = new JLabel();
    private final DefaultTableModel zoneModel = UI.model("Zone", "Payments", "Revenue");
    private final DefaultTableModel typeModel = UI.model("Service", "Payments", "Revenue");
    private final DefaultTableModel detailModel = UI.model("Date", "Receipt #", "Customer", "Shipment", "Zone", "Service", "Method", "Amount");

    public ManagerReportsPanel(SmartShipMainFrame frame, Manager manager) {
        this.frame = frame;
        setLayout(new BorderLayout());

        JButton export = UI.headerButton("Export CSV");
        export.addActionListener(e -> exportCsv());
        period.setSelectedItem("This month");
        period.addActionListener(e -> load());

        JPanel tiles = new JPanel(new GridLayout(1, 4, 14, 0));
        tiles.setOpaque(false);
        tiles.add(UI.statTile("Revenue", revenue, "Completed payments", Theme.SUCCESS));
        tiles.add(UI.statTile("Payments", paymentsCount, "Invoices paid", Theme.PRIMARY));
        tiles.add(UI.statTile("Shipments created", created, "New bookings", Theme.INFO));
        tiles.add(UI.statTile("Delivered", delivered, "Of those created", Theme.TEXT));

        JPanel breakdown = new JPanel(new GridLayout(1, 2, 14, 0));
        breakdown.setOpaque(false);
        breakdown.add(smallTable("By zone", zoneModel));
        breakdown.add(smallTable("By service type", typeModel));
        breakdown.setPreferredSize(new Dimension(0, 200));

        JPanel detail = new JPanel(new BorderLayout(0, 6));
        detail.setOpaque(false);
        detail.add(UI.title("Payments in this period"), BorderLayout.NORTH);
        detail.add(UI.tableCard(UI.table(detailModel, "No payments in this period.")), BorderLayout.CENTER);

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(UI.toolbar(new JComponent[]{UI.filter("Period", period)}), BorderLayout.NORTH);
        top.add(tiles, BorderLayout.CENTER);

        JPanel middle = new JPanel(new BorderLayout(0, 14));
        middle.setOpaque(false);
        middle.add(breakdown, BorderLayout.NORTH);
        middle.add(detail, BorderLayout.CENTER);

        JPanel content = new JPanel(new BorderLayout(0, 14));
        content.setOpaque(false);
        content.add(top, BorderLayout.NORTH);
        content.add(middle, BorderLayout.CENTER);

        add(UI.page(UI.header("Reports", "Business performance by period.", export), content));
        load();
    }

    private static JComponent smallTable(String title, DefaultTableModel m) {
        JPanel p = new JPanel(new BorderLayout(0, 6));
        p.setOpaque(false);
        p.add(UI.title(title), BorderLayout.NORTH);
        p.add(UI.tableCard(UI.table(m, "No data.")), BorderLayout.CENTER);
        return p;
    }

    /** Start of the chosen period (null = all time). */
    private LocalDateTime periodStart() {
        LocalDate today = LocalDate.now();
        return switch ((String) Objects.requireNonNull(period.getSelectedItem())) {
            case "Today" -> today.atStartOfDay();
            case "Last 7 days" -> today.minusDays(6).atStartOfDay();
            case "This month" -> today.withDayOfMonth(1).atStartOfDay();
            case "This year" -> today.withDayOfYear(1).atStartOfDay();
            default -> null;
        };
    }

    private boolean inPeriod(LocalDateTime t, LocalDateTime start) {
        return start == null || (t != null && !t.isBefore(start));
    }

    private void load() {
        LocalDateTime start = periodStart();
        Map<String, Shipment> byId = new HashMap<>();
        List<Shipment> shipments = frame.getShipmentController().getAllShipments();
        for (Shipment s : shipments) byId.put(String.valueOf(s.getShipmentId()), s);

        Map<String, double[]> zones = new TreeMap<>();   // [count, revenue]
        Map<String, double[]> types = new TreeMap<>();
        detailModel.setRowCount(0);
        double total = 0;
        int count = 0;
        for (Payment p : frame.getPaymentController().getCompletedPayments()) {
            if (!inPeriod(p.getDateTime(), start)) continue;
            Shipment s = byId.get(p.getShipmentId());
            String zone = s == null ? "Unknown" : Format.orDash(s.getZone());
            String type = s == null ? "Unknown" : Format.orDash(s.getType());
            zones.computeIfAbsent(zone, k -> new double[2]);
            types.computeIfAbsent(type, k -> new double[2]);
            zones.get(zone)[0]++; zones.get(zone)[1] += p.getAmount();
            types.get(type)[0]++; types.get(type)[1] += p.getAmount();
            total += p.getAmount();
            count++;
            detailModel.addRow(new Object[]{Format.dateTime(p.getDateTime()), "RCPT-" + String.format("%05d", p.getPaymentId()),
                    s == null ? "—" : s.getCustomerName(), p.getShipmentId(), zone, type, p.getMethod(), Format.money(p.getAmount())});
        }
        fill(zoneModel, zones);
        fill(typeModel, types);

        long newShipments = shipments.stream().filter(s -> inPeriod(s.getCreatedDate(), start)).count();
        long deliveredCount = shipments.stream()
                .filter(s -> inPeriod(s.getCreatedDate(), start) && ShipmentStatus.DELIVERED.equals(s.getStatus())).count();

        revenue.setText(Format.money(total));
        paymentsCount.setText(String.valueOf(count));
        created.setText(String.valueOf(newShipments));
        delivered.setText(String.valueOf(deliveredCount));
    }

    private static void fill(DefaultTableModel m, Map<String, double[]> data) {
        m.setRowCount(0);
        for (Map.Entry<String, double[]> e : data.entrySet()) {
            m.addRow(new Object[]{e.getKey(), (int) e.getValue()[0], Format.money(e.getValue()[1])});
        }
    }

    private void exportCsv() {
        if (detailModel.getRowCount() == 0) { UI.info(this, "There are no payments in this period to export."); return; }
        JFileChooser chooser = new JFileChooser();
        chooser.setSelectedFile(new File("SmartShip_Report_" + LocalDate.now() + ".csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase().endsWith(".csv")) file = new File(file.getParentFile(), file.getName() + ".csv");

        try (PrintWriter pw = new PrintWriter(file, StandardCharsets.UTF_8)) {
            pw.println("SmartShip Jamaica report," + period.getSelectedItem() + ",generated " + Format.dateTime(LocalDateTime.now()));
            pw.println("Revenue," + quote(revenue.getText()));
            pw.println();
            for (int c = 0; c < detailModel.getColumnCount(); c++) {
                if (c > 0) pw.print(',');
                pw.print(detailModel.getColumnName(c));
            }
            pw.println();
            for (int r = 0; r < detailModel.getRowCount(); r++) {
                for (int c = 0; c < detailModel.getColumnCount(); c++) {
                    if (c > 0) pw.print(',');
                    pw.print(quote(String.valueOf(detailModel.getValueAt(r, c))));
                }
                pw.println();
            }
            UI.info(this, "Report saved to\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            UI.error(this, "Could not export: " + ex.getMessage());
        }
    }

    private static String quote(String s) {
        return (s.contains(",") || s.contains("\"")) ? "\"" + s.replace("\"", "\"\"") + "\"" : s;
    }
}
