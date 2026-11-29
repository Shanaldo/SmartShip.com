package view.panel;

import model.*;
import util.Format;
import view.SmartShipMainFrame;
import view.util.StatusTimeline;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * ClerkTrackShipmentPanel  ("Dispatch & Track")
 * -----------------------
 * Paid shipments are given to a driver here (→ Ready for Pickup), and
 * deliveries can be followed or updated (→ In Transit → Delivered).
 * "Who can collect?" lists everyone allowed to receive the package: the
 * recipient named on it, the customer, and the customer's authorized people.
 */
public class ClerkTrackShipmentPanel extends JPanel {

    private static final String[] VIEWS = {"Waiting for a driver", "Out for delivery", "Delivered", "All paid shipments"};

    private final SmartShipMainFrame frame;
    private final DefaultTableModel model = UI.model("ID", "Tracking #", "Customer", "Recipient", "Zone", "Status", "Driver");
    private final JTable table = UI.table(model, "Nothing here right now.");
    private final List<Shipment> rows = new ArrayList<>();
    private final JComboBox<String> view = UI.combo(VIEWS);
    private final StatusTimeline timeline = new StatusTimeline();
    private final JButton assign = UI.primaryButton("Assign driver");
    private final JButton advance = UI.secondaryButton("Update delivery");

