package view.util;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.util.Arrays;
import java.util.prefs.Preferences;
import javax.swing.UIManager;

/**
 * Theme
 * -----
 * The SmartShip colour palette and fonts. Every panel reads its colours from
 * here, so the look of the whole app (and light / dark mode) is controlled in
 * this one file.
 *
 * Palette: slate greys with a burnt-orange "Ember" accent. Other ready-made
 * accents (blue, indigo, midnight, teal, plum) are listed in ACCENTS – change
 * the word in PALETTE to switch.
 *
 * Switching mode: call Theme.setDark(true/false) and rebuild the screen
 * (AppShell does this for the sun / moon button). The choice is remembered
 * between runs.
 */
public final class Theme {

    private Theme() {}

    private static final Preferences PREFS = Preferences.userNodeForPackage(Theme.class);
    private static boolean dark;

    // ---- Brand ----
    public static Color PRIMARY;        // accent: hover, focus rings, links
    public static Color PRIMARY_DARK;   // main buttons, selected menu item
    public static Color PRIMARY_LIGHT;  // pale tint behind icons and selected chips
    public static Color ON_PRIMARY;     // text on PRIMARY_DARK

    // ---- Surfaces ----
    public static Color INK;            // login gradient start
    public static Color SIDEBAR;
    public static Color BACKGROUND;
    public static Color CARD;
    public static Color BORDER;
    public static Color BORDER_STRONG;  // hovered outlines
    public static Color ROW_ALT;        // subtle panels inside cards
    public static Color FIELD_FILL;     // search boxes, read-only fields
    public static Color HOVER;          // hovered menu items / cards
    public static Color SELECTION;      // selected table / list row
    public static Color HERO;           // "Hello, …" banner
    public static Color INFO_BG;        // info banners
    public static Color WARM_BG;        // the parcel box on Shipping rates
    public static Color DANGER_BG;      // "Cancelled" box on the timeline
    public static Color DISABLED_FILL;
    public static Color SCROLL_THUMB, SCROLL_THUMB_HOVER;

    // ---- Text ----
    public static Color TEXT;
    public static Color TEXT_MUTED;
    public static Color TEXT_FAINT;     // placeholders, disabled text
    public static Color ICON_MUTED;
    public static Color ON_DARK;
    public static Color ON_DARK_MUTED;

    // ---- Feedback ----
    public static Color SUCCESS, WARNING, DANGER, INFO, PURPLE, TEAL;


    public static boolean isDark() { return dark; }

    /** Switches between light and dark colours. Rebuild the screen afterwards. */
    public static void setDark(boolean on) { setDark(on, true); }

    private static void setDark(boolean on, boolean save) {
        dark = on;
        if (on) dark(); else light();
        applyAccent(on);
        applyToSwingDefaults();
        if (save) PREFS.putBoolean("darkMode", on);
    }

    private static Color c(int hex) { return new Color(hex); }

    /** Which accent palette to use. Change this one word to re-colour the whole app. */
    public static String PALETTE = System.getProperty("smartship.palette", "ember");

