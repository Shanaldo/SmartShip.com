package view.panel;

import controller.PaymentController;
import controller.ShipmentController;
import model.Customer;
import model.Shipment;
import util.Format;
import view.SmartShipMainFrame;
import view.util.Icons;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.geom.Path2D;
import java.util.Map;

/**
 * CustomerRatesPanel  ("Shipping rates")
 * ------------------
 * A price calculator: enter weight, size, service and zone and see the
 * estimated total with a line-by-line breakdown. It uses the same formula
 * as real invoices (PaymentController.quote), with the average distance
 * of the chosen zone.
 */
public class CustomerRatesPanel extends JPanel {

    /** Average distance of each zone, used for estimates (km). */
    private static final Map<String, Double> ZONE_KM = Map.of(
            "Zone 1", 12.5, "Zone 2", 35.5, "Zone 3", 100.5, "Zone 4", 225.5);

    private final JTextField weight = UI.field("e.g. 2.5");
    private final JTextField length = UI.field("L"), width = UI.field("W"), height = UI.field("H");
    private final JComboBox<String> type = UI.combo(ShipmentController.TYPES);
    private final JComboBox<String> zone = UI.combo(ShipmentController.ZONES);

    private final JLabel total = new JLabel();
    private final JPanel breakdown = new JPanel(new GridLayout(0, 2, 0, 10));

