package view.util;

import model.ShipmentStatus;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * StatusTimeline
 * --------------
 * The shipment journey as a row of icon circles joined by a line.
 * Done steps are tinted, the current step is filled dark green with a white
 * icon and "Current stage" under it, later steps are grey.
 */
public class StatusTimeline extends JComponent {

    private static final List<String> STEPS = List.of(
            ShipmentStatus.PENDING, ShipmentStatus.RECEIVED, ShipmentStatus.PROCESSING, ShipmentStatus.PROCESSED,
            ShipmentStatus.PAID, ShipmentStatus.READY_FOR_PICKUP, ShipmentStatus.IN_TRANSIT, ShipmentStatus.DELIVERED);

    private static final List<String> ICONS = List.of(
            "clipboard", "warehouse", "settings", "doc", "card", "box", "truck", "check");

    private static final List<String> LABELS = List.of(
            "Booked", "Received", "Processing", "Invoiced", "Paid", "Ready", "In transit", "Delivered");

    private String status;

    public StatusTimeline() {
        setPreferredSize(new Dimension(700, 96));
        setMinimumSize(new Dimension(400, 96));
    }

    public void setStatus(String status) {
        this.status = status;
        repaint();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Theme.textHints(g2);

        boolean cancelled = ShipmentStatus.CANCELLED.equals(status);
        int reached = status == null ? -1 : STEPS.indexOf(status);
        int n = STEPS.size();
        int pad = 46;
        int w = getWidth() - pad * 2;
        int y = 24;
        int r = 20;

        for (int i = 0; i < n - 1; i++) {
            int x1 = pad + i * w / (n - 1), x2 = pad + (i + 1) * w / (n - 1);
            g2.setColor(!cancelled && i < reached ? Theme.PRIMARY_DARK : Theme.BORDER);
            g2.setStroke(new BasicStroke(2));
            g2.drawLine(x1 + r, y, x2 - r, y);
        }

        for (int i = 0; i < n; i++) {
            int x = pad + i * w / (n - 1);
            boolean current = !cancelled && i == reached;
            boolean done = !cancelled && i < reached;
            Color fill = current ? Theme.PRIMARY_DARK : done ? Theme.PRIMARY_LIGHT : Theme.ROW_ALT;
            Color iconColor = current ? Theme.ON_PRIMARY : done ? (Theme.isDark() ? Theme.PRIMARY : Theme.PRIMARY_DARK) : Theme.TEXT_FAINT;
            g2.setColor(fill);
            g2.fillOval(x - r, y - r, r * 2, r * 2);
            if (current) {
                g2.setColor(Theme.alpha(Theme.PRIMARY, 50));
                g2.setStroke(new BasicStroke(4));
                g2.drawOval(x - r - 3, y - r - 3, r * 2 + 6, r * 2 + 6);
            }
            Icons.get(ICONS.get(i), 20, iconColor).paintIcon(this, g2, x - 10, y - 10);

            String label = LABELS.get(i);
            g2.setFont(current ? Theme.bold(13) : Theme.regular(13));
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(done || current ? Theme.TEXT : Theme.TEXT_MUTED);
            g2.drawString(label, x - fm.stringWidth(label) / 2, y + r + 20);
            if (current) {
                g2.setFont(Theme.regular(11));
                fm = g2.getFontMetrics();
                g2.setColor(Theme.TEXT_MUTED);
                g2.drawString("Current stage", x - fm.stringWidth("Current stage") / 2, y + r + 36);
            }
        }

        if (cancelled) {
            String s = "This shipment was cancelled";
            g2.setFont(Theme.bold(14));
            FontMetrics fm = g2.getFontMetrics();
            int bw = fm.stringWidth(s) + 30;
            g2.setColor(Theme.DANGER_BG);
            g2.fillRoundRect((getWidth() - bw) / 2, y - 15, bw, 30, 30, 30);
            g2.setColor(Theme.DANGER);
            g2.drawString(s, (getWidth() - fm.stringWidth(s)) / 2, y - 15 + (30 - fm.getHeight()) / 2 + fm.getAscent());
        }
        g2.dispose();
    }
}