    /**
     * Accent palettes: {PRIMARY, PRIMARY_DARK, PRIMARY_LIGHT, HERO, INK, ON_DARK_MUTED, ON_PRIMARY}
     * for light mode, then the same seven for dark mode.
     */
    private static final java.util.Map<String, int[]> ACCENTS = java.util.Map.of(
        "blue",     new int[]{0x2563EB, 0x1D4ED8, 0xEAF1FF, 0xE6EEFD, 0x0F1E3D, 0xC3D3F2, 0xFFFFFF,
                              0x60A5FA, 0x3B82F6, 0x1C2E52, 0x16233D, 0x070D1A, 0xBFD0EE, 0xFFFFFF},
        "indigo",   new int[]{0x5B50E8, 0x4A3FD6, 0xEFEEFF, 0xECEAFE, 0x1C1848, 0xCBC7F7, 0xFFFFFF,
                              0x9D97FA, 0x7468F2, 0x26234F, 0x1C1A3C, 0x0C0A22, 0xCBC7F7, 0xFFFFFF},
        "midnight", new int[]{0xC27A12, 0x1E2A44, 0xF6EFE2, 0xF5EBD9, 0x141C30, 0xE8D5B0, 0xFFFFFF,
                              0xF2B544, 0xEDA83A, 0x33291A, 0x241E15, 0x0A0E18, 0xE8D5B0, 0x1A1204},
        "teal",     new int[]{0x0E8C82, 0x0B6F67, 0xE5F4F2, 0xE1F0EE, 0x0B2B29, 0xB7DDD7, 0xFFFFFF,
                              0x3CCFBE, 0x16A898, 0x103330, 0x0F2928, 0x051716, 0xB7DDD7, 0xFFFFFF},
        "ember",    new int[]{0xE0611A, 0xC4500F, 0xFFF0E6, 0xFCE9DC, 0x1F1712, 0xF2CDB3, 0xFFFFFF,
                              0xFB9A5B, 0xF07A2E, 0x3A2416, 0x2A1D14, 0x120C08, 0xF2CDB3, 0xFFFFFF},
        "plum",     new int[]{0x8E3A8A, 0x732E70, 0xF8ECF7, 0xF4E6F3, 0x2A1029, 0xE3C3E1, 0xFFFFFF,
                              0xDC8AD6, 0xC160BA, 0x3A1E39, 0x2B1A2A, 0x140814, 0xE3C3E1, 0xFFFFFF}
    );

    private static void applyAccent(boolean dark) {
        int[] a = ACCENTS.getOrDefault(PALETTE, ACCENTS.get("blue"));
        int o = dark ? 7 : 0;
        PRIMARY       = c(a[o]);
        PRIMARY_DARK  = c(a[o + 1]);
        PRIMARY_LIGHT = c(a[o + 2]);
        HERO          = c(a[o + 3]);
        INK           = c(a[o + 4]);
        ON_DARK_MUTED = c(a[o + 5]);
        ON_PRIMARY    = c(a[o + 6]);
        SELECTION     = PRIMARY_LIGHT;
    }

    private static void light() {
        PRIMARY       = c(0x2563EB);
        PRIMARY_DARK  = c(0x1D4ED8);
        PRIMARY_LIGHT = c(0xEAF1FF);
        ON_PRIMARY    = Color.WHITE;

        INK           = c(0x0F1E3D);
        SIDEBAR       = Color.WHITE;
        BACKGROUND    = c(0xF4F6FA);
        CARD          = Color.WHITE;
        BORDER        = c(0xE2E8F0);
        BORDER_STRONG = c(0xC5CFDC);
        ROW_ALT       = c(0xF6F8FB);
        FIELD_FILL    = c(0xF3F6FA);
        HOVER         = c(0xF1F5F9);
        SELECTION     = c(0xEAF1FF);
        HERO          = c(0xE6EEFD);
        INFO_BG       = c(0xE8F1FD);
        WARM_BG       = c(0xFDF3E4);
        DANGER_BG     = c(0xFDECEC);
        DISABLED_FILL = c(0xE5E9F0);
        SCROLL_THUMB  = c(0xCBD3DE);
        SCROLL_THUMB_HOVER = c(0x94A3B8);

        TEXT          = c(0x0F172A);
        TEXT_MUTED    = c(0x64748B);
        TEXT_FAINT    = c(0x9AA6B6);
        ICON_MUTED    = c(0x5B6B80);
        ON_DARK       = Color.WHITE;
        ON_DARK_MUTED = c(0xC3D3F2);

        SUCCESS = c(0x15803D);
        WARNING = c(0xA16207);
        DANGER  = c(0xC62828);
        INFO    = c(0x1E5AA8);
        PURPLE  = c(0x6D28D9);
        TEAL    = c(0x0E7490);
    }

