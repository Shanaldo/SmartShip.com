package view.util;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;
import java.util.Random;

/**
 * LoginArt
 * --------
 * The illustration behind the login screen, drawn entirely in code so it is
 * sharp at any window size and follows the current palette:
 *
 *   night-to-sunset sky with stars, a striped sun setting into the sea,
 *   three layers of Blue Mountains, a container ship on the water, and a
 *   dotted delivery route with location pins arcing over the island.
 *
 * Original artwork for SmartShip – no image files needed.
 */
public class LoginArt extends JPanel {

    public LoginArt(LayoutManager layout) {
        super(layout);
        setOpaque(true);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        int w = getWidth(), h = getHeight();
        double horizon = h * 0.70;

        Color ink = Theme.INK, accent = Theme.PRIMARY_DARK, glow = Theme.lighter(Theme.PRIMARY, 0.35);

        // ---- sky ----
        g2.setPaint(new LinearGradientPaint(0, 0, 0, (float) horizon, new float[]{0f, 0.55f, 1f},
                new Color[]{ink, mix(ink, accent, 0.55), mix(accent, glow, 0.35)}));
        g2.fillRect(0, 0, w, (int) Math.ceil(horizon));

        // ---- stars (same pattern every time) ----
        Random r = new Random(7);
        for (int i = 0; i < 90; i++) {
            double x = r.nextDouble() * w, y = r.nextDouble() * horizon * 0.55;
            double s = 0.8 + r.nextDouble() * 1.6;
            int a = (int) (40 + 140 * (1 - y / (horizon * 0.55)) * r.nextDouble());
            g2.setColor(new Color(255, 255, 255, Math.min(200, a)));
            g2.fill(new Ellipse2D.Double(x, y, s, s));
        }

        // ---- faint topographic rings around the sun ----
        double sunR = Math.min(w, h) * 0.17;
        double sx = w * 0.68, sy = horizon - sunR * 0.35;
        g2.setStroke(new BasicStroke(1f));
        for (int i = 1; i <= 7; i++) {
            double rr = sunR * (1.25 + i * 0.32);
            g2.setColor(new Color(255, 255, 255, Math.max(4, 26 - i * 3)));
            g2.draw(new Ellipse2D.Double(sx - rr, sy - rr, rr * 2, rr * 2));
        }

        // ---- sun with sunset stripes ----
        Shape sun = new Ellipse2D.Double(sx - sunR, sy - sunR, sunR * 2, sunR * 2);
        Area sunArea = new Area(sun);
        for (int i = 0; i < 6; i++) {   // stripes get thicker towards the bottom
            double y = sy + sunR * (0.05 + i * 0.17);
            double t = 2 + i * 2.6;
            sunArea.subtract(new Area(new Rectangle2D.Double(sx - sunR, y, sunR * 2, t)));
        }
        g2.setColor(new Color(255, 230, 190, 35));   // soft glow
        for (int i = 1; i <= 4; i++) {
            double gr = sunR + i * 10;
            g2.fill(new Ellipse2D.Double(sx - gr, sy - gr, gr * 2, gr * 2));
        }
        g2.setPaint(new GradientPaint((float) sx, (float) (sy - sunR), new Color(255, 236, 190),
                (float) sx, (float) (sy + sunR), glow));
        g2.fill(sunArea);

        // ---- mountains: far, middle, near ----
        g2.setColor(mix(accent, ink, 0.35));
        g2.fill(ridge(w, horizon, h * 0.20, 1.3, 0.4, 3));
        g2.setColor(mix(accent, ink, 0.60));
        g2.fill(ridge(w, horizon, h * 0.15, 2.1, 1.7, 11));
        g2.setColor(mix(accent, ink, 0.82));
        g2.fill(ridge(w, horizon, h * 0.08, 3.4, 2.9, 23));

        // ---- sea ----
        g2.setPaint(new GradientPaint(0, (float) horizon, mix(ink, accent, 0.45), 0, h, ink));
        g2.fill(new Rectangle2D.Double(0, horizon, w, h - horizon));
        // sun reflection: short shimmering lines under the sun
        Random rr = new Random(3);
        for (int i = 0; i < 14; i++) {
            double y = horizon + 6 + i * (h - horizon) / 16.0;
            double len = sunR * (1.6 - i * 0.09) * (0.6 + rr.nextDouble() * 0.5);
            if (len <= 4) continue;
            g2.setColor(new Color(255, 214, 160, Math.max(10, 120 - i * 8)));
            g2.fill(new RoundRectangle2D.Double(sx - len / 2 + (rr.nextDouble() - 0.5) * 20, y, len, 2.2, 2, 2));
        }
        // gentle wave lines
        g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int i = 0; i < 5; i++) {
            double y = horizon + 18 + i * (h - horizon) / 5.5;
            Path2D wave = new Path2D.Double();
            wave.moveTo(0, y);
            for (double x = 0; x <= w; x += 12) wave.lineTo(x, y + Math.sin(x / 38.0 + i) * 2.2);
            g2.setColor(new Color(255, 255, 255, 14));
            g2.draw(wave);
        }