    public ClerkTrackShipmentPanel(SmartShipMainFrame frame, Clerk clerk) {
        this.frame = frame;
        setLayout(new BorderLayout());

        JButton refresh = UI.headerButton("Refresh");
        refresh.addActionListener(e -> load());

        view.addActionListener(e -> load());
        JButton pickup = UI.secondaryButton("Who can collect?");
        assign.addActionListener(e -> assignSelected());
        advance.addActionListener(e -> advanceSelected());
        pickup.addActionListener(e -> showAuthorized());
        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) updateSelection(); });

        JPanel bottom = UI.card(new BorderLayout(0, 8));
        bottom.add(timeline, BorderLayout.CENTER);
        bottom.add(UI.rowRight(pickup, advance, assign), BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(0, 10));
        content.setOpaque(false);
        content.add(UI.toolbar(new JComponent[]{UI.filter("Show", view)}), BorderLayout.NORTH);
        content.add(UI.tableCard(table), BorderLayout.CENTER);
        content.add(bottom, BorderLayout.SOUTH);

        add(UI.page(UI.header("Dispatch & Track", "Give paid shipments to drivers and follow them to the door.", refresh), content));
        load();
    }

    private void load() {
        model.setRowCount(0);
        rows.clear();
        int v = view.getSelectedIndex();
        for (Shipment s : frame.getShipmentController().getAllShipments()) {
            String st = s.getStatus();
            boolean show = switch (v) {
                case 0 -> ShipmentStatus.PAID.equals(st);
                case 1 -> ShipmentStatus.isActiveForDriver(st);
                case 2 -> ShipmentStatus.DELIVERED.equals(st);
                default -> ShipmentStatus.PAID.equals(st) || ShipmentStatus.isActiveForDriver(st) || ShipmentStatus.DELIVERED.equals(st);
            };
            if (!show) continue;
            rows.add(s);
            model.addRow(new Object[]{s.getShipmentId(), s.getTrackingNumber(), s.getCustomerName(), s.getRecipientName(),
                    s.getZone(), st, s.hasDriver() ? s.getAssignedDriver() : "Unassigned"});
        }
        updateSelection();
    }

    private Shipment selected() {
        int i = UI.selectedModelRow(table);
        return i < 0 ? null : rows.get(i);
    }

    private void updateSelection() {
        Shipment s = selected();
        timeline.setStatus(s == null ? null : s.getStatus());
        assign.setEnabled(s != null && ShipmentStatus.canAssignDriver(s.getStatus()));
        assign.setText(s != null && s.hasDriver() ? "Change driver" : "Assign driver");
        String next = s == null || !s.hasDriver() ? null : ShipmentStatus.nextDriverStep(s.getStatus());
        advance.setEnabled(next != null);
        advance.setText(next == null ? "Update delivery" : "Mark " + next);
    }

    /** Lets the user pick an available driver. Also used by the manager's Shipments screen. */
    static Driver pickDriver(Component parent, SmartShipMainFrame frame) {
        List<Driver> available = frame.getDriverController().getAvailableDrivers();
        if (available.isEmpty()) {
            UI.warn(parent, "No drivers are available right now (all are off duty or full).\n"
                    + "A manager can add drivers under Drivers & Vehicles.");
            return null;
        }
        JComboBox<Driver> box = new JComboBox<>(available.toArray(new Driver[0]));
        box.setFont(Theme.regular(13));
        box.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                super.getListCellRendererComponent(l, v, i, s, f);
                if (v instanceof Driver d) {
                    setText(d.getFullName() + "  (" + d.getLicenseNumber() + ")  –  " + d.getVehicleType()
                            + ", " + d.getNumOfPackages() + "/" + d.getVehicleCapacity() + " packages");
                }
                return this;
            }
        });
        UI.Form f = new UI.Form().add("Driver", box);
        return UI.formDialog(parent, "Assign driver", f.panel()) ? (Driver) box.getSelectedItem() : null;
    }

    private void assignSelected() {
        Shipment s = selected();
        if (s == null) return;
        Driver d = pickDriver(this, frame);
        if (d == null) return;
        String err = frame.getShipmentController().assignDriver(s, d);
        if (err != null) UI.warn(this, err);
        else UI.info(this, s.getTrackingNumber() + " is now ready for pickup by " + d.getFullName() + ".");
        load();
    }

    private void advanceSelected() {
        Shipment s = selected();
        if (s == null) return;
        String next = ShipmentStatus.nextDriverStep(s.getStatus());
        if (!UI.confirm(this, "Mark " + s.getTrackingNumber() + " as \"" + next + "\"?")) return;
        String err = frame.getShipmentController().advanceDelivery(s);
        if (err != null) UI.warn(this, err);
        load();
    }

    /**
     * Who may receive or collect the selected package:
     *  1. the recipient named on the package (no account needed – they show photo ID),
     *  2. the customer who sent it,
     *  3. anyone on the customer's authorized-pickup list.
     */
    private void showAuthorized() {
        Shipment s = selected();
        if (s == null) { UI.warn(this, "Select a shipment first."); return; }

        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));

        list.add(person("pin", "RECIPIENT – NAMED ON THIS PACKAGE", s.getRecipientName(),
                Format.orDash(s.getRecipientPhone()) + "   ·   " + Format.orDash(s.getRecipientAddress())));
        if (s.getCustomer() != null) {
            list.add(Box.createVerticalStrut(10));
            list.add(person("user", "ACCOUNT HOLDER – SENDER", s.getCustomerName(),
                    "TRN " + Format.orDash(s.getCustomerTrn()) + "   ·   " + Format.orDash(s.getCustomer().getPhone())));
            for (AuthorizedPickup p : frame.getCustomerController().getAuthorizedPickups(s.getCustomer())) {
                list.add(Box.createVerticalStrut(10));
                list.add(person("users", "AUTHORIZED BY THE CUSTOMER – " + p.getRelationship().toUpperCase(),
                        p.getFullName(), p.getPhone()));
            }
        }
        list.add(Box.createVerticalStrut(14));
        JComponent note = UI.banner("Check a government photo ID before handing over the package. "
                + "The name must match one of the people above.");
        note.setAlignmentX(LEFT_ALIGNMENT);
        list.add(note);

        JPanel wrap = new JPanel(new BorderLayout(0, 12));
        wrap.setBorder(new javax.swing.border.EmptyBorder(4, 4, 4, 4));
        JLabel head = new JLabel("Package " + s.getTrackingNumber());
        head.setFont(Theme.bold(16));
        head.setForeground(Theme.TEXT);
        wrap.add(head, BorderLayout.NORTH);
        wrap.add(list, BorderLayout.CENTER);
        wrap.setPreferredSize(new Dimension(520, wrap.getPreferredSize().height));
        JOptionPane.showMessageDialog(this, wrap, "Who can collect?", JOptionPane.PLAIN_MESSAGE);
    }

    /** One row in the "Who can collect?" list: icon, small caption, name, contact details. */
    private static JComponent person(String icon, String caption, String name, String details) {
        UI.RoundedPanel p = new UI.RoundedPanel(12, Theme.CARD, Theme.BORDER);
        p.setLayout(new BorderLayout(14, 0));
        p.setBorder(new javax.swing.border.EmptyBorder(12, 14, 12, 14));
        p.setAlignmentX(LEFT_ALIGNMENT);
        p.add(UI.iconTile(icon, 38, false), BorderLayout.WEST);
        JPanel text = new JPanel(new GridLayout(3, 1, 0, 1));
        text.setOpaque(false);
        JLabel c = new JLabel(caption);
        c.setFont(Theme.bold(11));
        c.setForeground(Theme.PRIMARY);
        JLabel n = new JLabel(Format.orDash(name));
        n.setFont(Theme.bold(15));
        n.setForeground(Theme.TEXT);
        text.add(c);
        text.add(n);
        text.add(UI.muted(details));
        p.add(text, BorderLayout.CENTER);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
        return p;
    }
}
