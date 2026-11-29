package view.panel;

import controller.PaymentController;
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
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * CustomerViewShipmentsPanel  ("My packages")
 * --------------------------
 * Every shipment the customer has made, with status tabs, live search,
 * date filters and an invoice link per row. Clicking a row opens the
 * package details (journey stepper, details, cancel / pay).
 */
public class CustomerViewShipmentsPanel extends JPanel {

    private static final String[] TABS = {"All", "Awaiting payment", "On the way", "Delivered", "Cancelled"};
    private static final String[] TAB_ICONS = {"box", "doc", "truck", "checkCircle", "x"};
    static final String[] DATES = {"Today", "7 Days", "This Month", "All Time"};

    private final SmartShipMainFrame frame;
    private final Customer customer;

    private final DefaultTableModel model = UI.modelWithButton(5,
            "Package", "Tracking number", "Weight", "Status", "Shipping (JMD)", "Invoice");
    private final JTable table = UI.table(model, "box|No packages found|Try another filter, or create a new shipment.");
    private final List<Shipment> rows = new ArrayList<>();
    private final Map<Integer, Payment> invoices = new HashMap<>();
    private final UI.Chips tabs;
    private final UI.Chips dates;
    private final JTextField search = UI.searchField("Find a package");
    private final JLabel count = UI.muted(" ");

    public CustomerViewShipmentsPanel(SmartShipMainFrame frame, Customer customer) {
        this.frame = frame;
        this.customer = customer;
        setLayout(new BorderLayout());

        JButton create = UI.primaryButton("Create shipment", "plus");
        create.addActionListener(e -> frame.switchPanel(new CustomerCreateShipmentPanel(frame, customer)));

        tabs = UI.filterTabs(TABS, TAB_ICONS, s -> filter());
        dates = UI.chips(DATES, s -> filter());
        dates.setSelected("All Time");
        UI.onChange(search, this::filter);

        // status tabs card
        JPanel tabCard = UI.card(new BorderLayout());
        tabCard.setBorder(new EmptyBorder(4, 14, 0, 14));
        tabCard.add(tabs, BorderLayout.WEST);

        // list card
        JPanel listHead = new JPanel(new GridLayout(2, 1, 0, 4));
        listHead.setOpaque(false);
        listHead.add(UI.title("Shipment list"));
        JLabel hint = UI.muted("Search by tracking number, recipient or address.");
        hint.setFont(Theme.regular(14));
        listHead.add(hint);

        JPanel searchRow = new JPanel(new BorderLayout());
        searchRow.setOpaque(false);
        search.setPreferredSize(new Dimension(520, FlatComboBoxUI.HEIGHT));
        searchRow.add(search, BorderLayout.WEST);

        JPanel dateRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        dateRow.setOpaque(false);
        JLabel added = UI.label("Added   ");
        dateRow.add(added);
        dateRow.add(dates);

        JPanel controls = new JPanel();
        controls.setOpaque(false);
        controls.setLayout(new BoxLayout(controls, BoxLayout.Y_AXIS));
        for (JComponent c : new JComponent[]{listHead, searchRow, dateRow}) {
            c.setAlignmentX(LEFT_ALIGNMENT);
            controls.add(c);
            controls.add(Box.createVerticalStrut(16));
        }

        new ButtonColumn(table, 5, this::viewInvoice);
        int[] widths = {250, 150, 80, 130, 150, 150};
        for (int i = 0; i < widths.length; i++) table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        table.addMouseListener(new java.awt.event.MouseAdapter() {
            @Override public void mouseClicked(java.awt.event.MouseEvent e) {
                int col = table.columnAtPoint(e.getPoint());
                if (col == 5 || table.getSelectedRow() < 0) return;
                showDetails(CustomerViewShipmentsPanel.this, frame, rows.get(UI.selectedModelRow(table)), () -> load());
            }
        });
        table.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(Theme.CARD);

        JPanel listCard = UI.card(new BorderLayout(0, 4));
        listCard.add(controls, BorderLayout.NORTH);
        listCard.add(sp, BorderLayout.CENTER);
        listCard.add(count, BorderLayout.SOUTH);
        count.setHorizontalAlignment(SwingConstants.CENTER);
        count.setBorder(new EmptyBorder(10, 0, 0, 0));

        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);
        content.add(tabCard, BorderLayout.NORTH);
        content.add(listCard, BorderLayout.CENTER);

