package view.panel;

import model.Driver;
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
import java.util.List;

/**
 * ManagerDashboardPanel  ("Overview")
 * ---------------------
 * The manager's home page: business numbers at a glance, quick links and
 * the latest payments.
 */
public class ManagerDashboardPanel extends JPanel {

    public ManagerDashboardPanel(SmartShipMainFrame frame, Manager manager) {
        setLayout(new BorderLayout());

        List<Shipment> all = frame.getShipmentController().getAllShipments();
        long inProgress = all.stream().filter(s -> !ShipmentStatus.isFinished(s.getStatus())).count();
        List<Payment> paid = frame.getPaymentController().getCompletedPayments();
        double revenue = paid.stream().mapToDouble(Payment::getAmount).sum();
        List<Driver> drivers = frame.getDriverController().getAllDrivers();
        long onDuty = drivers.stream().filter(d -> Driver.STATUS_AVAILABLE.equals(d.getStatus())).count();
        int openTickets = frame.getSupportController().countOpen();

        JButton refresh = UI.secondaryButton("Refresh", "refresh");
        JButton reports = UI.primaryButton("View reports", "chart");
        refresh.addActionListener(e -> frame.switchPanel(new ManagerDashboardPanel(frame, manager)));
        reports.addActionListener(e -> frame.switchPanel(new ManagerReportsPanel(frame, manager)));

        DefaultTableModel m = UI.model("Receipt", "Shipment", "Method", "Amount", "Paid on");
        paid.stream().limit(6).forEach(p -> m.addRow(new Object[]{
                new UI.Cell("doc", "RCPT-" + String.format("%05d", p.getPaymentId()), "TRN " + p.getCustomerTrn()),
                p.getShipmentId(), p.getMethod(), Format.money(p.getAmount()), Format.dateTime(p.getDateTime())}));
        JButton viewAll = UI.linkButton("All reports");
        viewAll.addActionListener(e -> frame.switchPanel(new ManagerReportsPanel(frame, manager)));

        String first = manager.getName() == null ? "there" : manager.getName().split(" ")[0];
        JPanel content = UI.stack(22,
                UI.hero("Hello, " + first + ".", "Here's how SmartShip is doing today.", refresh, reports),
                UI.cardsRow(
                        UI.statTile("Shipments", new JLabel(String.valueOf(all.size())), inProgress + " in progress", null),
                        UI.statTile("Revenue", new JLabel(Format.money(revenue)), paid.size() + " payments", Theme.SUCCESS),
                        UI.statTile("Drivers on duty", new JLabel(onDuty + " / " + drivers.size()), "Available for dispatch", null),
                        UI.statTile("Open tickets", new JLabel(String.valueOf(openTickets)), "Waiting for a reply", openTickets > 0 ? Theme.WARNING : null)),
                UI.cardsRow(
                        UI.actionCard("chart", "Operations", "Every stage and driver load",
                                () -> frame.switchPanel(new ManagerOverviewPanel(frame, manager))),
                        UI.actionCard("truck", "Drivers & vehicles", "Add drivers, set capacity",
                                () -> frame.switchPanel(new ManagerDriversPanel(frame, manager))),
                        UI.actionCard("users", "Users & accounts", "Clerks and customers",
                                () -> frame.switchPanel(new ManagerUsersPanel(frame, manager)))),
                UI.tablePreview("Latest payments", viewAll,
                        UI.table(m, "doc|No payments yet|Payments will appear here as customers pay.")));

        add(UI.scrollingPage(new JPanel(), content));
    }
}
