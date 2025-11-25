package view.panel;

import javax.swing.*;
import javax.swing.text.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import controller.*;
import model.*;
import view.SmartShipMainFrame;

public class CustomerCreateShipmentPanel extends JPanel {

    // ---------- Sizing ----------
    private static final int FIELD_W = 260, FIELD_H = 26, DIM_W = 60;
    private static final int LABEL_MIN_W = 220;

    // ---------- Colors ----------
    private static final Color BG_SOFT     = new Color(240, 245, 244);
    private static final Color PRIMARY     = new Color(14, 107, 74);
    private static final Color FIELD_BG    = Color.WHITE;
    private static final Color FIELD_BORDER= new Color(205, 212, 215);

    private final SmartShipMainFrame mainFrame;
    private final Customer customer;
    private final ShipmentController shipmentController;

    private JTextField senderNameField, senderPhoneField, senderAddressField;
    private JTextField recipientNameField, recipientPhoneField, recipientAddressField;
    private JTextField weightField, lengthField, widthField, heightField;
    private JComboBox<String> typeBox, zoneBox;

    private final List<JLabel> labelRefs = new ArrayList<>();

    public CustomerCreateShipmentPanel(SmartShipMainFrame mainFrame, Customer customer, ShipmentController shipmentController) {
        this.mainFrame = mainFrame;
        this.customer = customer;
        this.shipmentController = shipmentController;
        initUI();
        autoFillSenderInfo(); 
    }

    private void initUI() {
        setLayout(new BorderLayout());
        setBackground(BG_SOFT);

        JLabel title = new JLabel("Create New Shipment", JLabel.CENTER);
        title.setFont(new Font("Segoe UI", Font.BOLD, 28));
        title.setForeground(PRIMARY);
        title.setBorder(BorderFactory.createEmptyBorder(16, 0, 8, 0));
        add(title, BorderLayout.NORTH);

        JPanel outer = new JPanel(new GridBagLayout());
        outer.setOpaque(false);
        add(outer, BorderLayout.CENTER);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(6, 24, 16, 24));

        GridBagConstraints L = new GridBagConstraints();
        L.gridx = 0; L.anchor = GridBagConstraints.EAST; L.insets = new Insets(8, 8, 8, 4);

        GridBagConstraints R = new GridBagConstraints();
        R.gridx = 1; R.anchor = GridBagConstraints.WEST; R.insets = new Insets(8, 0, 8, 4);
        R.fill = GridBagConstraints.NONE;  R.weightx = 0;

        int y = 0;

        // Sender
        addRow(form, L, R, "Sender Name:",     senderNameField    = field(""), y++);
        addRow(form, L, R, "Sender Phone:",    senderPhoneField   = field(""), y++);
        addRow(form, L, R, "Sender Address:",  senderAddressField = field(""), y++);

        // Recipient
        addRow(form, L, R, "Recipient Name:",    recipientNameField    = field(""), y++);
        addRow(form, L, R, "Recipient Phone:",   recipientPhoneField   = field(""), y++);
        addRow(form, L, R, "Recipient Address:", recipientAddressField = field(""), y++);

        // Package
        addRow(form, L, R, "Weight (kg):", weightField = field(""), y++);

        // Dimensions
        lengthField = dimField(); widthField = dimField(); heightField = dimField();
        JPanel dims = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        dims.setOpaque(false);
        dims.add(lengthField);  dims.add(new JLabel("×"));
        dims.add(widthField);   dims.add(new JLabel("×"));
        dims.add(heightField);
        addRow(form, L, R, "Dimensions (L × W × H):", dims, y++);

        typeBox = combo(new String[]{"Standard", "Express", "Fragile"});
        addRow(form, L, R, "Shipment Type:", typeBox, y++);

        zoneBox = combo(new String[]{"Zone 1", "Zone 2", "Zone 3", "Zone 4"});
        addRow(form, L, R, "Destination Zone:", zoneBox, y++);

