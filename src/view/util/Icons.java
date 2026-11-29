package view.util;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/**
 * Icons
 * -----
 * Simple line icons drawn with Java 2D (no image files or icon fonts needed),
 * in the same outline style as modern web dashboards.
 *
 * Every icon is drawn on a 24×24 grid and scaled to the size asked for.
 * Usage:  new JLabel(Icons.get("box", 20, Theme.PRIMARY))
 */
public final class Icons {

    private Icons() {}

    public static Icon get(String name, int size, Color color) {
        return new LineIcon(name, size, color);
    }

    private static final class LineIcon implements Icon {
        private final String name;
        private final int size;
        private final Color color;

        LineIcon(String name, int size, Color color) {
            this.name = name;
            this.size = size;
            this.color = color;
        }

        @Override public int getIconWidth()  { return size; }
        @Override public int getIconHeight() { return size; }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.translate(x, y);
            g2.scale(size / 24.0, size / 24.0);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            draw(g2, name);
            g2.dispose();
        }
    }

    private static void line(Graphics2D g, double x1, double y1, double x2, double y2) {
        g.draw(new Line2D.Double(x1, y1, x2, y2));
    }

    private static void rr(Graphics2D g, double x, double y, double w, double h, double r) {
        g.draw(new RoundRectangle2D.Double(x, y, w, h, r, r));
    }

    private static void circle(Graphics2D g, double cx, double cy, double r) {
        g.draw(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
    }

    private static void dot(Graphics2D g, double cx, double cy, double r) {
        g.fill(new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2));
    }

    private static void poly(Graphics2D g, boolean closed, double... pts) {
        Path2D p = new Path2D.Double();
        p.moveTo(pts[0], pts[1]);
        for (int i = 2; i < pts.length; i += 2) p.lineTo(pts[i], pts[i + 1]);
        if (closed) p.closePath();
        g.draw(p);
    }

    private static void draw(Graphics2D g, String name) {
        switch (name) {
            case "grid" -> {                      // overview
                rr(g, 3, 3, 7, 9, 2); rr(g, 14, 3, 7, 5, 2);
                rr(g, 14, 12, 7, 9, 2); rr(g, 3, 16, 7, 5, 2);
            }
            case "box" -> {                       // package
                poly(g, true, 12, 2.5, 20.5, 7, 20.5, 17, 12, 21.5, 3.5, 17, 3.5, 7);
                poly(g, false, 3.5, 7, 12, 11.5, 20.5, 7);
                line(g, 12, 11.5, 12, 21.5);
                line(g, 7.8, 4.8, 16.2, 9.3);
            }
            case "doc" -> {                       // invoice
                poly(g, true, 6, 2.5, 14, 2.5, 19, 7.5, 19, 21.5, 6, 21.5);
                poly(g, false, 14, 2.5, 14, 7.5, 19, 7.5);
                line(g, 9, 12, 16, 12); line(g, 9, 16, 16, 16);
            }
            case "truck" -> {
                rr(g, 2, 6, 12, 10, 1.5);
                poly(g, false, 14, 9, 18.5, 9, 22, 12.5, 22, 16, 14, 16);
                circle(g, 6.5, 17.5, 2); circle(g, 17.5, 17.5, 2);
            }
            case "chat" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(4, 4); p.lineTo(20, 4); p.quadTo(21, 4, 21, 5); p.lineTo(21, 16); p.quadTo(21, 17, 20, 17);
                p.lineTo(9, 17); p.lineTo(4, 21); p.lineTo(4, 5); p.quadTo(4, 4, 5, 4);
                g.draw(p);
                line(g, 8, 9, 17, 9); line(g, 8, 13, 14, 13);
            }
            case "calc" -> {
                rr(g, 4.5, 2.5, 15, 19, 3); rr(g, 7.5, 5.5, 9, 4, 1);
                for (int r = 0; r < 3; r++) for (int col = 0; col < 3; col++) dot(g, 8.5 + col * 3.5, 13 + r * 3, 0.9);
            }
            case "user" -> {
                circle(g, 12, 8, 4);
                Path2D p = new Path2D.Double();
                p.moveTo(4, 21); p.curveTo(4, 15.5, 8, 13.5, 12, 13.5); p.curveTo(16, 13.5, 20, 15.5, 20, 21);
                g.draw(p);
            }
            case "users" -> {
                circle(g, 9, 8, 3.5);
                Path2D p = new Path2D.Double();
                p.moveTo(2.5, 20); p.curveTo(2.5, 15, 6, 13.5, 9, 13.5); p.curveTo(12, 13.5, 15.5, 15, 15.5, 20);
                g.draw(p);
                g.draw(new Arc2D.Double(13.5, 4.5, 7, 7, -60, 200, Arc2D.OPEN));
                Path2D q = new Path2D.Double();
                q.moveTo(17, 13.6); q.curveTo(19.5, 14, 21.5, 15.8, 21.5, 20);
                g.draw(q);
            }
            case "help" -> {
                circle(g, 12, 12, 9.5);
                g.draw(new Arc2D.Double(9, 6.5, 6, 6, 160, -250, Arc2D.OPEN));
                line(g, 12, 12.6, 12, 14);
                dot(g, 12, 17, 1);
            }
            case "logout" -> {
                poly(g, false, 10, 4, 5, 4, 5, 20, 10, 20);
                line(g, 9.5, 12, 21, 12);
                poly(g, false, 17, 8, 21, 12, 17, 16);
            }
            case "search" -> {
                circle(g, 10.5, 10.5, 6.5);
                line(g, 15.3, 15.3, 20.5, 20.5);
            }
            case "plus" -> { line(g, 12, 5, 12, 19); line(g, 5, 12, 19, 12); }
            case "refresh" -> {
                g.draw(new Arc2D.Double(4.5, 4.5, 15, 15, 60, 290, Arc2D.OPEN));
                poly(g, false, 15.5, 3, 16.5, 6.5, 13, 7.5);
            }
            case "arrow" -> { line(g, 5, 12, 19, 12); poly(g, false, 13, 6, 19, 12, 13, 18); }
            case "back" -> { line(g, 19, 12, 5, 12); poly(g, false, 11, 6, 5, 12, 11, 18); }
            case "chevron" -> poly(g, false, 9, 5, 16, 12, 9, 19);
            case "down" -> poly(g, false, 6, 9, 12, 15, 18, 9);
            case "pin" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 21.5); p.curveTo(6, 15, 4.5, 12, 4.5, 9.5); p.curveTo(4.5, 5.3, 8, 2.5, 12, 2.5);
                p.curveTo(16, 2.5, 19.5, 5.3, 19.5, 9.5); p.curveTo(19.5, 12, 18, 15, 12, 21.5);
                g.draw(p);
                circle(g, 12, 9.5, 2.5);
            }
            case "warehouse" -> {
                poly(g, false, 2.5, 21, 2.5, 8.5, 12, 3, 21.5, 8.5, 21.5, 21);
                rr(g, 7, 12, 10, 9, 0.5);
                line(g, 7, 15, 17, 15); line(g, 7, 18, 17, 18);
            }
            case "check" -> poly(g, false, 5, 12.5, 10, 17.5, 19, 7);
            case "checkCircle" -> { circle(g, 12, 12, 9.5); poly(g, false, 7.5, 12.5, 10.8, 15.8, 16.5, 9); }
            case "card" -> {
                rr(g, 2.5, 5, 19, 14, 2.5);
                line(g, 2.5, 10, 21.5, 10); line(g, 6, 15, 10, 15);
            }
            case "wallet" -> {
                rr(g, 3, 6, 18, 14, 3);
                poly(g, false, 6, 6, 15.5, 3, 17, 6);
                rr(g, 14.5, 11, 6.5, 4.5, 1.5);
                dot(g, 17, 13.2, 0.9);
            }
            case "settings" -> {
                circle(g, 12, 12, 3.2);
                for (int i = 0; i < 8; i++) {
                    double a = Math.toRadians(i * 45);
                    line(g, 12 + Math.cos(a) * 6.3, 12 + Math.sin(a) * 6.3, 12 + Math.cos(a) * 9, 12 + Math.sin(a) * 9);
                }
                circle(g, 12, 12, 6.3);
            }
            case "chart" -> {
                line(g, 3, 21, 21, 21);
                rr(g, 5, 12, 3.5, 9, 1); rr(g, 10.5, 6, 3.5, 15, 1); rr(g, 16, 9, 3.5, 12, 1);
            }
            case "clipboard" -> {
                rr(g, 5, 4, 14, 17.5, 2.5);
                rr(g, 8.5, 2.5, 7, 3.5, 1.5);
                line(g, 8.5, 11, 15.5, 11); line(g, 8.5, 15, 13.5, 15);
            }
            case "calendar" -> {
                rr(g, 3.5, 5, 17, 16, 2.5);
                line(g, 3.5, 10, 20.5, 10); line(g, 8, 3, 8, 7); line(g, 16, 3, 16, 7);
            }
            case "info" -> { circle(g, 12, 12, 9.5); line(g, 12, 11, 12, 16.5); dot(g, 12, 7.8, 1.1); }
            case "clock" -> { circle(g, 12, 12, 9.5); poly(g, false, 12, 7, 12, 12, 15.5, 14); }
            case "plane" -> {
                poly(g, true, 21, 4, 3, 11, 10, 13.5, 13, 20.5);
                line(g, 21, 4, 10, 13.5);
            }
            case "gear" -> draw(g, "settings");
            case "key" -> {
                circle(g, 7.5, 12, 4);
                line(g, 11.5, 12, 21, 12); line(g, 17.5, 12, 17.5, 15.5); line(g, 20.5, 12, 20.5, 14.5);
            }
            case "shield" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(12, 2.5); p.lineTo(19.5, 5.5); p.lineTo(19.5, 11.5);
                p.curveTo(19.5, 16, 16.5, 19.5, 12, 21.5); p.curveTo(7.5, 19.5, 4.5, 16, 4.5, 11.5);
                p.lineTo(4.5, 5.5); p.closePath();
                g.draw(p);
                poly(g, false, 8.5, 12, 11, 14.5, 15.5, 9.5);
            }
            case "phone" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(5, 3.5); p.lineTo(9, 3.5); p.lineTo(10.5, 8); p.lineTo(8.3, 9.5);
                p.curveTo(9.5, 12.2, 11.8, 14.5, 14.5, 15.7); p.lineTo(16, 13.5); p.lineTo(20.5, 15); p.lineTo(20.5, 19);
                p.curveTo(20.5, 20, 19.5, 20.8, 18.5, 20.7); p.curveTo(10.5, 20, 4, 13.5, 3.3, 5.5);
                p.curveTo(3.2, 4.5, 4, 3.5, 5, 3.5);
                g.draw(p);
            }
            case "mail" -> { rr(g, 2.5, 5, 19, 14, 2.5); poly(g, false, 3, 6, 12, 13, 21, 6); }
            case "list" -> {
                for (int i = 0; i < 3; i++) { dot(g, 4.5, 6 + i * 6, 1.1); line(g, 8.5, 6 + i * 6, 20.5, 6 + i * 6); }
            }
            case "send" -> { poly(g, true, 21, 3, 3, 10.5, 10.5, 13.5, 13.5, 21); line(g, 21, 3, 10.5, 13.5); }
            case "x" -> { line(g, 6, 6, 18, 18); line(g, 18, 6, 6, 18); }
            case "alert" -> {
                poly(g, true, 12, 3, 22, 20.5, 2, 20.5);
                line(g, 12, 9.5, 12, 14); dot(g, 12, 17.3, 1.1);
            }
            case "id" -> {
                rr(g, 2.5, 5, 19, 14, 2.5); circle(g, 8.5, 11, 2.3);
                Path2D p = new Path2D.Double();
                p.moveTo(5, 16.5); p.curveTo(5.5, 14.5, 7, 14, 8.5, 14); p.curveTo(10, 14, 11.5, 14.5, 12, 16.5);
                g.draw(p);
                line(g, 14.5, 10, 18.5, 10); line(g, 14.5, 14, 18.5, 14);
            }
            case "money" -> {
                rr(g, 2.5, 6, 19, 12, 2); circle(g, 12, 12, 2.8);
                dot(g, 6, 12, 0.9); dot(g, 18, 12, 0.9);
            }
            case "bell" -> {
                Path2D p = new Path2D.Double();
                p.moveTo(6, 17); p.lineTo(6, 11); p.curveTo(6, 7, 8.7, 4.5, 12, 4.5); p.curveTo(15.3, 4.5, 18, 7, 18, 11);
                p.lineTo(18, 17); p.lineTo(20, 18.5); p.lineTo(4, 18.5); p.lineTo(6, 17);
                g.draw(p);
                g.draw(new Arc2D.Double(10, 18.5, 4, 3, 180, 180, Arc2D.OPEN));
            }
            case "sun" -> {
                circle(g, 12, 12, 4.2);
                for (int i = 0; i < 8; i++) {
                    double t = Math.PI / 4 * i, c = Math.cos(t), sn = Math.sin(t);
                    line(g, 12 + c * 7.2, 12 + sn * 7.2, 12 + c * 9.6, 12 + sn * 9.6);
                }
            }
            case "moon" -> {
                Area a = new Area(new Ellipse2D.Double(3.5, 3.5, 17, 17));
                a.subtract(new Area(new Ellipse2D.Double(9, 0.5, 15, 15)));
                g.draw(a);
            }
            default -> circle(g, 12, 12, 8);
        }
    }
}
