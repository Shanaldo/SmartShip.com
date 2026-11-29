package view.panel;

import controller.PaymentController;
import controller.ShipmentController;
import model.Customer;
import model.Shipment;
import util.Format;
import view.SmartShipMainFrame;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;

/**
 * CustomerCreateShipmentPanel
 * ---------------------------
 * Form for a new shipment, with a live price quote on the right that updates
 * as the customer types (using the same PaymentController.quote(...) that the
 * invoice uses, so the price shown here is the price they'll be charged).
 */
public class CustomerCreateShipmentPanel extends JPanel {

    private final SmartShipMainFrame frame;
    private final Customer customer;

    private final JTextField senderName = UI.field(null);
    private final JTextField senderPhone = UI.field("876-555-1234");
    private final JTextField senderAddress = UI.field(null);
    private final JTextField recipientName = UI.field("e.g. Jane Doe");
    private final JTextField recipientPhone = UI.field("876-555-1234");
    private final JTextField recipientAddress = UI.field("Street, town, parish");
    private final JTextField weight = UI.field("kg");
    private final JTextField length = UI.field("L");
    private final JTextField width = UI.field("W");
    private final JTextField height = UI.field("H");
    private final JComboBox<String> type = UI.combo(ShipmentController.TYPES);
    private final JComboBox<String> zone = UI.combo(ShipmentController.ZONES);

    private double distanceKm;   // generated once per zone choice, so the quote doesn't jump around

    private final JLabel qBillable = quoteValue(), qDistance = quoteValue(), qType = quoteValue(), qTotal = new JLabel("—");

    public CustomerCreateShipmentPanel(SmartShipMainFrame frame, Customer customer) {
        this.frame = frame;
        this.customer = customer;
        setLayout(new BorderLayout());


        JPanel content = new JPanel(new BorderLayout(18, 0));
        content.setOpaque(false);
        content.add(buildForm(), BorderLayout.CENTER);
        content.add(buildQuoteCard(), BorderLayout.EAST);

        add(UI.page(UI.header("Create Shipment", "Fill in the details – your price updates as you type."), content));

        prefill();
        wireLiveQuote();
        zone.setSelectedIndex(0);
        regenerateDistance();
    }

    // ---------------- Form ----------------
    private JComponent buildForm() {
        CustomerSignupPanel.limit(weight, "\\d{0,3}(\\.\\d{0,2})?");
        for (JTextField f : new JTextField[]{length, width, height}) {
            CustomerSignupPanel.limit(f, "\\d{0,3}");
            f.setColumns(4);
        }
        CustomerSignupPanel.limit(senderPhone, "[\\d-]{0,12}");
        CustomerSignupPanel.limit(recipientPhone, "[\\d-]{0,12}");

        JPanel dims = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        dims.setOpaque(false);
        for (JTextField f : new JTextField[]{length, width, height}) f.setPreferredSize(new Dimension(90, view.util.FlatComboBoxUI.HEIGHT));
        dims.add(length); dims.add(centered("×")); dims.add(width); dims.add(centered("×")); dims.add(height);
        dims.add(UI.muted("  cm"));

        UI.Form f = new UI.Form();
        f.addWide(section("Sender"));
        f.add("Name", senderName).add("Phone", senderPhone).add("Pickup address", senderAddress);
        f.addWide(section("Recipient"));
        f.add("Name", recipientName).add("Phone", recipientPhone).add("Delivery address", recipientAddress);
        f.addWide(section("Package"));
        f.add("Weight (kg)", weight).add("Size in cm (L × W × H)", dims).add("Service type", type).add("Destination zone", zone);

        JPanel card = UI.card(new BorderLayout());
        card.add(f.panel(), BorderLayout.NORTH);
        JScrollPane sp = new JScrollPane(card);
        sp.setBorder(null);
        sp.setOpaque(false);
        sp.getViewport().setOpaque(false);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        SwingUtilities.invokeLater(() -> sp.getViewport().setViewPosition(new Point(0, 0)));   // always open at the top
        return sp;
    }

    private JComponent buildQuoteCard() {
        JPanel card = UI.card(new BorderLayout(0, 12));
        card.setPreferredSize(new Dimension(310, 0));

        JPanel rows = new JPanel(new GridLayout(0, 1, 0, 8));
        rows.setOpaque(false);
        rows.add(UI.title("Your quote"));
        rows.add(quoteRow("Billable weight", qBillable));
        rows.add(quoteRow("Estimated distance", qDistance));
        rows.add(quoteRow("Service", qType));

        JPanel totalBox = new UI.RoundedPanel(12, Theme.PRIMARY_LIGHT, null);
        totalBox.setLayout(new BorderLayout());
        totalBox.setBorder(new EmptyBorder(14, 16, 14, 16));
        totalBox.add(UI.muted("<html>ESTIMATED TOTAL<br>includes 10% fuel surcharge</html>"), BorderLayout.NORTH);
        qTotal.setFont(Theme.bold(28));
        qTotal.setForeground(Theme.PRIMARY_DARK);
        totalBox.add(qTotal, BorderLayout.CENTER);

        JLabel note = UI.muted("<html>Billable weight is the larger of the real weight and the size-based "
                + "weight (L×W×H ÷ 5000). You'll be invoiced once the package is processed at our warehouse.</html>");

        JButton create = UI.primaryButton("Create shipment");
        JButton reset = UI.secondaryButton("Clear form");
        create.addActionListener(e -> handleCreate());
        reset.addActionListener(e -> clearPackage());

        JPanel buttons = new JPanel(new GridLayout(2, 1, 0, 8));
        buttons.setOpaque(false);
        buttons.add(create);
        buttons.add(reset);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);
        center.add(totalBox, BorderLayout.NORTH);
        center.add(note, BorderLayout.CENTER);