        // Buttons
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 6));
        JButton createBtn = new JButton("Create Shipment");
        JButton backBtn   = new JButton("Back");
        stylePrimaryButton(createBtn);
        stylePrimaryButton(backBtn);
        buttons.add(createBtn);
        buttons.add(backBtn);

        GridBagConstraints B = new GridBagConstraints();
        B.gridx = 1; B.gridy = y; B.anchor = GridBagConstraints.CENTER;
        B.insets = new Insets(12, 0, 0, 0);
        form.add(buttons, B);

        form.setPreferredSize(new Dimension(720, form.getPreferredSize().height));
        outer.add(form, new GridBagConstraints());

        equalizeLabelWidths();

        // Filters
        limitToDigitsDecimal(weightField, 2);
        limitPhoneInput(senderPhoneField);
        limitPhoneInput(recipientPhoneField);
        limitToDigitsMax(lengthField, 4);
        limitToDigitsMax(widthField, 4);
        limitToDigitsMax(heightField, 4);

        // Actions
        createBtn.addActionListener(e -> handleCreateShipment());
        backBtn.addActionListener(e -> mainFrame.switchPanel(new CustomerDashboardPanel(mainFrame, customer)));
    }

    // Autofill sender fields
    private void autoFillSenderInfo() {
        if (customer == null) return;

        senderNameField.setText(safe(customer.getUsername()));
        senderPhoneField.setText(safe(customer.getPhone()));
        senderAddressField.setText(formatAddress(customer.getAddress()));
    }

    private String formatAddress(String raw) {
        raw = safe(raw);
        if (raw.isEmpty()) return "";

        String[] p = raw.split("\\|");
        String a1 = p.length > 0 ? p[0].trim() : "";
        String a2 = p.length > 1 ? p[1].trim() : "";
        String city = p.length > 2 ? p[2].trim() : "";
        String state = p.length > 3 ? p[3].trim() : "";
        String zip = p.length > 4 ? p[4].trim() : "";
        String country = p.length > 5 ? p[5].trim() : "";

        StringBuilder sb = new StringBuilder();
        append(sb, a1);
        append(sb, a2);
        append(sb, city);
        if (!state.equalsIgnoreCase("placeholder")) append(sb, state);
        append(sb, zip);
        append(sb, country);

        return sb.toString();
    }

    private void append(StringBuilder sb, String part) {
        if (part.isEmpty()) return;
        if (sb.length() > 0) sb.append(", ");
        sb.append(part);
    }

    private String safe(String s) {
        return s == null ? "" : s.trim();
    }

    // ---------- helpers ----------
    private void addRow(JPanel p, GridBagConstraints L, GridBagConstraints R, String label, Component field, int y) {
        GridBagConstraints l = (GridBagConstraints) L.clone(); l.gridy = y;
        GridBagConstraints r = (GridBagConstraints) R.clone(); r.gridy = y;

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 14));
        labelRefs.add(lbl);
        p.add(lbl, l);
        p.add(field, r);
    }

    private void equalizeLabelWidths() {
        int max = LABEL_MIN_W;
        for (JLabel lbl : labelRefs) {
            max = Math.max(max, lbl.getPreferredSize().width);
        }
        for (JLabel lbl : labelRefs) {
            Dimension d = lbl.getPreferredSize();
            Dimension fixed = new Dimension(max, d.height);
            lbl.setPreferredSize(fixed);
            lbl.setMinimumSize(fixed);
            lbl.setMaximumSize(fixed);
        }
    }

    private JTextField field(String text) {
        JTextField tf = new JTextField(text);
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        Dimension d = new Dimension(FIELD_W, FIELD_H);
        tf.setPreferredSize(d); tf.setMinimumSize(d); tf.setMaximumSize(d);
        tf.setBackground(FIELD_BG);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FIELD_BORDER),
                BorderFactory.createEmptyBorder(2, 6, 2, 6)
        ));
        return tf;
    }

    private JTextField dimField() {
        JTextField tf = new JTextField();
        tf.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        Dimension d = new Dimension(DIM_W, FIELD_H);
        tf.setPreferredSize(d); tf.setMinimumSize(d); tf.setMaximumSize(d);
        tf.setBackground(FIELD_BG);
        tf.setHorizontalAlignment(JTextField.CENTER);
        tf.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(FIELD_BORDER),
                BorderFactory.createEmptyBorder(2, 6, 2, 6)
        ));
        return tf;
    }

    private JComboBox<String> combo(String[] items) {
        JComboBox<String> cb = new JComboBox<>(items);
        cb.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        Dimension d = new Dimension(FIELD_W, FIELD_H + 2);
        cb.setPreferredSize(d); cb.setMinimumSize(d); cb.setMaximumSize(d);
        cb.setBackground(FIELD_BG);
        cb.setBorder(BorderFactory.createLineBorder(FIELD_BORDER));
        return cb;
    }

    private void stylePrimaryButton(JButton b) {
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setForeground(Color.BLACK);
        b.setBackground(PRIMARY);
        b.setOpaque(true);
        b.setContentAreaFilled(true);
        b.setBorder(BorderFactory.createEmptyBorder(8, 18, 8, 18));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    // ---------- filters ----------
    private void limitToDigitsDecimal(JTextField field, int decimals) {
        String regex = "\\d*(\\.\\d{0," + decimals + "})?";
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override public void insertString(FilterBypass fb, int offs, String str, AttributeSet a) throws BadLocationException {
                if (str == null) return;
                String cur = fb.getDocument().getText(0, fb.getDocument().getLength());
                String next = cur.substring(0, offs) + str + cur.substring(offs);
                if (next.matches(regex)) super.insertString(fb, offs, str, a);
            }
            @Override public void replace(FilterBypass fb, int o, int l, String t, AttributeSet a) throws BadLocationException {
                if (t == null) return;
                String cur = fb.getDocument().getText(0, fb.getDocument().getLength());
                String next = cur.substring(0, o) + t + cur.substring(o + l);
                if (next.matches(regex)) super.replace(fb, o, l, t, a);
            }
        });
    }

    private void limitToDigitsMax(JTextField field, int max) {
        final String regex = "\\d{0," + max + "}";
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override public void insertString(FilterBypass fb, int offs, String str, AttributeSet a) throws BadLocationException {
                if (str == null) return;
                String cur = fb.getDocument().getText(0, fb.getDocument().getLength());
                String next = cur.substring(0, offs) + str + cur.substring(offs);
                if (next.matches(regex)) super.insertString(fb, offs, str, a);
            }
            @Override public void replace(FilterBypass fb, int o, int l, String t, AttributeSet a) throws BadLocationException {
                if (t == null) return;
                String cur = fb.getDocument().getText(0, fb.getDocument().getLength());
                String next = cur.substring(0, o) + t + cur.substring(o + l);
                if (next.matches(regex)) super.replace(fb, o, l, t, a);
            }
        });
    }

    private void limitPhoneInput(JTextField field) {
        ((AbstractDocument) field.getDocument()).setDocumentFilter(new DocumentFilter() {
            @Override
            public void insertString(FilterBypass fb, int offs, String str, AttributeSet a) throws BadLocationException {
                if (str == null) return;
                String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                String next = current.substring(0, offs) + str + current.substring(offs);
                String digits = next.replaceAll("\\D", "");
                if (digits.length() <= 10 && next.matches("[0-9\\-]*")) {
                    super.insertString(fb, offs, str, a);
                }
            }
            @Override
            public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                    throws BadLocationException {
                if (text == null) return;
                String current = fb.getDocument().getText(0, fb.getDocument().getLength());
                String next = current.substring(0, offset) + text + current.substring(offset + length);
                String digits = next.replaceAll("\\D", "");
                if (digits.length() <= 10 && next.matches("[0-9\\-]*")) {
                    super.replace(fb, offset, length, text, attrs);
                }
            }
        });
    }

    private boolean isValidRecipientName(String name) {
        return name.matches("^[A-Z][a-z]+\\s[A-Z][a-z]+$");
    }

    private boolean isValidPhoneFormat(String phone) {
        return phone.matches("^\\d{3}-\\d{3}-\\d{4}$");
    }

    // ---------- logic ----------
    private void handleCreateShipment() {
        String senderName = senderNameField.getText().trim();
        String senderPhone = senderPhoneField.getText().trim();
        String senderAddress = senderAddressField.getText().trim();
        String recipientName = recipientNameField.getText().trim();
        String recipientPhone = recipientPhoneField.getText().trim();
        String recipientAddress = recipientAddressField.getText().trim();
        String weightStr = weightField.getText().trim();
        String lengthStr = lengthField.getText().trim();
        String widthStr  = widthField.getText().trim();
        String heightStr = heightField.getText().trim();

        if (senderName.isEmpty() || senderPhone.isEmpty() || senderAddress.isEmpty()
                || recipientName.isEmpty() || recipientPhone.isEmpty() || recipientAddress.isEmpty()
                || weightStr.isEmpty() || lengthStr.isEmpty() || widthStr.isEmpty() || heightStr.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please fill in all required fields.", "Incomplete Form", JOptionPane.WARNING_MESSAGE);
            return;
        }

        if (!isValidRecipientName(recipientName)) {
            JOptionPane.showMessageDialog(this,
                    "Recipient name must include first and last name, both starting with capital letters (e.g., John Doe).",
                    "Invalid Recipient Name", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (!isValidPhoneFormat(recipientPhone)) {
            JOptionPane.showMessageDialog(this,
                    "Recipient phone must follow the format: 876-223-9718",
                    "Invalid Recipient Phone", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (!isValidPhoneFormat(senderPhone)) {
            JOptionPane.showMessageDialog(this,
                    "Sender phone must follow the format: 876-223-9718",
                    "Invalid Sender Phone", JOptionPane.ERROR_MESSAGE);
            return;
        }

        try {
            double weight = Double.parseDouble(weightStr);
            double length = Double.parseDouble(lengthStr);
            double width  = Double.parseDouble(widthStr);
            double height = Double.parseDouble(heightStr);

            // --- Determine zone and generate distance ---
            String selectedZone = (String) zoneBox.getSelectedItem();
            double distance = generateDistanceForZone(selectedZone);

            Shipment shipment = new Shipment(
                    0, customer,
                    senderName, senderPhone, senderAddress,
                    recipientName, recipientPhone, recipientAddress,
                    weight, length, width, height,
                    (String) typeBox.getSelectedItem(),
                    selectedZone,
                    "Pending", "Unassigned"
            );

            // >>> IMPORTANT: persist the generated distance <<<
            shipment.setDistance(distance);

            shipment.setTrackingNumber(generateTrackingNumber());

            if (shipmentController.addShipment(shipment)) {
                JOptionPane.showMessageDialog(this,
                        "Shipment created successfully!\nTracking Number: " + shipment.getTrackingNumber(),
                        "Success", JOptionPane.INFORMATION_MESSAGE);
                mainFrame.switchPanel(new CustomerDashboardPanel(mainFrame, customer));
            } else {
                JOptionPane.showMessageDialog(this, "Failed to create shipment. Please try again.", "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "Invalid number format in weight or dimensions.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private double generateDistanceForZone(String zone) {
        Random rand = new Random();
        switch (zone) {
            case "Zone 1": return 5 + rand.nextDouble() * 15;    // 5–20 km
            case "Zone 2": return 21 + rand.nextDouble() * 29;   // 21–50 km
            case "Zone 3": return 51 + rand.nextDouble() * 99;   // 51–150 km
            case "Zone 4": return 151 + rand.nextDouble() * 149; // 151–300 km
            default: return 10;
        }
    }

    private String generateTrackingNumber() {
        Random rand = new Random();
        char first = (char) ('A' + rand.nextInt(26));
        char second = (char) ('A' + rand.nextInt(26));
        long digits = Math.abs(rand.nextLong()) % 10000000000L;
        return String.format("%c%c%010d", first, second, digits);
    }
}