        add(UI.page(UI.header("My packages", "Follow each shipment from booking to delivery.", create), content));
        load();
    }

    private List<Shipment> all = new ArrayList<>();

    private void load() {
        all = frame.getShipmentController().getShipmentsByCustomer(customer);
        invoices.clear();
        for (Payment p : frame.getPaymentController().getPaymentsFor(customer)) {
            if (Payment.VOID.equals(p.getStatus())) continue;
            try { invoices.putIfAbsent(Integer.parseInt(p.getShipmentId().trim()), p); } catch (NumberFormatException ignored) {}
        }
        filter();
    }

    /** True if the date falls in "Today", "7 Days", "This Month" or "All Time". */
    static boolean inDateRange(LocalDateTime t, String range) {
        if ("All Time".equals(range) || range == null) return true;
        if (t == null) return false;
        LocalDate d = t.toLocalDate(), today = LocalDate.now();
        return switch (range) {
            case "Today" -> d.equals(today);
            case "7 Days" -> !d.isBefore(today.minusDays(6));
            case "This Month" -> d.getYear() == today.getYear() && d.getMonth() == today.getMonth();
            default -> true;
        };
    }

    private boolean matchesTab(Shipment s) {
        String st = s.getStatus();
        return switch (tabs.getSelected()) {
            case "Awaiting payment" -> ShipmentStatus.PROCESSED.equals(st);
            case "On the way" -> !ShipmentStatus.isFinished(st) && !ShipmentStatus.PROCESSED.equals(st);
            case "Delivered" -> ShipmentStatus.DELIVERED.equals(st);
            case "Cancelled" -> ShipmentStatus.CANCELLED.equals(st);
            default -> true;
        };
    }

    private void filter() {
        model.setRowCount(0);
        rows.clear();
        String q = search.getText().trim().toLowerCase();
        for (Shipment s : all) {
            if (!matchesTab(s) || !inDateRange(s.getCreatedDate(), dates.getSelected())) continue;
            String hay = (s.getTrackingNumber() + " " + s.getRecipientName() + " " + s.getRecipientAddress()).toLowerCase();
            if (!q.isEmpty() && !hay.contains(q)) continue;
            rows.add(s);
            Payment inv = invoices.get(s.getShipmentId());
            double price = inv != null ? inv.getAmount() : PaymentController.quote(s);
            model.addRow(new Object[]{
                    new UI.Cell("box", "To " + s.getRecipientName(), "#" + s.getShipmentId() + " · " + s.getType() + " · " + s.getZone()),
                    s.getTrackingNumber(),
                    String.format("%.2f kg", s.getWeight()),
                    s.getStatus(),
                    (inv == null ? "est. " : "") + "JMD " + String.format("%,.2f", price),
                    inv == null ? "Not issued" : "View invoice"});
        }
        count.setText("Showing " + rows.size() + " of " + all.size() + " package" + (all.size() == 1 ? "" : "s"));
    }

    private void viewInvoice(int row) {
        Shipment s = rows.get(row);
        if (!invoices.containsKey(s.getShipmentId())) return;
        DocumentViewer.show(this, "Invoice – " + s.getTrackingNumber(), frame.getPaymentController().getInvoiceText(s),
                "Invoice_" + s.getTrackingNumber() + ".txt");
    }

    // =====================================================================
    // Package details pop-up (also used by the Overview page)
    // =====================================================================

    static String row(String k, String v) {
        return "<tr><td style='color:" + Theme.hex(Theme.TEXT_MUTED) + ";padding-right:18px'>" + k + "</td><td><b>" + Format.orDash(v) + "</b></td></tr>";
    }

    /** Shows the package journey and details. afterChange runs if the shipment was cancelled. */
    public static void showDetails(Component parent, SmartShipMainFrame frame, Shipment s, Runnable afterChange) {
        Window owner = SwingUtilities.getWindowAncestor(parent);
        JDialog d = new JDialog(owner, "Package " + s.getTrackingNumber(), Dialog.ModalityType.APPLICATION_MODAL);

        JPanel root = new JPanel(new BorderLayout(0, 18));
        root.setBackground(Theme.CARD);
        root.setBorder(new EmptyBorder(24, 28, 20, 28));

        JPanel head = new JPanel(new BorderLayout(14, 0));
        head.setOpaque(false);
        head.add(UI.iconTile("box", 48, true), BorderLayout.WEST);
        JPanel ht = new JPanel(new GridLayout(2, 1, 0, 2));
        ht.setOpaque(false);
        JLabel t = new JLabel("To " + s.getRecipientName());
        t.setFont(Theme.bold(20));
        t.setForeground(Theme.TEXT);
        ht.add(t);
        ht.add(UI.muted(s.getTrackingNumber() + "  ·  " + s.getStatus()));
        head.add(ht, BorderLayout.CENTER);

        StatusTimeline tl = new StatusTimeline();
        tl.setStatus(s.getStatus());
        tl.setPreferredSize(new Dimension(820, 96));

        JLabel note = new JLabel(CustomerDashboardPanel.statusNote(s));
        note.setFont(Theme.regular(14));
        note.setForeground(Theme.TEXT_MUTED);

        JLabel info = new JLabel("<html><table cellpadding='4'>"
                + row("Tracking #", s.getTrackingNumber())
                + row("From", s.getSenderAddress())
                + row("To", s.getRecipientName() + ", " + s.getRecipientAddress() + " (" + s.getRecipientPhone() + ")")
                + row("Package", String.format("%.2f kg, %.0f × %.0f × %.0f cm", s.getWeight(), s.getLength(), s.getWidth(), s.getHeight()))
                + row("Service / zone", s.getType() + " / " + s.getZone() + String.format(" (%.1f km)", s.getDistance()))
                + row("Driver", s.hasDriver() ? s.getAssignedDriver() : "Not assigned yet")
                + row("Paid", s.getAmountPaid() > 0 ? Format.money(s.getAmountPaid()) + " on " + Format.dateTime(s.getPaymentDate()) : "Not yet")
                + row("Booked", Format.dateTime(s.getCreatedDate()))
                + "</table></html>");
        info.setFont(Theme.regular(14));
        info.setForeground(Theme.TEXT);
        UI.RoundedPanel infoBox = new UI.RoundedPanel(14, Theme.ROW_ALT, null);
        infoBox.setLayout(new BorderLayout());
        infoBox.setBorder(new EmptyBorder(12, 14, 12, 14));
        infoBox.add(info);

        JPanel middle = new JPanel(new BorderLayout(0, 14));
        middle.setOpaque(false);
        middle.add(tl, BorderLayout.NORTH);
        middle.add(note, BorderLayout.CENTER);
        middle.add(infoBox, BorderLayout.SOUTH);

        Payment inv = frame.getPaymentController().getInvoice(s);
        JButton invoiceBtn = UI.secondaryButton("View invoice", "doc");
        invoiceBtn.setEnabled(inv != null);
        invoiceBtn.addActionListener(e -> DocumentViewer.show(d, "Invoice – " + s.getTrackingNumber(),
                frame.getPaymentController().getInvoiceText(s), "Invoice_" + s.getTrackingNumber() + ".txt"));
        JButton pay = UI.primaryButton("Pay invoice", "card");
        pay.setVisible(inv != null && inv.isUnpaid() && frame.getCurrentUser() instanceof Customer);
        pay.addActionListener(e -> {
            d.dispose();
            frame.switchPanel(new CustomerInvoicePanel(frame, (Customer) frame.getCurrentUser()));
        });
        JButton cancel = UI.dangerButton("Cancel shipment");
        cancel.setVisible(ShipmentStatus.canCancel(s.getStatus()));
        cancel.addActionListener(e -> {
            if (!UI.confirm(d, "Cancel shipment " + s.getTrackingNumber() + "?\nAny unpaid invoice will be voided.")) return;
            String err = frame.getShipmentController().cancel(s);
            if (err != null) { UI.warn(d, err); return; }
            d.dispose();
            if (afterChange != null) afterChange.run();
        });
        JButton close = UI.secondaryButton("Close");
        close.addActionListener(e -> d.dispose());

        JPanel buttons = new JPanel(new BorderLayout());
        buttons.setOpaque(false);
        buttons.add(UI.row(cancel), BorderLayout.WEST);
        buttons.add(UI.rowRight(invoiceBtn, pay, close), BorderLayout.EAST);

        root.add(head, BorderLayout.NORTH);
        root.add(middle, BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        d.setContentPane(root);
        d.pack();
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
    }
}
