package view;

import model.*;
import view.panel.*;
import view.util.ChangePasswordDialog;
import view.util.Icons;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * AppShell
 * --------
 * The frame around every page once someone is logged in:
 *
 *   ┌──────────────┬───────────────────────────────────────────┐
 *   │ logo         │ Customer portal / Overview        (SC) ▾  │
 *   │ account card ├───────────────────────────────────────────┤
 *   │ ● Overview   │                                           │
 *   │   Packages   │              the current page             │
 *   │   …          │                                           │
 *   │ Sign out     │                                           │
 *   └──────────────┴───────────────────────────────────────────┘
 *
 * Each role gets its own menu (see menuFor). The page itself is still its own
 * panel class in view.panel – the shell only adds navigation around it.
 */
public class AppShell extends JPanel {

    /** One menu entry: label, icon, the page class it opens, and how to build that page. */
    private record NavItem(String label, String icon, Class<?> page, Supplier<JComponent> open) {}

    private final SmartShipMainFrame frame;
    private final Object user;

    private NavItem active;

    public AppShell(SmartShipMainFrame frame, Object user, JComponent page) {
        this.frame = frame;
        this.user = user;
        setLayout(new BorderLayout());
        setBackground(Theme.BACKGROUND);

        List<NavItem> menu = menuFor(user);
        active = menu.stream().filter(n -> n.page() == page.getClass()).findFirst().orElse(null);

        add(buildSidebar(menu, active), BorderLayout.WEST);

        JPanel main = new JPanel(new BorderLayout());
        main.setBackground(Theme.BACKGROUND);
        Object t = page.getClientProperty("pageTitle");
        String pageName = active != null ? active.label() : (t == null ? "" : t.toString());
        main.add(buildTopBar(pageName), BorderLayout.NORTH);
        main.add(page, BorderLayout.CENTER);
        add(main, BorderLayout.CENTER);
    }

    // =====================================================================
    // Menus for each role
    // =====================================================================

