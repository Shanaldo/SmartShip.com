package view.panel;

import controller.CustomerController;
import model.AuthorizedPickup;
import model.Customer;
import util.Format;
import view.SmartShipMainFrame;
import view.util.ChangePasswordDialog;
import view.util.Icons;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * CustomerProfilePanel  ("Account settings")
 * --------------------
 * Left: a summary card (avatar, account number, status, contact details).
 * Right: tabs for Personal info, Address, Security and Authorized pickup.
 *
 * On a customer's first login (no address yet) only the Address tab can be
 * used, and the rest of the app unlocks once it is saved.
 */
public class CustomerProfilePanel extends JPanel {

    public enum Tab { PERSONAL, ADDRESS, SECURITY, PICKUP }

    private static final String[] RELATIONSHIPS = {"Spouse / Partner", "Parent", "Child", "Sibling", "Relative", "Friend", "Co-worker", "Other"};

    private final SmartShipMainFrame frame;
    private final CustomerController controller;
    private final Customer customer;
    private boolean forceAddress;

    private final JTabbedPane tabs = UI.tabs();
    private final JPanel summaryHolder = new JPanel(new BorderLayout()) {
        @Override public Dimension getPreferredSize() {   // fixed width, natural height
            return new Dimension(340, super.getPreferredSize().height);
        }
    };

    // personal
    private final JTextField firstName = UI.field(null), lastName = UI.field(null);
    private final JTextField phone = UI.field("876-555-1234"), email = UI.field(null), trn = UI.field(null);
    private final JComboBox<String> pickup = UI.combo(CustomerController.PICKUP_LOCATIONS, "Choose a pickup branch");
    // address
    private final JTextField addr1 = UI.field("Street and number"), addr2 = UI.field("Apartment, district (optional)");
    private final JTextField city = UI.field("e.g. Kingston"), state = UI.field("Only outside Jamaica");
    private final JTextField postal = UI.field("Optional"), country = UI.field("Jamaica");
    // pickup people
    private final DefaultTableModel pickupModel = UI.model("Name", "Phone", "Relationship");
    private final JTable pickupTable = UI.table(pickupModel, "users|Nobody added yet|Add someone who may collect packages for you.");
    private final List<AuthorizedPickup> pickupRows = new ArrayList<>();

    public CustomerProfilePanel(SmartShipMainFrame frame, Customer customer) {
        this(frame, customer, Tab.PERSONAL, false);
    }

    public CustomerProfilePanel(SmartShipMainFrame frame, Customer customer, Tab start, boolean forceAddress) {
        this.frame = frame;
        this.controller = frame.getCustomerController();
        this.customer = customer;
        this.forceAddress = forceAddress;
        setLayout(new BorderLayout());

        tabs.addTab("Personal info", Icons.get("user", 18, Theme.PRIMARY_DARK), buildPersonal());
        tabs.addTab("Address", Icons.get("pin", 18, Theme.PRIMARY_DARK), buildAddress());
        tabs.addTab("Security", Icons.get("shield", 18, Theme.PRIMARY_DARK), buildSecurity());
        tabs.addTab("Authorized pickup", Icons.get("users", 18, Theme.PRIMARY_DARK), buildPickup());
        tabs.setSelectedIndex(start.ordinal());
        if (forceAddress) {
            tabs.setSelectedIndex(Tab.ADDRESS.ordinal());
            for (int i = 0; i < tabs.getTabCount(); i++) tabs.setEnabledAt(i, i == Tab.ADDRESS.ordinal());
        }

        JPanel right = UI.card(new BorderLayout());
        right.setBorder(new EmptyBorder(8, 18, 18, 18));
        right.add(tabs);

        summaryHolder.setOpaque(false);

        JPanel content = new JPanel(new BorderLayout(22, 0));
        content.setOpaque(false);
        content.add(summaryHolder, BorderLayout.WEST);
        content.add(right, BorderLayout.CENTER);

        String subtitle = forceAddress ? "Add your address to finish setting up your account."
                                       : "Manage your account information and settings.";
        // the whole page scrolls, so the summary card and the longer tabs are never cut off
        add(UI.scrollingPage(UI.header("My Profile", subtitle), content), BorderLayout.CENTER);
        fill();
    }