        // ---- container ship ----
        drawShip(g2, w * 0.36, horizon + (h - horizon) * 0.34, Math.max(0.7, w / 900.0), accent, glow);

        // ---- delivery route with pins ----
        Point2D a = new Point2D.Double(w * 0.10, horizon + (h - horizon) * 0.62);
        Point2D b = new Point2D.Double(w * 0.92, horizon - h * 0.10);
        Point2D ctrl = new Point2D.Double(w * 0.45, horizon - h * 0.42);
        QuadCurve2D route = new QuadCurve2D.Double(a.getX(), a.getY(), ctrl.getX(), ctrl.getY(), b.getX(), b.getY());
        g2.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f, new float[]{2f, 9f}, 0f));
        g2.setColor(new Color(255, 255, 255, 150));
        g2.draw(route);
        pin(g2, a.getX(), a.getY(), glow);
        pin(g2, b.getX(), b.getY(), glow);
        // little plane along the route
        double t = 0.42;
        double px = (1 - t) * (1 - t) * a.getX() + 2 * (1 - t) * t * ctrl.getX() + t * t * b.getX();
        double py = (1 - t) * (1 - t) * a.getY() + 2 * (1 - t) * t * ctrl.getY() + t * t * b.getY();
        double dx = 2 * (1 - t) * (ctrl.getX() - a.getX()) + 2 * t * (b.getX() - ctrl.getX());
        double dy = 2 * (1 - t) * (ctrl.getY() - a.getY()) + 2 * t * (b.getY() - ctrl.getY());
        drawPlane(g2, px, py, Math.atan2(dy, dx));

        // ---- darker top-left so the white heading always reads clearly ----
        g2.setPaint(new RadialGradientPaint(new Point2D.Double(w * 0.15, h * 0.12), (float) Math.max(w, h) * 0.75f,
                new float[]{0f, 1f}, new Color[]{alpha(ink, 170), alpha(ink, 0)}));
        g2.fillRect(0, 0, w, h);

        g2.dispose();
    }

    /** A smooth mountain ridge: a sum of sine waves sitting on the horizon. */
    private static Shape ridge(int w, double base, double height, double f1, double f2, int seed) {
        Random r = new Random(seed);
        double p1 = r.nextDouble() * 6, p2 = r.nextDouble() * 6, p3 = r.nextDouble() * 6;
        Path2D p = new Path2D.Double();
        p.moveTo(0, base + 2);
        for (double x = 0; x <= w + 8; x += 6) {
            double u = x / w;
            double y = Math.sin(u * Math.PI * f1 + p1) * 0.55 + Math.sin(u * Math.PI * f2 * 2.3 + p2) * 0.30
                     + Math.sin(u * Math.PI * 9 + p3) * 0.08;
            double fade = 1 - Math.pow(Math.max(0, u - 0.45) / 0.55, 1.6) * 0.75;   // lower towards the sun side
            p.lineTo(x, base - height * (0.55 + 0.45 * y) * fade);
        }
        p.lineTo(w + 8, base + 2);
        p.closePath();
        return p;
    }

    private static void drawShip(Graphics2D g2, double x, double y, double s, Color accent, Color glow) {
        AffineTransform old = g2.getTransform();
        g2.translate(x, y);
        g2.scale(s, s);
        Color dark = mix(Theme.INK, Color.BLACK, 0.3);
        // containers (two rows, mixed colours)
        Color[] box = {glow, Theme.lighter(accent, 0.2), new Color(236, 232, 224), mix(glow, accent, 0.5)};
        for (int row = 0; row < 2; row++) {
            for (int i = 0; i < 7; i++) {
                g2.setColor(box[(i * 3 + row) % box.length]);
                g2.fill(new RoundRectangle2D.Double(-70 + i * 19, -26 - row * 11, 17, 10, 2, 2));
            }
        }
        // bridge
        g2.setColor(new Color(240, 236, 228));
        g2.fill(new RoundRectangle2D.Double(68, -40, 16, 26, 3, 3));
        g2.setColor(dark);
        for (int i = 0; i < 3; i++) g2.fill(new Rectangle2D.Double(70 + i * 4.5, -36, 2.8, 3));
        g2.fill(new Rectangle2D.Double(73, -50, 4, 10));   // funnel
        // hull
        Path2D hull = new Path2D.Double();
        hull.moveTo(-86, -14); hull.lineTo(98, -14); hull.lineTo(86, 6); hull.lineTo(-76, 6); hull.closePath();
        g2.setColor(dark);
        g2.fill(hull);
        g2.setColor(alpha(glow, 200));
        g2.fill(new Rectangle2D.Double(-82, -9, 174, 2.5));   // waterline stripe
        // wake
        g2.setColor(new Color(255, 255, 255, 60));
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g2.draw(new Line2D.Double(-80, 10, -140, 14));
        g2.draw(new Line2D.Double(-72, 12, -118, 19));
        g2.setTransform(old);
    }

    private static void pin(Graphics2D g2, double x, double y, Color fill) {
        g2.setColor(alpha(fill, 60));
        g2.fill(new Ellipse2D.Double(x - 16, y - 16, 32, 32));
        g2.setColor(fill);
        g2.fill(new Ellipse2D.Double(x - 8, y - 8, 16, 16));
        g2.setColor(Color.WHITE);
        g2.fill(new Ellipse2D.Double(x - 3.5, y - 3.5, 7, 7));
    }

    private static void drawPlane(Graphics2D g2, double x, double y, double angle) {
        AffineTransform old = g2.getTransform();
        g2.translate(x, y);
        g2.rotate(angle);
        Path2D p = new Path2D.Double();
        p.moveTo(14, 0); p.lineTo(4, -2); p.lineTo(-2, -12); p.lineTo(-6, -12); p.lineTo(-2, -2);
        p.lineTo(-10, -2); p.lineTo(-13, -6); p.lineTo(-15, -6); p.lineTo(-13, 0);
        p.lineTo(-15, 6); p.lineTo(-13, 6); p.lineTo(-10, 2); p.lineTo(-2, 2); p.lineTo(-6, 12);
        p.lineTo(-2, 12); p.lineTo(4, 2); p.closePath();
        g2.setColor(Color.WHITE);
        g2.fill(p);
        g2.setTransform(old);
    }

    private static Color mix(Color a, Color b, double t) {
        return new Color((int) (a.getRed() + (b.getRed() - a.getRed()) * t),
                         (int) (a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                         (int) (a.getBlue() + (b.getBlue() - a.getBlue()) * t));
    }

    private static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }
}
