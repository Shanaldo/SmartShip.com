package view.panel;

import controller.UserController;
import model.Clerk;
import model.Customer;
import model.Manager;
import util.Format;
import view.SmartShipMainFrame;
import view.util.UI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * ManagerUsersPanel  ("Users & Accounts")
 * -----------------
 * Clerks tab: add, edit, deactivate, reset password, remove.
 * Customers tab: read-only list with details (clerks handle customer support).
 */
public class ManagerUsersPanel extends JPanel {

    private final SmartShipMainFrame frame;
    private final UserController users;

    private final DefaultTableModel clerkModel = UI.model("Clerk ID", "Username", "Name", "Phone", "Email", "Status");
    private final JTable clerkTable = UI.table(clerkModel, "No clerks.");
    private final List<Clerk> clerks = new ArrayList<>();

    private final DefaultTableModel customerModel = UI.model("Name", "TRN", "Phone", "Email", "Pickup branch", "Status");
    private final JTable customerTable = UI.table(customerModel, "No customers yet.");
    private final List<Customer> customers = new ArrayList<>();
    private final JTextField customerSearch = UI.searchField("Search customers");

    public ManagerUsersPanel(SmartShipMainFrame frame, Manager manager) {
        this.frame = frame;
        this.users = frame.getUserController();
        setLayout(new BorderLayout());


        JTabbedPane tabs = UI.tabs();
        tabs.addTab("Clerks", buildClerksTab());
        tabs.addTab("Customers", buildCustomersTab());

        add(UI.page(UI.header("Users & Accounts", "New clerks start with the password clerk123."), tabs));
        loadClerks();
        loadCustomers();
    }