    private List<NavItem> menuFor(Object u) {
        SmartShipMainFrame f = frame;
        List<NavItem> m = new ArrayList<>();
        if (u instanceof Customer c) {
            m.add(new NavItem("Overview", "grid", CustomerDashboardPanel.class, () -> new CustomerDashboardPanel(f, c)));
            m.add(new NavItem("My packages", "box", CustomerViewShipmentsPanel.class, () -> new CustomerViewShipmentsPanel(f, c)));
            m.add(new NavItem("Create shipment", "plus", CustomerCreateShipmentPanel.class, () -> new CustomerCreateShipmentPanel(f, c)));
            m.add(new NavItem("Pre-alerts", "bell", CustomerPreAlertPanel.class, () -> new CustomerPreAlertPanel(f, c)));
            m.add(new NavItem("Invoices", "doc", CustomerInvoicePanel.class, () -> new CustomerInvoicePanel(f, c)));
            m.add(new NavItem("Payment history", "card", CustomerPaymentPanel.class, () -> new CustomerPaymentPanel(f, c)));
            m.add(new NavItem("Store credit", "wallet", CustomerCreditPanel.class, () -> new CustomerCreditPanel(f, c)));
            m.add(new NavItem("Support", "chat", CustomerSupportPanel.class, () -> new CustomerSupportPanel(f, c)));
            m.add(new NavItem("Shipping rates", "calc", CustomerRatesPanel.class, () -> new CustomerRatesPanel(f, c)));
            m.add(new NavItem("Account settings", "user", CustomerProfilePanel.class, () -> new CustomerProfilePanel(f, c)));
        } else if (u instanceof Clerk c) {
            m.add(new NavItem("Overview", "grid", ClerkDashboardPanel.class, () -> new ClerkDashboardPanel(f, c)));
            m.add(new NavItem("Process shipments", "warehouse", ClerkManageShipmentPanel.class, () -> new ClerkManageShipmentPanel(f, c)));
            m.add(new NavItem("Take payments", "card", ClerkManagePaymentPanel.class, () -> new ClerkManagePaymentPanel(f, c)));
            m.add(new NavItem("Invoices", "doc", ClerkInvoicePanel.class, () -> new ClerkInvoicePanel(f, c)));
            m.add(new NavItem("Dispatch & track", "truck", ClerkTrackShipmentPanel.class, () -> new ClerkTrackShipmentPanel(f, c)));
            m.add(new NavItem("Customer accounts", "users", ClerkCustomersPanel.class, () -> new ClerkCustomersPanel(f, c)));
            m.add(new NavItem("Support tickets", "chat", SupportTicketsPanel.class,
                    () -> new SupportTicketsPanel(f, c.getName(), () -> f.goHome(c))));
        } else if (u instanceof Manager mg) {
            m.add(new NavItem("Overview", "grid", ManagerDashboardPanel.class, () -> new ManagerDashboardPanel(f, mg)));
            m.add(new NavItem("Operations", "chart", ManagerOverviewPanel.class, () -> new ManagerOverviewPanel(f, mg)));
            m.add(new NavItem("Shipments", "box", ManagerShipmentsPanel.class, () -> new ManagerShipmentsPanel(f, mg)));
            m.add(new NavItem("Drivers & vehicles", "truck", ManagerDriversPanel.class, () -> new ManagerDriversPanel(f, mg)));
            m.add(new NavItem("Users & accounts", "users", ManagerUsersPanel.class, () -> new ManagerUsersPanel(f, mg)));
            m.add(new NavItem("Reports", "calc", ManagerReportsPanel.class, () -> new ManagerReportsPanel(f, mg)));
            m.add(new NavItem("Support tickets", "chat", SupportTicketsPanel.class,
                    () -> new SupportTicketsPanel(f, mg.getName() + " (Manager)", () -> f.goHome(mg))));
            m.add(new NavItem("Settings", "settings", ManagerSettingsPanel.class, () -> new ManagerSettingsPanel(f, mg)));
        } else if (u instanceof Driver d) {
            m.add(new NavItem("My deliveries", "truck", DriverDashboardPanel.class, () -> new DriverDashboardPanel(f, d)));
        }
        return m;
    }

    private String portalName() {
        if (user instanceof Customer) return "Customer portal";
        if (user instanceof Clerk) return "Clerk portal";
        if (user instanceof Manager) return "Manager portal";
        return "Driver portal";
    }

    private String displayName() {
        if (user instanceof Customer c) return c.getUsername();
        if (user instanceof Clerk c) return c.getName();
        if (user instanceof Manager m) return m.getName();
        if (user instanceof Driver d) return d.getFullName();
        return "";
    }

    private String[] accountCard() {
        if (user instanceof Customer c) return new String[]{"Your shipping account", c.getAccountNumber()};
        if (user instanceof Clerk c)    return new String[]{"Clerk account", c.getClerkId()};
        if (user instanceof Manager m)  return new String[]{"Manager account", m.getManagerId()};
        if (user instanceof Driver d)   return new String[]{"Driver licence", d.getLicenseNumber()};
        return new String[]{"", ""};
    }

    /** A customer without an address can only use Account settings until it's added. */
    private boolean locked(NavItem item) {
        return user instanceof Customer c && !c.hasAddress() && item.page() != CustomerProfilePanel.class;
    }

    // =====================================================================
    // Sidebar
    // =====================================================================