    // ---------------- Left summary card ----------------
    private JComponent buildSummary() {
        JPanel card = UI.card(new BorderLayout(0, 18));
        card.setBorder(new EmptyBorder(26, 22, 22, 22));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JComponent av = UI.avatar(customer.getUsername(), 86);
        av.setMaximumSize(new Dimension(86, 86));
        JLabel name = new JLabel(customer.getUsername());
        name.setFont(Theme.bold(19));
        name.setForeground(Theme.TEXT);
        UI.RoundedPanel acct = new UI.RoundedPanel(10, Theme.PRIMARY_LIGHT, null);
        acct.setLayout(new FlowLayout(FlowLayout.CENTER, 6, 4));
        JLabel acctText = new JLabel(customer.getAccountNumber(), Icons.get("id", 16, Theme.PRIMARY_DARK), SwingConstants.LEFT);
        acctText.setFont(Theme.bold(13));
        acctText.setForeground(Theme.PRIMARY_DARK);
        acct.add(acctText);
        acct.setMaximumSize(acct.getPreferredSize());
        for (JComponent c : new JComponent[]{av, name, acct}) {
            c.setAlignmentX(CENTER_ALIGNMENT);
            top.add(c);
            top.add(Box.createVerticalStrut(10));
        }

        JPanel details = new JPanel(new GridLayout(0, 1, 0, 10));
        details.setOpaque(false);
        JLabel dt = UI.title("Account details");
        dt.setFont(Theme.bold(15));
        details.add(dt);
        details.add(detailItem("checkCircle", "Status", customer.getStatus()));
        details.add(detailItem("id", "TRN", customer.getTrn()));
        details.add(detailItem("mail", "Email", customer.getEmail()));
        details.add(detailItem("phone", "Phone", customer.getPhone()));
        details.add(detailItem("pin", "Pickup branch", customer.getPickupLocation() == null || customer.getPickupLocation().isBlank()
                ? "Not chosen yet" : customer.getPickupLocation()));

        card.add(top, BorderLayout.NORTH);
        card.add(details, BorderLayout.CENTER);
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(card, BorderLayout.NORTH);
        return wrap;
    }

    private static JComponent detailItem(String icon, String label, String value) {
        UI.RoundedPanel p = new UI.RoundedPanel(12, Theme.CARD, Theme.BORDER);
        p.setLayout(new BorderLayout(12, 0));
        p.setBorder(new EmptyBorder(10, 14, 10, 14));
        boolean ok = "Status".equals(label) && isActiveStatus(value);
        p.add(new JLabel(Icons.get(icon, 18, ok ? Theme.SUCCESS : Theme.PRIMARY_DARK)), BorderLayout.WEST);
        JPanel text = new JPanel(new GridLayout(2, 1));
        text.setOpaque(false);
        text.add(UI.muted(label));
        JLabel v = new JLabel(value);
        v.setFont(Theme.regular(14));
        v.setForeground("Status".equals(label) ? Theme.statusColor(value) : Theme.TEXT);
        text.add(v);
        p.add(text, BorderLayout.CENTER);
        return p;
    }

    private static boolean isActiveStatus(String status) { return "Active".equalsIgnoreCase(status); }

    private void fill() {
        String name = customer.getUsername();
        int sp = name.indexOf(' ');
        firstName.setText(sp > 0 ? name.substring(0, sp) : name);
        lastName.setText(sp > 0 ? name.substring(sp + 1) : "");
        phone.setText(customer.getPhone());
        email.setText(customer.getEmail());
        trn.setText(customer.getTrn());
        if (customer.getPickupLocation() != null && !customer.getPickupLocation().isBlank()) {
            pickup.setSelectedItem(customer.getPickupLocation());
        } else {
            pickup.setSelectedIndex(-1);
        }
        String[] a = customer.getAddressLines();
        addr1.setText(a[0]); addr2.setText(a[1]); city.setText(a[2]);
        state.setText(a[3]); postal.setText(a[4]);
        country.setText(a[5].isEmpty() ? "Jamaica" : a[5]);

        summaryHolder.removeAll();
        summaryHolder.add(buildSummary());
        summaryHolder.revalidate();
        summaryHolder.repaint();
    }

    private static JPanel tabBody(JComponent... sections) {
        JPanel col = new JPanel();
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.setBorder(new EmptyBorder(18, 0, 0, 0));
        for (JComponent s : sections) {
            s.setAlignmentX(LEFT_ALIGNMENT);
            col.add(s);
            col.add(Box.createVerticalStrut(16));
        }
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setOpaque(false);
        wrap.add(col, BorderLayout.NORTH);
        return wrap;   // no inner scrollbar: the whole page scrolls instead
    }

    // ---------------- Personal ----------------
    private JComponent buildPersonal() {
        trn.setEditable(false);
        trn.setBackground(Theme.FIELD_FILL);
        CustomerSignupPanel.limit(phone, "[\\d-]{0,12}");

        JComponent personal = UI.sectionCard("user", "Personal information",
                UI.grid2(UI.stacked("First name", firstName), UI.stacked("Last name", lastName)));
        JComponent contact = UI.sectionCard("phone", "Contact information",
                UI.grid2(UI.stacked("Phone number", phone), UI.stacked("Email address", email),
                        UI.stacked("TRN (cannot be changed)", trn), new JLabel()));
        JPanel pickupBody = new JPanel(new BorderLayout(0, 12));
        pickupBody.setOpaque(false);
        pickupBody.add(UI.banner("Select your preferred branch for package pickup."), BorderLayout.NORTH);
        pickupBody.add(UI.stacked("Primary pickup location", pickup), BorderLayout.CENTER);
        JComponent branch = UI.sectionCard("pin", "Pickup location", pickupBody);

        JButton save = UI.primaryButton("Update profile", "checkCircle");
        JButton reset = UI.secondaryButton("Undo changes");
        save.addActionListener(e -> {
            String err = controller.updateProfile(customer, firstName.getText().trim() + " " + lastName.getText().trim(),
                    phone.getText(), email.getText(), (String) pickup.getSelectedItem());
            if (err != null) UI.warn(this, err);
            else { UI.info(this, "Your profile has been updated."); fill(); }
        });
        reset.addActionListener(e -> fill());
        return tabBody(personal, contact, branch, UI.rowRight(reset, save));
    }

