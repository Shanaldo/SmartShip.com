package view.panel;

import model.*;
import util.Format;
import view.SmartShipMainFrame;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.util.Map;

/**
 * ManagerOverviewPanel
 * --------------------
 * Operations at a glance: a bar chart of shipments per stage, driver
 * utilisation, and the key money figures. All numbers come from the database.
 */
public class ManagerOverviewPanel extends JPanel {

    private final SmartShipMainFrame frame;
    private final JPanel body = new JPanel(new BorderLayout(0, 16));

    public ManagerOverviewPanel(SmartShipMainFrame frame, Manager manager) {
        this.frame = frame;
        setLayout(new BorderLayout());

        JButton refresh = UI.headerButton("Refresh");
        refresh.addActionListener(e -> refresh());

        body.setOpaque(false);
        add(UI.page(UI.header("Operations Overview", "Where every package is right now.", refresh), body));
        refresh();
    }

    private void refresh() {
        body.removeAll();

        List<Shipment> shipments = frame.getShipmentController().getAllShipments();
        Map<String, Integer> counts = frame.getShipmentController().countByStatus(shipments);
        List<Driver> drivers = frame.getDriverController().getAllDrivers();
        List<Payment> payments = frame.getPaymentController().getAllPayments();

        double revenue = payments.stream().filter(Payment::isPaid).mapToDouble(Payment::getAmount).sum();
        double outstanding = payments.stream().filter(Payment::isUnpaid).mapToDouble(Payment::getAmount).sum();
        long waitingForDriver = counts.get(ShipmentStatus.PAID);
        int capacity = drivers.stream().filter(d -> Driver.STATUS_AVAILABLE.equals(d.getStatus()))
                .mapToInt(Driver::getVehicleCapacity).sum();
        int carrying = drivers.stream().mapToInt(Driver::getNumOfPackages).sum();

        // ---- top tiles ----
        JPanel tiles = new JPanel(new GridLayout(1, 4, 14, 0));
        tiles.setOpaque(false);
        tiles.add(UI.statTile("Revenue collected", new JLabel(Format.money(revenue)), "Completed payments", Theme.SUCCESS));
        tiles.add(UI.statTile("Outstanding", new JLabel(Format.money(outstanding)), "Unpaid invoices", Theme.WARNING));
        tiles.add(UI.statTile("Waiting for a driver", new JLabel(String.valueOf(waitingForDriver)), "Paid, not yet dispatched",
                waitingForDriver > 0 ? Theme.DANGER : Theme.TEXT));
        tiles.add(UI.statTile("Fleet in use", new JLabel(carrying + " / " + capacity),
                "Packages vs on-duty capacity", Theme.INFO));
        body.add(tiles, BorderLayout.NORTH);

        // ---- chart + drivers ----
        JPanel chartCard = UI.card(new BorderLayout(0, 10));
        chartCard.add(UI.title("Shipments by stage"), BorderLayout.NORTH);
        chartCard.add(new BarChart(counts), BorderLayout.CENTER);

        JPanel driverCard = UI.card(new BorderLayout(0, 10));
        driverCard.setPreferredSize(new Dimension(360, 0));
        driverCard.add(UI.title("Driver load"), BorderLayout.NORTH);
        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        if (drivers.isEmpty()) list.add(UI.muted("No drivers yet."));
        for (Driver d : drivers) list.add(driverRow(d));
        JScrollPane sp = new JScrollPane(list);
        sp.setBorder(null);
        sp.getViewport().setOpaque(false);
        sp.setOpaque(false);
        driverCard.add(sp, BorderLayout.CENTER);

        JPanel middle = new JPanel(new BorderLayout(16, 0));
        middle.setOpaque(false);
        middle.add(chartCard, BorderLayout.CENTER);
        middle.add(driverCard, BorderLayout.EAST);
        body.add(middle, BorderLayout.CENTER);

        body.revalidate();
        body.repaint();
    }

    private JComponent driverRow(Driver d) {
        JPanel row = new JPanel(new BorderLayout(0, 4));
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(6, 0, 8, 0));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));
        JLabel name = UI.label(d.getFullName() + "  •  " + d.getVehicleType());
        JLabel load = UI.muted(d.getNumOfPackages() + "/" + d.getVehicleCapacity() + "  " + d.getDisplayStatus());
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(name, BorderLayout.WEST);
        top.add(load, BorderLayout.EAST);
        JProgressBar bar = new JProgressBar(0, Math.max(1, d.getVehicleCapacity()));
        bar.setValue(d.getNumOfPackages());
        bar.setForeground(d.hasCapacity() ? Theme.PRIMARY : Theme.DANGER);
        bar.setBackground(Theme.ROW_ALT);
        bar.setBorderPainted(false);
        bar.setPreferredSize(new Dimension(10, 8));
        row.add(top, BorderLayout.NORTH);
        row.add(bar, BorderLayout.CENTER);
        return row;
    }

    /** Simple horizontal bar chart drawn with Java 2D. */
    private static class BarChart extends JComponent {
        private final Map<String, Integer> data;

        BarChart(Map<String, Integer> data) {
            this.data = data;
            setPreferredSize(new Dimension(500, 320));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Theme.textHints(g2);
            int max = Math.max(1, data.values().stream().mapToInt(Integer::intValue).max().orElse(1));
            int labelW = 130, valueW = 40;
            int rowH = Math.max(22, Math.min(34, getHeight() / Math.max(1, data.size())));
            int barMax = getWidth() - labelW - valueW - 10;
            int y = 4;
            g2.setFont(Theme.regular(13));
            FontMetrics fm = g2.getFontMetrics();
            for (Map.Entry<String, Integer> e : data.entrySet()) {
                int w = (int) Math.round(barMax * (e.getValue() / (double) max));
                g2.setColor(Theme.TEXT);
                g2.drawString(e.getKey(), 0, y + (rowH + fm.getAscent()) / 2 - 3);
                g2.setColor(Theme.ROW_ALT);
                g2.fillRoundRect(labelW, y + 5, barMax, rowH - 12, 8, 8);
                g2.setColor(Theme.statusColor(e.getKey()));
                if (w > 0) g2.fillRoundRect(labelW, y + 5, Math.max(w, 6), rowH - 12, 8, 8);
                g2.setColor(Theme.TEXT);
                g2.setFont(Theme.bold(13));
                g2.drawString(String.valueOf(e.getValue()), labelW + barMax + 10, y + (rowH + fm.getAscent()) / 2 - 3);
                g2.setFont(Theme.regular(13));
                y += rowH;
            }
            g2.dispose();
        }
    }
}