    private static void dark() {
        PRIMARY       = c(0x60A5FA);
        PRIMARY_DARK  = c(0x3B82F6);
        PRIMARY_LIGHT = c(0x1C2E52);
        ON_PRIMARY    = Color.WHITE;

        INK           = c(0x070D1A);
        SIDEBAR       = c(0x0F1626);
        BACKGROUND    = c(0x0B111D);
        CARD          = c(0x141D2E);
        BORDER        = c(0x26324A);
        BORDER_STRONG = c(0x3D4C68);
        ROW_ALT       = c(0x182235);
        FIELD_FILL    = c(0x101828);
        HOVER         = c(0x1B2740);
        SELECTION     = c(0x1C2E52);
        HERO          = c(0x16233D);
        INFO_BG       = c(0x152A48);
        WARM_BG       = c(0x2E2416);
        DANGER_BG     = c(0x3A1C1F);
        DISABLED_FILL = c(0x222D42);
        SCROLL_THUMB  = c(0x334058);
        SCROLL_THUMB_HOVER = c(0x506080);

        TEXT          = c(0xE2E8F0);
        TEXT_MUTED    = c(0x94A3B8);
        TEXT_FAINT    = c(0x64748B);
        ICON_MUTED    = c(0x94A3B8);
        ON_DARK       = Color.WHITE;
        ON_DARK_MUTED = c(0xBFD0EE);

        SUCCESS = c(0x4ADE80);
        WARNING = c(0xFACC15);
        DANGER  = c(0xEF5350);
        INFO    = c(0x7CB4FC);
        PURPLE  = c(0xA78BFA);
        TEAL    = c(0x2DD4BF);
    }

    /** Colours for the standard Swing pieces we don't paint ourselves (message boxes, menus, tooltips). */
    private static void applyToSwingDefaults() {
        UIManager.put("OptionPane.background", CARD);
        UIManager.put("Panel.background", CARD);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("PopupMenu.background", CARD);
        UIManager.put("PopupMenu.border", javax.swing.BorderFactory.createLineBorder(BORDER));
        UIManager.put("MenuItem.background", CARD);
        UIManager.put("MenuItem.foreground", TEXT);
        UIManager.put("MenuItem.selectionBackground", SELECTION);
        UIManager.put("MenuItem.selectionForeground", TEXT);
        UIManager.put("Separator.foreground", BORDER);
        UIManager.put("ToolTip.background", CARD);
        UIManager.put("ToolTip.foreground", TEXT);
        UIManager.put("ToolTip.border", javax.swing.BorderFactory.createLineBorder(BORDER));
        UIManager.put("TextArea.background", CARD);
        UIManager.put("TextArea.foreground", TEXT);
        UIManager.put("TextPane.background", CARD);
        UIManager.put("EditorPane.background", CARD);
        UIManager.put("List.background", CARD);
        UIManager.put("List.foreground", TEXT);
        UIManager.put("Viewport.background", CARD);
        UIManager.put("ScrollPane.background", CARD);
        UIManager.put("CheckBox.background", CARD);
        UIManager.put("CheckBox.foreground", TEXT);
        UIManager.put("RadioButton.background", CARD);
        UIManager.put("RadioButton.foreground", TEXT);
        UIManager.put("Spinner.background", CARD);
        UIManager.put("FormattedTextField.background", CARD);
        UIManager.put("FormattedTextField.foreground", TEXT);
        UIManager.put("TextField.background", CARD);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("PasswordField.background", CARD);
        UIManager.put("PasswordField.foreground", TEXT);
        UIManager.put("Table.background", CARD);
        UIManager.put("Table.foreground", TEXT);
        for (String k : new String[]{"TextArea", "TextField", "PasswordField", "FormattedTextField", "TextPane", "EditorPane"}) {
            UIManager.put(k + ".caretForeground", TEXT);
            UIManager.put(k + ".selectionBackground", alpha(PRIMARY, 70));
            UIManager.put(k + ".selectionForeground", TEXT);
        }
    }

    /** A slightly lighter version of a colour (for hover states). */
    public static Color lighter(Color c, double amount) {
        return new Color((int) (c.getRed() + (255 - c.getRed()) * amount),
                         (int) (c.getGreen() + (255 - c.getGreen()) * amount),
                         (int) (c.getBlue() + (255 - c.getBlue()) * amount));
    }

