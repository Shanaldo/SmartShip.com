package view.panel;

import model.Customer;
import model.Payment;
import model.Shipment;
import model.ShipmentStatus;
import util.Format;
import view.SmartShipMainFrame;
import view.util.*;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

/**
 * CustomerDashboardPanel  ("Overview")
 * ----------------------
 * The customer's home page:
 *   - greeting banner with Refresh / Create shipment
 *   - four counters (awaiting payment, on the way, delivered, total)
 *   - three quick actions
 *   - "Follow a recent shipment" with the journey stepper
 *   - recent packages, outstanding invoices, store credit and help
 */
public class CustomerDashboardPanel extends JPanel {

    private final SmartShipMainFrame frame;
    private final Customer customer;

    public CustomerDashboardPanel(SmartShipMainFrame frame, Customer customer) {
        this.frame = frame;
        this.customer = customer;
        setLayout(new BorderLayout());
        putClientProperty("pageTitle", "Overview");

        Customer c = frame.getCustomerController().refresh(customer);   // latest credit balance
        List<Shipment> shipments = frame.getShipmentController().getShipmentsByCustomer(c);
        List<Payment> unpaid = frame.getPaymentController().getPaymentsFor(c).stream().filter(Payment::isUnpaid).toList();
        double owed = unpaid.stream().mapToDouble(Payment::getAmount).sum();

        long awaitingPayment = shipments.stream().filter(s -> ShipmentStatus.PROCESSED.equals(s.getStatus())).count();
        long onTheWay = shipments.stream().filter(s -> !ShipmentStatus.isFinished(s.getStatus())
                && !ShipmentStatus.PROCESSED.equals(s.getStatus())).count();
        long delivered = shipments.stream().filter(s -> ShipmentStatus.DELIVERED.equals(s.getStatus())).count();

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        content.add(hero(c));
        content.add(Box.createVerticalStrut(22));
        content.add(grid(4,
                UI.statTile("Awaiting payment", new JLabel(String.valueOf(awaitingPayment)), null, null),
                UI.statTile("On the way", new JLabel(String.valueOf(onTheWay)), null, null),
                UI.statTile("Delivered", new JLabel(String.valueOf(delivered)), null, null),
                UI.statTile("Total packages", new JLabel(String.valueOf(shipments.size())), null, null)));
        content.add(Box.createVerticalStrut(22));
        content.add(grid(3,
                UI.actionCard("search", "Track a package", "Find your latest shipment",
                        () -> frame.switchPanel(new CustomerViewShipmentsPanel(frame, customer))),
                UI.actionCard("doc", "Review your invoices", "Charges and balances",
                        () -> frame.switchPanel(new CustomerInvoicePanel(frame, customer))),
                UI.actionCard("wallet", "Top up store credit", "Pay invoices in one click",
                        () -> frame.switchPanel(new CustomerCreditPanel(frame, customer)))));
        content.add(Box.createVerticalStrut(22));

        // two columns: main (left) and side cards (right)
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(followCard(shipments));
        left.add(Box.createVerticalStrut(22));
        left.add(recentPackages(shipments));

        JPanel right = new JPanel();
        right.setOpaque(false);
        right.setLayout(new BoxLayout(right, BoxLayout.Y_AXIS));
        right.add(invoicesCard(owed, unpaid.size()));
        right.add(Box.createVerticalStrut(22));
        right.add(creditCard(c));
        right.add(Box.createVerticalStrut(22));
        right.add(helpCard());

        JPanel columns = new JPanel(new BorderLayout(22, 0));
        columns.setOpaque(false);
        columns.add(left, BorderLayout.CENTER);
        JPanel rightWrap = new JPanel(new BorderLayout());
        rightWrap.setOpaque(false);
        rightWrap.setPreferredSize(new Dimension(360, 10));
        rightWrap.add(right, BorderLayout.NORTH);
        columns.add(rightWrap, BorderLayout.EAST);
        columns.setAlignmentX(LEFT_ALIGNMENT);
        content.add(columns);

        add(UI.scrollingPage(new JPanel() {{ setOpaque(false); putClientProperty("pageTitle", "Overview"); }}, content));
    }

