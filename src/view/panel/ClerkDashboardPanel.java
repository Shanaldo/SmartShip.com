package view.panel;

import model.Clerk;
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
import java.util.Map;

/**
 * ClerkDashboardPanel  ("Overview")
 * -------------------
 * The clerk's home page: what needs doing today – packages to process,
 * invoices to collect, shipments to dispatch and tickets to answer.
 */
public class ClerkDashboardPanel extends JPanel {

    public ClerkDashboardPanel(SmartShipMainFrame frame, Clerk clerk) {
        setLayout(new BorderLayout());

        List<Shipment> all = frame.getShipmentController().getAllShipments();
        Map<String, Integer> counts = frame.getShipmentController().countByStatus(all);
        int toProcess = counts.get(ShipmentStatus.PENDING) + counts.get(ShipmentStatus.RECEIVED) + counts.get(ShipmentStatus.PROCESSING);
        List<Payment> unpaid = frame.getPaymentController().getUnpaidInvoices();
        double unpaidTotal = unpaid.stream().mapToDouble(Payment::getAmount).sum();
        int openTickets = frame.getSupportController().countOpen();

        JButton refresh = UI.secondaryButton("Refresh", "refresh");
        JButton process = UI.primaryButton("Process shipments", "warehouse");
        refresh.addActionListener(e -> frame.switchPanel(new ClerkDashboardPanel(frame, clerk)));
        process.addActionListener(e -> frame.switchPanel(new ClerkManageShipmentPanel(frame, clerk)));

        String first = clerk.getName() == null ? "there" : clerk.getName().split(" ")[0];

        // work queue: everything that still needs the warehouse
        DefaultTableModel m = UI.model("Package", "Customer", "Status", "Booked");
        all.stream().filter(s -> ShipmentStatus.nextWarehouseStep(s.getStatus()) != null).limit(6).forEach(s ->
                m.addRow(new Object[]{new UI.Cell("box", s.getTrackingNumber(), s.getType() + " · " + s.getZone()),
                        s.getCustomerName(), s.getStatus(), Format.date(s.getCreatedDate())}));
        JButton viewAll = UI.linkButton("View all");
        viewAll.addActionListener(e -> frame.switchPanel(new ClerkManageShipmentPanel(frame, clerk)));

        JPanel content = UI.stack(22,
                UI.hero("Hello, " + first + ".", "Here's what needs doing at the branch today.", refresh, process),
                UI.cardsRow(
                        UI.statTile("To process", new JLabel(String.valueOf(toProcess)), "Waiting in the warehouse", null),
                        UI.statTile("Unpaid invoices", new JLabel(String.valueOf(unpaid.size())), Format.money(unpaidTotal) + " outstanding", null),
                        UI.statTile("Ready to dispatch", new JLabel(String.valueOf(counts.get(ShipmentStatus.PAID))), "Paid, waiting for a driver", null),
                        UI.statTile("Open tickets", new JLabel(String.valueOf(openTickets)), "Customers waiting for help", openTickets > 0 ? Theme.WARNING : null)),
                UI.cardsRow(
                        UI.actionCard("card", "Take a payment", "Cash, card or store credit",
                                () -> frame.switchPanel(new ClerkManagePaymentPanel(frame, clerk))),
                        UI.actionCard("truck", "Dispatch shipments", "Assign paid packages",
                                () -> frame.switchPanel(new ClerkTrackShipmentPanel(frame, clerk))),
                        UI.actionCard("users", "Find a customer", "Accounts and pre-alerts",
                                () -> frame.switchPanel(new ClerkCustomersPanel(frame, clerk)))),
                UI.tablePreview("Waiting in the warehouse", viewAll,
                        UI.table(m, "checkCircle|All caught up|There are no packages waiting to be processed.")));

        add(UI.scrollingPage(new JPanel(), content));
    }
}