        card.add(rows, BorderLayout.NORTH);
        card.add(center, BorderLayout.CENTER);
        card.add(buttons, BorderLayout.SOUTH);
        return card;
    }

    private static JLabel section(String text) {
        JLabel l = new JLabel(text.toUpperCase());
        l.setFont(Theme.bold(12));
        l.setForeground(Theme.PRIMARY);
        l.setBorder(new EmptyBorder(10, 0, 2, 0));
        return l;
    }

    private static JLabel centered(String s) {
        JLabel l = new JLabel(s, SwingConstants.CENTER);
        l.setForeground(Theme.TEXT_MUTED);
        return l;
    }

    private static JLabel quoteValue() {
        JLabel l = new JLabel("—");
        l.setFont(Theme.bold(13));
        l.setForeground(Theme.TEXT);
        return l;
    }

    private static JPanel quoteRow(String name, JLabel value) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(UI.label(name), BorderLayout.WEST);
        p.add(value, BorderLayout.EAST);
        return p;
    }

    private void prefill() {
        senderName.setText(customer.getUsername());
        senderPhone.setText(customer.getPhone());
        senderAddress.setText(customer.getAddressDisplay());
    }

    // ---------------- Live quote ----------------
    private void wireLiveQuote() {
        DocumentListener dl = new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { updateQuote(); }
            public void removeUpdate(DocumentEvent e) { updateQuote(); }
            public void changedUpdate(DocumentEvent e) { updateQuote(); }
        };
        for (JTextField f : new JTextField[]{weight, length, width, height}) f.getDocument().addDocumentListener(dl);
        type.addActionListener(e -> updateQuote());
        zone.addActionListener(e -> regenerateDistance());
    }

    private void regenerateDistance() {
        distanceKm = frame.getShipmentController().distanceForZone((String) zone.getSelectedItem());
        updateQuote();
    }

    private Shipment readPackage() {
        Shipment s = new Shipment();
        s.setWeight(num(weight));
        s.setLength(num(length));
        s.setWidth(num(width));
        s.setHeight(num(height));
        s.setType((String) type.getSelectedItem());
        s.setZone((String) zone.getSelectedItem());
        s.setDistance(Math.round(distanceKm * 10) / 10.0);
        return s;
    }

    private void updateQuote() {
        Shipment s = readPackage();
        double billable = Math.max(s.getWeight(), PaymentController.volumetricKg(s.getLength(), s.getWidth(), s.getHeight()));
        qBillable.setText(String.format("%.2f kg", billable));
        qDistance.setText(String.format("%.1f km (%s)", s.getDistance(), s.getZone()));
        qType.setText(s.getType());
        qTotal.setText(s.getWeight() > 0 ? Format.money(PaymentController.quote(s)) : "—");
    }

    private static double num(JTextField f) {
        try { return Double.parseDouble(f.getText().trim()); } catch (Exception e) { return 0; }
    }

    // ---------------- Create ----------------
    private void handleCreate() {
        Shipment s = readPackage();
        s.setCustomer(customer);
        s.setSenderName(senderName.getText().trim());
        s.setSenderPhone(senderPhone.getText().trim());
        s.setSenderAddress(senderAddress.getText().trim());
        s.setRecipientName(recipientName.getText().trim());
        s.setRecipientPhone(recipientPhone.getText().trim());
        s.setRecipientAddress(recipientAddress.getText().trim());

        if (!UI.confirm(this, "Create this shipment?\nEstimated price: " + Format.money(PaymentController.quote(s)))) return;

        String error = frame.getShipmentController().createShipment(s);
        if (error != null) {
            UI.warn(this, error);
            return;
        }
        UI.info(this, "Shipment created!\n\nTracking number: " + s.getTrackingNumber()
                + "\nBring your package to any SmartShip branch. You'll receive an invoice once it is processed.");
        frame.switchPanel(new CustomerViewShipmentsPanel(frame, customer));
    }

    private void clearPackage() {
        for (JTextField f : new JTextField[]{recipientName, recipientPhone, recipientAddress, weight, length, width, height}) {
            f.setText("");
        }
        type.setSelectedIndex(0);
        zone.setSelectedIndex(0);
        prefill();
    }
}