    private static JPanel grid(int cols, JComponent... items) {
        JPanel p = new JPanel(new GridLayout(1, cols, 20, 0));
        p.setOpaque(false);
        p.setAlignmentX(LEFT_ALIGNMENT);
        for (JComponent c : items) p.add(c);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }

    // ---------------- Greeting ----------------
    private JComponent hero(Customer c) {
        UI.RoundedPanel hero = new UI.RoundedPanel(20, Theme.HERO, null);
        hero.setLayout(new BorderLayout());
        hero.setBorder(new EmptyBorder(28, 30, 28, 30));
        hero.setAlignmentX(LEFT_ALIGNMENT);

        String first = c.getUsername().contains(" ") ? c.getUsername().substring(0, c.getUsername().indexOf(' ')) : c.getUsername();
        JPanel text = new JPanel(new GridLayout(2, 1, 0, 6));
        text.setOpaque(false);
        JLabel hello = new JLabel("Hello, " + first + ".");
        hello.setFont(Theme.bold(28));
        hello.setForeground(Theme.TEXT);
        JLabel sub = new JLabel("Here's where your packages stand. Let's get them home.");
        sub.setFont(Theme.regular(15));
        sub.setForeground(Theme.TEXT_MUTED);
        text.add(hello);
        text.add(sub);
        hero.add(text, BorderLayout.CENTER);

        JButton refresh = UI.secondaryButton("Refresh", "refresh");
        JButton create = UI.primaryButton("Create shipment", "plus");
        refresh.addActionListener(e -> frame.switchPanel(new CustomerDashboardPanel(frame, customer)));
        create.addActionListener(e -> frame.switchPanel(new CustomerCreateShipmentPanel(frame, customer)));
        JPanel btns = new JPanel(new GridBagLayout());
        btns.setOpaque(false);
        btns.add(UI.row(refresh, create));
        hero.add(btns, BorderLayout.EAST);
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, hero.getPreferredSize().height));
        return hero;
    }

    // ---------------- Follow a shipment ----------------
    private JComponent followCard(List<Shipment> shipments) {
        JPanel card = UI.card(new BorderLayout(0, 18));
        card.setBorder(new EmptyBorder(24, 28, 24, 28));
        card.setAlignmentX(LEFT_ALIGNMENT);

        if (shipments.isEmpty()) {
            JComponent empty = UI.emptyState("box", "No shipments yet", "Create your first shipment to follow it here.");
            empty.setPreferredSize(new Dimension(10, 200));
            card.add(empty);
            return card;
        }

        JLabel caption = UI.muted("Follow a recent shipment");
        caption.setFont(Theme.regular(14));
        JLabel name = new JLabel();
        name.setFont(Theme.bold(20));
        name.setForeground(Theme.TEXT);
        JPanel titleBox = new JPanel(new GridLayout(2, 1, 0, 6));
        titleBox.setOpaque(false);
        titleBox.add(caption);
        titleBox.add(name);

        JComboBox<String> picker = UI.combo(shipments.stream().limit(10).map(Shipment::getTrackingNumber).toArray(String[]::new));
        picker.setPreferredSize(new Dimension(260, 40));
        JPanel pickWrap = new JPanel(new BorderLayout(0, 4));
        pickWrap.setOpaque(false);
        pickWrap.add(UI.muted("Tracking reference"), BorderLayout.NORTH);
        pickWrap.add(picker, BorderLayout.CENTER);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(titleBox, BorderLayout.WEST);
        top.add(pickWrap, BorderLayout.EAST);

        JLabel stageCaption = new JLabel("SHIPMENT PROGRESS");
        stageCaption.setFont(Theme.bold(12));
        stageCaption.setForeground(Theme.TEXT_MUTED);
        JLabel stage = new JLabel();
        stage.setFont(Theme.bold(22));
        stage.setForeground(Theme.TEXT);
        JPanel stageBox = new JPanel(new GridLayout(2, 1, 0, 4));
        stageBox.setOpaque(false);
        stageBox.add(stageCaption);
        stageBox.add(stage);

        StatusTimeline timeline = new StatusTimeline();
        JLabel note = UI.muted(" ");
        note.setFont(Theme.regular(14));
        JButton details = UI.linkButton("View package details  →");
        JPanel footer = new JPanel(new BorderLayout());
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER), new EmptyBorder(14, 0, 0, 0)));
        footer.add(note, BorderLayout.NORTH);
        footer.add(details, BorderLayout.WEST);

        JPanel middle = new JPanel(new BorderLayout(0, 14));
        middle.setOpaque(false);
        middle.add(stageBox, BorderLayout.NORTH);
        middle.add(timeline, BorderLayout.CENTER);

        Runnable show = () -> {
            Shipment s = shipments.get(Math.max(0, picker.getSelectedIndex()));
            name.setText("To " + s.getRecipientName());
            stage.setText(s.getStatus());
            timeline.setStatus(s.getStatus());
            note.setText(statusNote(s));
        };
        picker.addActionListener(e -> show.run());
        details.addActionListener(e -> CustomerViewShipmentsPanel.showDetails(this, frame,
                shipments.get(Math.max(0, picker.getSelectedIndex())), null));
        show.run();

        card.add(top, BorderLayout.NORTH);
        card.add(middle, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);
        return card;
    }

    /** One friendly sentence for each stage. */
    static String statusNote(Shipment s) {
        return switch (s.getStatus()) {
            case ShipmentStatus.PENDING    -> "Booked – bring the package to any SmartShip branch.";
            case ShipmentStatus.RECEIVED   -> "We have your package at our warehouse.";
            case ShipmentStatus.PROCESSING -> "Your package is being weighed and processed.";
            case ShipmentStatus.PROCESSED  -> "Your invoice is ready – pay online to send it on its way.";
            case ShipmentStatus.PAID       -> "Paid – a driver will be assigned shortly.";
            case ShipmentStatus.READY_FOR_PICKUP -> "Assigned to " + s.getAssignedDriver() + " and waiting for pickup.";
            case ShipmentStatus.IN_TRANSIT -> "Out for delivery with " + s.getAssignedDriver() + ".";
            case ShipmentStatus.DELIVERED  -> "This package has been delivered.";
            case ShipmentStatus.CANCELLED  -> "This shipment was cancelled.";
            default -> "";
        };
    }

    // ---------------- Recent packages ----------------
    private JComponent recentPackages(List<Shipment> shipments) {
        JPanel card = UI.card(new BorderLayout(0, 12));
        card.setAlignmentX(LEFT_ALIGNMENT);
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(UI.title("Recent packages"), BorderLayout.WEST);
        JButton all = UI.linkButton("View all");
        all.addActionListener(e -> frame.switchPanel(new CustomerViewShipmentsPanel(frame, customer)));
        head.add(all, BorderLayout.EAST);
        card.add(head, BorderLayout.NORTH);

        DefaultTableModel m = UI.model("Package", "Status", "Added");
        for (Shipment s : shipments.stream().limit(5).toList()) {
            m.addRow(new Object[]{new UI.Cell("box", s.getTrackingNumber(), "To " + s.getRecipientName()),
                    s.getStatus(), Format.date(s.getCreatedDate())});
        }
        JTable t = UI.table(m, "box|No packages yet|Your shipments will appear here.");
        t.setAutoCreateRowSorter(false);
        JPanel tableBox = new JPanel(new BorderLayout());
        tableBox.setOpaque(false);
        tableBox.add(t.getTableHeader(), BorderLayout.NORTH);
        tableBox.add(t, BorderLayout.CENTER);
        if (shipments.isEmpty()) t.setPreferredSize(new Dimension(10, 200));
        card.add(tableBox, BorderLayout.CENTER);
        return card;
    }

    // ---------------- Right column ----------------
    private JComponent invoicesCard(double owed, int count) {
        JPanel card = UI.card(new BorderLayout(0, 14));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(UI.title("Outstanding invoices"), BorderLayout.WEST);
        head.add(new JLabel(Icons.get("doc", 22, Theme.PRIMARY_DARK)), BorderLayout.EAST);

        JLabel amount = new JLabel("<html><span style='font-size:11pt;color:" + Theme.hex(Theme.TEXT_MUTED) + "'>JMD</span> "
                + String.format("%,.2f", owed) + "</html>");
        amount.setFont(Theme.bold(30));
        amount.setForeground(owed > 0 ? Theme.WARNING : Theme.TEXT);
        JLabel cap = UI.muted(count + " unpaid invoice" + (count == 1 ? "" : "s"));
        cap.setFont(Theme.regular(14));
        JPanel mid = new JPanel(new GridLayout(2, 1, 0, 4));
        mid.setOpaque(false);
        mid.add(amount);
        mid.add(cap);

        JButton view = UI.primaryButton(owed > 0 ? "Pay now" : "View invoices");
        view.addActionListener(e -> frame.switchPanel(new CustomerInvoicePanel(frame, customer)));

        card.add(head, BorderLayout.NORTH);
        card.add(mid, BorderLayout.CENTER);
        card.add(view, BorderLayout.SOUTH);
        return card;
    }

    private JComponent creditCard(Customer c) {
        JPanel card = UI.card(new BorderLayout(0, 12));
        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(UI.title("Store credit"), BorderLayout.WEST);
        head.add(new JLabel(Icons.get("wallet", 22, Theme.PRIMARY_DARK)), BorderLayout.EAST);
        JLabel bal = new JLabel(Format.money(c.getCreditBalance()));
        bal.setFont(Theme.bold(26));
        bal.setForeground(Theme.PRIMARY_DARK);
        JButton top = UI.secondaryButton("Top up", "plus");
        top.addActionListener(e -> frame.switchPanel(new CustomerCreditPanel(frame, customer)));
        card.add(head, BorderLayout.NORTH);
        card.add(bal, BorderLayout.CENTER);
        card.add(top, BorderLayout.SOUTH);
        return card;
    }

    private JComponent helpCard() {
        JPanel card = UI.card(new BorderLayout(0, 12));
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel icon = new JLabel(Icons.get("help", 30, Theme.PRIMARY_DARK));
        JLabel t = UI.title("Here for the next step.");
        JLabel m = new JLabel("<html>Check prices before you ship, or send our team a message with your tracking number.</html>");
        m.setFont(Theme.regular(14));
        m.setForeground(Theme.TEXT_MUTED);
        for (JComponent x : new JComponent[]{icon, t, m}) { x.setAlignmentX(LEFT_ALIGNMENT); text.add(x); text.add(Box.createVerticalStrut(8)); }

        JPanel links = new JPanel(new GridLayout(2, 1));
        links.setOpaque(false);
        links.add(linkRow("Shipping rates", () -> frame.switchPanel(new CustomerRatesPanel(frame, customer))));
        links.add(linkRow("Contact support", () -> frame.switchPanel(new CustomerSupportPanel(frame, customer))));

        card.add(text, BorderLayout.NORTH);
        card.add(links, BorderLayout.CENTER);
        return card;
    }

    private static JComponent linkRow(String text, Runnable action) {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER), new EmptyBorder(12, 0, 12, 0)));
        row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JLabel l = new JLabel(text);
        l.setFont(Theme.regular(15));
        l.setForeground(Theme.PRIMARY_DARK);
        row.add(l, BorderLayout.WEST);
        row.add(new JLabel(Icons.get("arrow", 18, Theme.PRIMARY_DARK)), BorderLayout.EAST);
        row.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) { action.run(); }
        });
        return row;
    }
}
