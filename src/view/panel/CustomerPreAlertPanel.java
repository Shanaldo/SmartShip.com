package view.panel;

import controller.CustomerController;
import model.Customer;
import model.PreAlert;
import util.Format;
import view.SmartShipMainFrame;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

/**
 * CustomerPreAlertPanel
 * ---------------------
 * "Pre-alerts" page. A pre-alert tells SmartShip
 * that a package bought online is on its way to our warehouse, so the clerk
 * can match it to the customer when it arrives.
 */
public class CustomerPreAlertPanel extends JPanel {

    private final CustomerController controller;
    private final Customer customer;
    private final DefaultTableModel model =
            UI.model("Package", "Carrier tracking #", "Value (US$)", "Expected", "Status", "Sent");
    private final JTable table = UI.table(model, "bell|No pre-alerts yet|Click Add pre-alert when you order something online.");
    private final List<PreAlert> rows = new ArrayList<>();

    public CustomerPreAlertPanel(SmartShipMainFrame frame, Customer customer) {
        this.controller = frame.getCustomerController();
        this.customer = customer;
        setLayout(new BorderLayout());

        JButton add = UI.primaryButton("Add pre-alert", "plus");
        JButton delete = UI.secondaryButton("Delete selected");
        add.addActionListener(e -> addAlert());
        delete.addActionListener(e -> deleteSelected());

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createEmptyBorder());
        sp.getViewport().setBackground(Theme.CARD);
        JPanel card = UI.card(new BorderLayout(0, 12));
        card.add(UI.title("Incoming packages"), BorderLayout.NORTH);
        card.add(sp, BorderLayout.CENTER);
        card.add(UI.rowRight(delete), BorderLayout.SOUTH);

        JPanel content = new JPanel(new BorderLayout(0, 18));
        content.setOpaque(false);
        content.add(UI.banner("Bought something online? Add a pre-alert with the carrier's tracking number "
                + "so we can match the package to your account when it reaches our warehouse."), BorderLayout.NORTH);
        content.add(card, BorderLayout.CENTER);

        add(UI.page(UI.header("Pre-alerts", "Tell us about packages on their way to SmartShip.", add), content));
        load();
    }

    private void load() {
        model.setRowCount(0);
        rows.clear();
        rows.addAll(controller.getPreAlerts(customer));
        for (PreAlert a : rows) {
            model.addRow(new Object[]{new UI.Cell("box", a.getDescription(), a.getCarrier()), a.getCarrierTracking(),
                    String.format("%,.2f", a.getDeclaredValue()),
                    a.getExpectedDate() == null ? "—" : a.getExpectedDate().toString(),
                    a.getStatus(), Format.date(a.getCreatedAt())});
        }
    }

    private void addAlert() {
        JComboBox<String> carrier = UI.combo(CustomerController.CARRIERS);
        JTextField tracking = UI.field("Carrier's tracking number");
        JTextField description = UI.field("e.g. Laptop charger");
        JTextField value = UI.field("e.g. 49.99");

        Calendar cal = Calendar.getInstance();
        Date today = cal.getTime();
        cal.add(Calendar.DAY_OF_YEAR, 7);
        JSpinner expected = new JSpinner(new SpinnerDateModel(cal.getTime(), today, null, Calendar.DAY_OF_MONTH));
        expected.setEditor(new JSpinner.DateEditor(expected, "yyyy-MM-dd"));

        UI.Form f = new UI.Form()
                .add("Carrier", carrier)
                .add("Tracking #", tracking)
                .add("What's inside", description)
                .add("Value (US$)", value)
                .add("Expected arrival", expected);
        f.panel().setPreferredSize(new Dimension(420, f.panel().getPreferredSize().height));

        while (UI.formDialog(this, "New Pre-Alert", f.panel())) {
            LocalDate date = ((Date) expected.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
            String err = controller.addPreAlert(customer, (String) carrier.getSelectedItem(), tracking.getText(),
                    description.getText(), value.getText(), date);
            if (err == null) {
                load();
                return;
            }
            UI.warn(this, err);
        }
    }

    private void deleteSelected() {
        int i = UI.selectedModelRow(table);
        if (i < 0) { UI.warn(this, "Select a pre-alert first."); return; }
        PreAlert a = rows.get(i);
        if (!UI.confirm(this, "Delete the pre-alert for " + a.getCarrierTracking() + "?")) return;
        String err = controller.deletePreAlert(customer, a);
        if (err != null) UI.warn(this, err);
        load();
    }
}