    // ---------------- Address ----------------
    private JComponent buildAddress() {
        JComponent addr = UI.sectionCard("pin", "Home address",
                UI.grid2(UI.stacked("Address line 1 *", addr1), UI.stacked("Address line 2", addr2),
                        UI.stacked("Parish / city *", city), UI.stacked("State / province", state),
                        UI.stacked("Postal code", postal), UI.stacked("Country *", country)));
        JButton save = UI.primaryButton("Save address", "checkCircle");
        save.addActionListener(e -> {
            String err = controller.updateAddress(customer, addr1.getText(), addr2.getText(), city.getText(),
                    state.getText(), postal.getText(), country.getText());
            if (err != null) { UI.warn(this, err); return; }
            UI.info(this, "Your address has been saved.");
            if (forceAddress) {
                forceAddress = false;
                frame.goHome(customer);
            } else {
                fill();
            }
        });
        return tabBody(UI.banner("This address is used as the pickup address on your shipments."), addr, UI.rowRight(save));
    }

    // ---------------- Security ----------------
    private JComponent buildSecurity() {
        JButton change = UI.primaryButton("Change password", "key");
        change.addActionListener(e -> ChangePasswordDialog.show(this, false,
                (cur, nw) -> controller.changePassword(customer, cur, nw)));
        JLabel info = UI.label("<html>Your password is stored securely as a salted hash – not even SmartShip staff can read it.<br><br>"
                + "If you forget it, a clerk at any branch can give you a temporary password after checking your ID.</html>");
        JPanel body = new JPanel(new BorderLayout(0, 16));
        body.setOpaque(false);
        body.add(info, BorderLayout.CENTER);
        body.add(UI.row(change), BorderLayout.SOUTH);
        return tabBody(UI.sectionCard("shield", "Password", body));
    }

    // ---------------- Authorized pickup ----------------
    private JComponent buildPickup() {
        JButton add = UI.primaryButton("Add person", "plus");
        JButton remove = UI.secondaryButton("Remove selected");
        add.addActionListener(e -> addPickupPerson());
        remove.addActionListener(e -> removePickupPerson());
        JScrollPane sp = new JScrollPane(pickupTable);
        sp.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        sp.setPreferredSize(new Dimension(10, 260));
        loadPickups();
        JPanel body = new JPanel(new BorderLayout(0, 12));
        body.setOpaque(false);
        body.add(UI.banner("The recipient named on a package can always receive or collect it with photo ID – they don't need an account. "
                + "Add people here (up to 5) who may also collect <b>any</b> of your packages."), BorderLayout.NORTH);
        body.add(sp, BorderLayout.CENTER);
        body.add(UI.rowRight(remove, add), BorderLayout.SOUTH);
        return tabBody(UI.sectionCard("users", "Authorized pickup", body));
    }

    private void loadPickups() {
        pickupModel.setRowCount(0);
        pickupRows.clear();
        pickupRows.addAll(controller.getAuthorizedPickups(customer));
        for (AuthorizedPickup p : pickupRows) {
            pickupModel.addRow(new Object[]{new UI.Cell("user", p.getFullName(), null), p.getPhone(), p.getRelationship()});
        }
    }

    private void addPickupPerson() {
        JTextField name = UI.field("e.g. Mary Brown");
        JTextField ph = UI.field("876-555-1234");
        CustomerSignupPanel.limit(ph, "[\\d-]{0,12}");
        JComboBox<String> rel = UI.combo(RELATIONSHIPS);
        UI.Form f = new UI.Form().add("Full name", name).add("Phone", ph).add("Relationship", rel);
        while (UI.formDialog(this, "Add authorized person", f.panel())) {
            String err = controller.addAuthorizedPickup(customer, name.getText(), ph.getText(), (String) rel.getSelectedItem());
            if (err == null) { loadPickups(); return; }
            UI.warn(this, err);
        }
    }

    private void removePickupPerson() {
        int i = UI.selectedModelRow(pickupTable);
        if (i < 0) { UI.warn(this, "Select a person first."); return; }
        AuthorizedPickup p = pickupRows.get(i);
        if (!UI.confirm(this, "Remove " + p.getFullName() + " from your authorized pickup list?")) return;
        String err = controller.removeAuthorizedPickup(customer, p);
        if (err != null) UI.warn(this, err);
        loadPickups();
    }
}