    public CustomerRatesPanel(SmartShipMainFrame frame, Customer customer) {
        setLayout(new BorderLayout());

        weight.setText("1");
        CustomerSignupPanel.limit(weight, "\\d{0,3}(\\.\\d{0,2})?");
        for (JTextField f : new JTextField[]{length, width, height}) CustomerSignupPanel.limit(f, "\\d{0,3}");
        UI.onChange(weight, this::recalc);
        for (JTextField f : new JTextField[]{length, width, height}) UI.onChange(f, this::recalc);
        type.addActionListener(e -> recalc());
        zone.addActionListener(e -> recalc());

        // ---- card title ----
        JPanel titleRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 16, 0));
        titleRow.setOpaque(false);
        titleRow.add(UI.iconTile("calc", 54, true));
        JPanel tt = new JPanel(new GridLayout(2, 1, 0, 4));
        tt.setOpaque(false);
        JLabel big = new JLabel("Shipping Calculator");
        big.setFont(Theme.bold(28));
        big.setForeground(Theme.TEXT);
        JLabel sub = new JLabel("Get an instant estimate for your package");
        sub.setFont(Theme.regular(15));
        sub.setForeground(Theme.TEXT_MUTED);
        tt.add(big);
        tt.add(sub);
        titleRow.add(tt);
        titleRow.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER), new EmptyBorder(0, 0, 18, 0)));

        // ---- left: picture + inputs ----
        JPanel dims = new JPanel(new GridLayout(1, 3, 8, 0));
        dims.setOpaque(false);
        dims.add(length); dims.add(width); dims.add(height);
        JPanel inputs = new JPanel(new GridLayout(0, 1, 0, 12));
        inputs.setOpaque(false);
        inputs.add(UI.stacked("Package weight (kg)", weight));
        inputs.add(UI.stacked("Size in cm (L × W × H) – optional", dims));
        inputs.add(UI.stacked("Service type", type));
        inputs.add(UI.stacked("Destination zone", zone));

        JPanel left = new JPanel(new BorderLayout(0, 16));
        left.setOpaque(false);
        BoxPicture pic = new BoxPicture();
        pic.setPreferredSize(new Dimension(200, 170));
        left.add(pic, BorderLayout.NORTH);
        left.add(inputs, BorderLayout.CENTER);

        // ---- right: result ----
        JLabel cap = new JLabel("Estimated total cost", SwingConstants.CENTER);
        cap.setFont(Theme.regular(17));
        cap.setForeground(Theme.TEXT);
        total.setFont(Theme.bold(48));
        total.setForeground(Theme.PRIMARY_DARK);
        total.setHorizontalAlignment(SwingConstants.CENTER);
        JLabel pill = new JLabel("  Estimate only  ", Icons.get("info", 16, Theme.WARNING), SwingConstants.CENTER);
        pill.setFont(Theme.bold(13));
        pill.setForeground(Theme.WARNING);
        UI.RoundedPanel pillBox = new UI.RoundedPanel(14, Theme.WARM_BG, null);
        pillBox.setLayout(new FlowLayout(FlowLayout.CENTER, 6, 5));
        pillBox.add(pill);
        JPanel pillRow = new JPanel(new FlowLayout(FlowLayout.CENTER));
        pillRow.setOpaque(false);
        pillRow.add(pillBox);

        JPanel result = new JPanel(new GridLayout(3, 1, 0, 4));
        result.setOpaque(false);
        result.add(cap);
        result.add(total);
        result.add(pillRow);

        breakdown.setOpaque(false);
        JPanel bdCard = UI.card(new BorderLayout(0, 12));
        bdCard.add(UI.title("Cost breakdown"), BorderLayout.NORTH);
        bdCard.add(breakdown, BorderLayout.CENTER);

        JButton create = UI.primaryButton("Create a shipment", "plus");
        create.addActionListener(e -> frame.switchPanel(new CustomerCreateShipmentPanel(frame, customer)));

        JPanel right = new JPanel(new BorderLayout(0, 18));
        right.setOpaque(false);
        right.add(result, BorderLayout.NORTH);
        right.add(bdCard, BorderLayout.CENTER);
        right.add(create, BorderLayout.SOUTH);

        JPanel body = new JPanel(new GridLayout(1, 2, 40, 0));
        body.setOpaque(false);
        body.add(left);
        body.add(right);

        JPanel card = UI.card(new BorderLayout(0, 22));
        card.setBorder(new EmptyBorder(24, 32, 24, 32));
        card.add(titleRow, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        card.add(UI.banner("<b>Note:</b> the final amount is set when your package is weighed and processed at our warehouse. "
                + "Distances are the average for each zone."), BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);
        content.add(UI.banner("Enter your package details below for an estimate. Prices are in Jamaican dollars and include the "
                + (int) (PaymentController.FUEL_SURCHARGE * 100) + "% fuel surcharge."), BorderLayout.NORTH);
        content.add(card, BorderLayout.CENTER);

        add(UI.scrollingPage(UI.header("Shipping rates", "Estimate your package cost before you ship."), content));
        recalc();
    }

    private static double num(JTextField f) {
        try { return Double.parseDouble(f.getText().trim()); } catch (Exception e) { return 0; }
    }

    /** Works out the price and the breakdown lines, step by step like PaymentController.quote. */
    private void recalc() {
        Shipment s = new Shipment();
        s.setWeight(num(weight));
        s.setLength(num(length));
        s.setWidth(num(width));
        s.setHeight(num(height));
        s.setType((String) type.getSelectedItem());
        s.setZone((String) zone.getSelectedItem());
        s.setDistance(ZONE_KM.getOrDefault(s.getZone(), 10.0));

        double billable = Math.max(s.getWeight(), PaymentController.volumetricKg(s.getLength(), s.getWidth(), s.getHeight()));
        double weightCharge = billable * PaymentController.RATE_PER_KG;
        double distCharge = s.getDistance() * PaymentController.RATE_PER_KM;
        double sub1 = PaymentController.BASE_FEE + weightCharge + distCharge;
        double zoneAdj = sub1 * (PaymentController.ZONE_MULT.getOrDefault(s.getZone(), 1.0) - 1);
        double sub2 = sub1 + zoneAdj;
        double serviceAdj = sub2 * PaymentController.TYPE_SURCHARGE.getOrDefault(s.getType(), 0.0);
        double sub3 = sub2 + serviceAdj;
        double fuel = sub3 * PaymentController.FUEL_SURCHARGE;

        breakdown.removeAll();
        line("Base fee", PaymentController.BASE_FEE, false);
        line(String.format("Weight (%.2f kg billable)", billable), weightCharge, false);
        line(String.format("Distance (≈ %.0f km)", s.getDistance()), distCharge, false);
        line(s.getZone() + " adjustment", zoneAdj, false);
        line(s.getType() + " service", serviceAdj, false);
        line("Fuel surcharge", fuel, false);
        line("Total", PaymentController.quote(s), true);
        breakdown.revalidate();
        breakdown.repaint();

        total.setText(s.getWeight() > 0 ? Format.money(PaymentController.quote(s)) : "—");
    }

    private void line(String name, double amount, boolean bold) {
        JLabel l = new JLabel(name + ":");
        JLabel v = new JLabel(Format.money(amount), SwingConstants.RIGHT);
        l.setFont(bold ? Theme.bold(16) : Theme.regular(14));
        v.setFont(bold ? Theme.bold(16) : Theme.bold(14));
        l.setForeground(Theme.TEXT);
        v.setForeground(bold ? Theme.PRIMARY_DARK : Theme.TEXT);
        breakdown.add(l);
        breakdown.add(v);
    }

    /** A simple cardboard box drawn with Java 2D. */
    private static class BoxPicture extends JComponent {
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int cx = getWidth() / 2, s = Math.min(getHeight(), 170) / 2 - 4, top = 6;
            Path2D lid = new Path2D.Double();
            lid.moveTo(cx, top); lid.lineTo(cx + s, top + s / 2.0); lid.lineTo(cx, top + s); lid.lineTo(cx - s, top + s / 2.0); lid.closePath();
            Path2D leftFace = new Path2D.Double();
            leftFace.moveTo(cx - s, top + s / 2.0); leftFace.lineTo(cx, top + s); leftFace.lineTo(cx, top + 2 * s);
            leftFace.lineTo(cx - s, top + 1.5 * s); leftFace.closePath();
            Path2D rightFace = new Path2D.Double();
            rightFace.moveTo(cx + s, top + s / 2.0); rightFace.lineTo(cx, top + s); rightFace.lineTo(cx, top + 2 * s);
            rightFace.lineTo(cx + s, top + 1.5 * s); rightFace.closePath();
            g2.setColor(new Color(214, 176, 128)); g2.fill(lid);
            g2.setColor(new Color(196, 152, 100)); g2.fill(leftFace);
            g2.setColor(new Color(168, 124, 78));  g2.fill(rightFace);
            g2.setColor(new Color(230, 205, 170));
            g2.setStroke(new BasicStroke(9));
            g2.drawLine(cx - s / 2, top + s / 4, cx + s / 2, top + 3 * s / 4);
            g2.dispose();
        }
    }
}