    // ---------------- Clerks ----------------
    private JComponent buildClerksTab() {
        JButton add = UI.primaryButton("Add clerk");
        JButton edit = UI.secondaryButton("Edit");
        JButton reset = UI.secondaryButton("Reset password");
        JButton remove = UI.dangerButton("Remove");
        add.addActionListener(e -> { if (clerkForm(null)) loadClerks(); });
        edit.addActionListener(e -> {
            Clerk c = selectedClerk();
            if (c != null && clerkForm(c)) loadClerks();
        });
        reset.addActionListener(e -> {
            Clerk c = selectedClerk();
            if (c == null || !UI.confirm(this, "Reset " + c.getName() + "'s password to clerk123?")) return;
            String err = users.resetClerkPassword(c);
            if (err != null) UI.warn(this, err); else UI.info(this, "Password reset.");
        });
        remove.addActionListener(e -> {
            Clerk c = selectedClerk();
            if (c == null || !UI.confirm(this, "Remove clerk " + c.getName() + " (" + c.getUsername() + ")?")) return;
            String err = users.removeClerk(c, null);
            if (err != null) UI.warn(this, err);
            loadClerks();
        });

        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 0, 0, 0));
        p.add(UI.tableCard(clerkTable), BorderLayout.CENTER);
        p.add(UI.rowRight(remove, reset, edit, add), BorderLayout.SOUTH);
        return p;
    }

    private void loadClerks() {
        clerkModel.setRowCount(0);
        clerks.clear();
        clerks.addAll(users.getAllClerks());
        for (Clerk c : clerks) {
            clerkModel.addRow(new Object[]{c.getClerkId(), c.getUsername(), c.getName(), Format.orDash(c.getPhoneNumber()),
                    Format.orDash(c.getEmail()), c.getStatus()});
        }
    }

    private Clerk selectedClerk() {
        int i = UI.selectedModelRow(clerkTable);
        if (i < 0) { UI.warn(this, "Select a clerk first."); return null; }
        return clerks.get(i);
    }

    private boolean clerkForm(Clerk existing) {
        boolean isNew = existing == null;
        JTextField name = UI.field("e.g. Mary Brown");
        JTextField username = UI.field("e.g. mary.brown");
        JTextField phone = UI.field("876-555-1234");
        JTextField email = UI.field("Optional");
        JComboBox<String> status = UI.combo(new String[]{"Active", "Inactive"});
        CustomerSignupPanel.limit(phone, "[\\d-]{0,12}");

        if (isNew) {
            // suggest a username from the name: "Mary Brown" -> "mary.brown"
            name.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
                void upd() { username.setText(name.getText().trim().toLowerCase().replaceAll("[^a-z\\s]", "").replaceAll("\\s+", ".")); }
                public void insertUpdate(javax.swing.event.DocumentEvent e) { upd(); }
                public void removeUpdate(javax.swing.event.DocumentEvent e) { upd(); }
                public void changedUpdate(javax.swing.event.DocumentEvent e) { upd(); }
            });
        } else {
            name.setText(existing.getName());
            username.setText(existing.getUsername());
            username.setEditable(false);
            phone.setText(Format.safe(existing.getPhoneNumber()));
            email.setText(Format.safe(existing.getEmail()));
            status.setSelectedItem(existing.isActive() ? "Active" : "Inactive");
        }

        UI.Form f = new UI.Form().add("Full name", name).add("Username", username).add("Phone", phone).add("Email", email);
        if (!isNew) f.add("Status", status);

        while (UI.formDialog(this, isNew ? "Add clerk" : "Edit clerk", f.panel())) {
            Clerk c = isNew ? new Clerk() : existing;
            c.setName(name.getText().trim());
            c.setUsername(username.getText().trim());
            c.setPhoneNumber(phone.getText().trim());
            c.setEmail(email.getText().trim());
            c.setStatus((String) status.getSelectedItem());
            String err = isNew ? users.addClerk(c) : users.updateClerk(c);
            if (err == null) {
                if (isNew) UI.info(this, "Clerk " + c.getClerkId() + " created.\nUsername: " + c.getUsername()
                        + "\nStarting password: " + Clerk.DEFAULT_PASSWORD);
                return true;
            }
            UI.warn(this, err);
        }
        return false;
    }

    // ---------------- Customers ----------------
    private JComponent buildCustomersTab() {
        customerSearch.setColumns(24);
        customerSearch.addActionListener(e -> loadCustomers());
        JButton go = UI.secondaryButton("Search");
        go.addActionListener(e -> loadCustomers());
        JButton details = UI.secondaryButton("View details");
        details.addActionListener(e -> {
            int i = UI.selectedModelRow(customerTable);
            if (i < 0) { UI.warn(this, "Select a customer first."); return; }
            Customer c = customers.get(i);
            UI.info(this, "<html><table>"
                    + CustomerViewShipmentsPanel.row("Name", c.getUsername())
                    + CustomerViewShipmentsPanel.row("TRN", c.getTrn())
                    + CustomerViewShipmentsPanel.row("Phone", c.getPhone())
                    + CustomerViewShipmentsPanel.row("Email", c.getEmail())
                    + CustomerViewShipmentsPanel.row("Address", c.getAddressDisplay())
                    + CustomerViewShipmentsPanel.row("Status", c.getStatus())
                    + CustomerViewShipmentsPanel.row("Store credit", Format.money(c.getCreditBalance()))
                    + "</table></html>");
        });

        JPanel p = new JPanel(new BorderLayout(0, 8));
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(10, 0, 0, 0));
        p.add(UI.toolbar(new JComponent[]{customerSearch, go}), BorderLayout.NORTH);
        p.add(UI.tableCard(customerTable), BorderLayout.CENTER);
        p.add(UI.rowRight(UI.muted("Suspensions and password resets are done by clerks (Customer Accounts)."), details), BorderLayout.SOUTH);
        return p;
    }

    private void loadCustomers() {
        customerModel.setRowCount(0);
        customers.clear();
        String q = customerSearch.getText().trim().toLowerCase();
        for (Customer c : frame.getCustomerController().getAllCustomers()) {
            String hay = (c.getUsername() + " " + c.getTrn() + " " + c.getPhone() + " " + c.getEmail()).toLowerCase();
            if (!q.isEmpty() && !hay.contains(q)) continue;
            customers.add(c);
            customerModel.addRow(new Object[]{c.getUsername(), c.getTrn(), c.getPhone(), c.getEmail(),
                    Format.orDash(c.getPickupLocation()), c.getStatus()});
        }
    }
}