    /** "#1D4ED8" – for colours inside HTML labels. */
    public static String hex(Color c) { return String.format("#%02x%02x%02x", c.getRed(), c.getGreen(), c.getBlue()); }

    /** The same colour, see-through (alpha 0–255). */
    public static Color alpha(Color c, int a) { return new Color(c.getRed(), c.getGreen(), c.getBlue(), a); }

    // =====================================================================
    // Rounded shapes
    // =====================================================================

    /** Fills a rounded rectangle covering exactly the given area. */
    public static void fillRound(Graphics2D g2, double x, double y, double w, double h, double arc) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.fill(new RoundRectangle2D.Double(x, y, w, h, arc, arc));
    }

    /**
     * Draws a 1px rounded outline just inside the given area. Drawing it on the
     * very edge (the old way) let Windows' 125%/150% display scaling clip half of
     * the left and top lines, which made boxes look cut off.
     */
    public static void strokeRound(Graphics2D g2, double x, double y, double w, double h, double arc) {
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Double(x + 0.5, y + 0.5, w - 1, h - 1, arc, arc));
    }

    // =====================================================================
    // Fonts
    // =====================================================================
    // Segoe UI on Windows (Inter / Helvetica / Arial elsewhere). Headings use the
    // Semibold face when it exists – Windows' "bold" Segoe looks heavy and blocky.
    private static final java.util.List<String> INSTALLED = Arrays.asList(
            GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames());
    private static final String FAMILY = pickFamily();
    private static final String SEMIBOLD = pick("Segoe UI Semibold", "Inter SemiBold");

    /** Every size in the app is multiplied by this, so the whole type scale can be tuned in one place. */
    private static final float SCALE = 0.93f;

    private static String pickFamily() {
        String f = pick("Segoe UI", "Inter", "Helvetica Neue", "Arial");
        return f == null ? Font.SANS_SERIF : f;
    }

    private static String pick(String... wanted) {
        for (String w : wanted) if (INSTALLED.contains(w)) return w;
        return null;
    }

    public static Font font(int style, int size) {
        Font base = (style == Font.BOLD && SEMIBOLD != null) ? new Font(SEMIBOLD, Font.PLAIN, size)
                                                             : new Font(FAMILY, style, size);
        return base.deriveFont(Math.round(size * SCALE * 2) / 2f);   // keep half-point steps for crisp text
    }
    public static Font regular(int size)        { return font(Font.PLAIN, size); }
    public static Font bold(int size)           { return font(Font.BOLD, size); }
    public static Font mono(int size)           { return new Font(Font.MONOSPACED, Font.PLAIN, size); }

    /**
     * Uses the same text smoothing as Windows (ClearType) in custom-painted
     * components, so painted text matches normal labels instead of looking blurry.
     */
    public static void textHints(Graphics2D g2) {
        Object hints = Toolkit.getDefaultToolkit().getDesktopProperty("awt.font.desktophints");
        if (hints instanceof java.util.Map<?, ?> m) g2.addRenderingHints(m);
        else g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }

    /** Badge colours for each shipment / payment / ticket status. */
    public static Color statusColor(String status) {
        if (status == null) return TEXT_MUTED;
        switch (status.trim().toLowerCase()) {
            case "pending": case "open": case "unpaid": case "awaiting arrival":
                return WARNING;
            case "received": case "processing": case "answered": case "arrived":
                return INFO;
            case "processed": case "ready for pickup": case "on route":
                return PURPLE;
            case "paid": case "completed": case "delivered": case "active": case "available":
            case "closed": case "collected":
                return SUCCESS;
            case "in transit":
                return TEAL;
            case "cancelled": case "suspended": case "inactive": case "off duty": case "void":
                return DANGER;
            default:
                return TEXT_MUTED;
        }
    }

    // Runs last, after every field above (palettes, fonts) has been set up.
    static { setDark(PREFS.getBoolean("darkMode", false), false); }
}