    private JComponent buildSidebar(List<NavItem> menu, NavItem active) {
        JPanel side = new JPanel(new BorderLayout());
        side.setBackground(Theme.SIDEBAR);
        side.setPreferredSize(new Dimension(262, 0));
        side.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 0, 1, Theme.BORDER),
                new EmptyBorder(24, 18, 18, 18)));

        // logo
        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel logo = new JLabel("<html><span style='font-weight:normal;color:" + Theme.hex(Theme.TEXT_MUTED) + "'>Smart</span>"
                + "<span style='color:" + Theme.hex(Theme.isDark() ? Theme.PRIMARY : Theme.PRIMARY_DARK) + "'>Ship</span></html>");
        logo.setFont(Theme.bold(26));
        logo.setBorder(new EmptyBorder(0, 10, 20, 0));
        logo.setAlignmentX(LEFT_ALIGNMENT);
        top.add(logo);

        // account card
        String[] acct = accountCard();
        UI.RoundedPanel card = new UI.RoundedPanel(14, Theme.ROW_ALT, Theme.BORDER);
        card.setLayout(new GridLayout(2, 1, 0, 4));
        card.setBorder(new EmptyBorder(14, 18, 14, 18));
        card.setAlignmentX(LEFT_ALIGNMENT);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
        card.add(UI.muted(acct[0]));
        JLabel num = new JLabel(acct[1]);
        num.setFont(Theme.bold(17));
        num.setForeground(Theme.TEXT);
        card.add(num);
        top.add(card);
        top.add(Box.createVerticalStrut(22));

        JPanel nav = new JPanel();
        nav.setOpaque(false);
        nav.setLayout(new BoxLayout(nav, BoxLayout.Y_AXIS));
        for (NavItem item : menu) {
            nav.add(navButton(item.label(), item.icon(), item == active, locked(item), () -> frame.switchPanel(item.open().get())));
            nav.add(Box.createVerticalStrut(4));
        }
        JPanel navWrap = new JPanel(new BorderLayout());
        navWrap.setOpaque(false);
        navWrap.add(top, BorderLayout.NORTH);
        navWrap.add(nav, BorderLayout.CENTER);

        JScrollPane sp = new JScrollPane(navWrap, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.getViewport().setBackground(Theme.SIDEBAR);
        side.add(sp, BorderLayout.CENTER);

        // bottom links
        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        bottom.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER), new EmptyBorder(12, 0, 0, 0)));
        if (user instanceof Customer c) {
            bottom.add(navButton("Contact support", "help", false, locked(menu.get(0)),
                    () -> frame.switchPanel(new CustomerSupportPanel(frame, c))));
        } else {
            bottom.add(navButton("Change password", "key", false, false, this::changePassword));
        }
        bottom.add(Box.createVerticalStrut(4));
        bottom.add(navButton("Sign out", "logout", false, false, this::signOut));
        side.add(bottom, BorderLayout.SOUTH);
        return side;
    }

    private JComponent navButton(String text, String icon, boolean selected, boolean disabled, Runnable action) {
        UI.RoundedPanel b = new UI.RoundedPanel(46, selected ? Theme.PRIMARY_DARK : new Color(0, 0, 0, 0), null);
        b.setLayout(new BorderLayout(14, 0));
        b.setBorder(new EmptyBorder(11, 16, 11, 16));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        b.setAlignmentX(LEFT_ALIGNMENT);
        Color fg = selected ? Theme.ON_PRIMARY : disabled ? Theme.TEXT_FAINT : Theme.TEXT;
        b.add(new JLabel(Icons.get(icon, 20, selected ? Theme.ON_PRIMARY : disabled ? fg : Theme.ICON_MUTED)), BorderLayout.WEST);
        JLabel l = new JLabel(text);
        l.setFont(selected ? Theme.bold(15) : Theme.regular(15));
        l.setForeground(fg);
        b.add(l, BorderLayout.CENTER);
        if (!disabled) {
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { if (!selected) b.setFill(Theme.HOVER); }
                @Override public void mouseExited(MouseEvent e)  { if (!selected) b.setFill(new Color(0, 0, 0, 0)); }
                @Override public void mouseClicked(MouseEvent e) { action.run(); }
            });
        } else {
            b.setToolTipText("Add your address first");
        }
        return b;
    }

    // =====================================================================
    // Top bar: breadcrumb + user menu
    // =====================================================================

    private JComponent buildTopBar(String pageName) {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(Theme.BACKGROUND);
        bar.setBorder(new EmptyBorder(18, 30, 10, 30));

        JLabel crumb = new JLabel("<html><span style='color:" + Theme.hex(Theme.TEXT_MUTED) + "'>" + portalName() + "</span>"
                + "<span style='color:" + Theme.hex(Theme.TEXT_FAINT) + "'>&nbsp;&nbsp;/&nbsp;&nbsp;</span>"
                + "<span style='color:" + Theme.hex(Theme.TEXT) + "'>" + pageName + "</span></html>");
        crumb.setFont(Theme.regular(16));
        bar.add(crumb, BorderLayout.WEST);

        UI.RoundedPanel chip = new UI.RoundedPanel(44, Theme.CARD, Theme.BORDER);
        chip.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 0));
        chip.setBorder(new EmptyBorder(5, 6, 5, 8));
        chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        chip.add(UI.avatar(displayName(), 34));
        String first = displayName().contains(" ") ? displayName().substring(0, displayName().indexOf(' ')) : displayName();
        JLabel name = new JLabel(first);
        name.setFont(Theme.regular(15));
        name.setForeground(Theme.TEXT);
        chip.add(name);
        chip.add(new JLabel(Icons.get("down", 16, Theme.TEXT)));

        JPopupMenu menu = new JPopupMenu();
        if (user instanceof Customer c) {
            JMenuItem settings = new JMenuItem("Account settings");
            settings.addActionListener(e -> frame.switchPanel(new CustomerProfilePanel(frame, c)));
            menu.add(settings);
        } else {
            JMenuItem pw = new JMenuItem("Change password");
            pw.addActionListener(e -> changePassword());
            menu.add(pw);
        }
        JMenuItem out = new JMenuItem("Sign out");
        out.addActionListener(e -> signOut());
        menu.addSeparator();
        menu.add(out);
        chip.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { menu.show(chip, 0, chip.getHeight() + 4); }
        });

        JPanel right = new JPanel(new GridBagLayout());
        right.setOpaque(false);
        GridBagConstraints gc = new GridBagConstraints();
        gc.insets = new Insets(0, 0, 0, 12);
        right.add(themeToggle(), gc);
        right.add(chip);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    // =====================================================================

    /** Round sun / moon button that switches between light and dark mode. */
    private JComponent themeToggle() {
        boolean darkNow = Theme.isDark();
        UI.RoundedPanel b = new UI.RoundedPanel(44, Theme.CARD, Theme.BORDER);
        b.setLayout(new GridBagLayout());
        b.setPreferredSize(new Dimension(44, 44));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setToolTipText(darkNow ? "Switch to light mode" : "Switch to dark mode");
        b.add(new JLabel(Icons.get(darkNow ? "sun" : "moon", 20, Theme.TEXT)));
        b.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { b.setFill(Theme.HOVER); }
            @Override public void mouseExited(MouseEvent e)  { b.setFill(Theme.CARD); }
            @Override public void mouseClicked(MouseEvent e) { switchTheme(); }
        });
        return b;
    }

    /** Flips light/dark and rebuilds the current page so every colour is redrawn. */
    private void switchTheme() {
        Theme.setDark(!Theme.isDark());
        frame.getContentPane().setBackground(Theme.BACKGROUND);
        if (active != null) frame.switchPanel(active.open().get());
        else frame.goHome(user);
    }

    private void signOut() {
        if (UI.confirm(this, "Sign out of SmartShip?")) frame.logout();
    }

    private void changePassword() {
        ChangePasswordDialog.show(this, false, (cur, nw) -> {
            if (user instanceof Clerk c)   return frame.getUserController().changeClerkPassword(c, cur, nw);
            if (user instanceof Manager m) return frame.getUserController().changeManagerPassword(m, cur, nw);
            if (user instanceof Driver d)  return frame.getDriverController().changePassword(d, cur, nw);
            if (user instanceof Customer c) return frame.getCustomerController().changePassword(c, cur, nw);
            return null;
        });
    }
}
