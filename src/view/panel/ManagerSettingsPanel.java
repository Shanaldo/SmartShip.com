package view.panel;

import controller.PaymentController;
import model.Manager;
import network.SmartShipClient;
import storage.Database;
import storage.FileManager;
import util.Format;
import view.SmartShipMainFrame;
import view.util.ChangePasswordDialog;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.io.File;
import java.util.Map;
import java.util.TreeMap;

/**
 * ManagerSettingsPanel
 * --------------------
 * Manager's own password, a one-click CSV backup of the whole database,
 * connection information and the current pricing table.
 */
public class ManagerSettingsPanel extends JPanel {

    public ManagerSettingsPanel(SmartShipMainFrame frame, Manager manager) {
        setLayout(new BorderLayout());


        // ---- account ----
        JPanel account = UI.card(new BorderLayout(0, 10));
        account.add(UI.title("My account"), BorderLayout.NORTH);
        account.add(UI.label("<html>" + manager.getName() + "<br>Username: " + manager.getUsername()
                + "<br>Manager ID: " + manager.getManagerId() + "</html>"), BorderLayout.CENTER);
        JButton pw = UI.primaryButton("Change password");
        pw.addActionListener(e -> ChangePasswordDialog.show(this, false,
                (cur, nw) -> frame.getUserController().changeManagerPassword(manager, cur, nw)));
        account.add(UI.row(pw), BorderLayout.SOUTH);

        // ---- backup ----
        JPanel backup = UI.card(new BorderLayout(0, 10));
        backup.add(UI.title("Data backup"), BorderLayout.NORTH);
        backup.add(UI.label("<html>MySQL is the system's database. A CSV copy of every table "
                + "(without passwords) is written to<br><b>" + FileManager.BACKUP_DIR.getAbsolutePath()
                + "</b><br>after every change. You can also export it now.</html>"), BorderLayout.CENTER);
        JButton export = UI.primaryButton("Export backup now");
        export.addActionListener(e -> {
            File dir = FileManager.exportAll();
            UI.info(this, "Backup written to:\n" + dir.getAbsolutePath());
            try { Desktop.getDesktop().open(dir); } catch (Exception ignored) {}
        });
        backup.add(UI.row(export), BorderLayout.SOUTH);

        // ---- system ----
        JPanel system = UI.card(new BorderLayout(0, 10));
        system.add(UI.title("System"), BorderLayout.NORTH);
        boolean server = SmartShipClient.isConnected();
        system.add(UI.label("<html>Database: " + Database.describe()
                + "<br>Login server: " + (server ? "<span style='color:" + Theme.hex(Theme.SUCCESS) + "'>connected</span>"
                                                 : "<span style='color:" + Theme.hex(Theme.TEXT_MUTED) + "'>not running (direct login)</span>")
                + "</html>"), BorderLayout.CENTER);

        // ---- pricing ----
        DefaultTableModel m = UI.model("Item", "Value");
        m.addRow(new Object[]{"Base fee", Format.money(PaymentController.BASE_FEE)});
        m.addRow(new Object[]{"Per billable kg", Format.money(PaymentController.RATE_PER_KG)});
        m.addRow(new Object[]{"Per km", Format.money(PaymentController.RATE_PER_KM)});
        m.addRow(new Object[]{"Fuel surcharge", (int) (PaymentController.FUEL_SURCHARGE * 100) + "%"});
        m.addRow(new Object[]{"Volumetric divisor", "L×W×H ÷ " + (int) PaymentController.DIM_DIVISOR_CM});
        for (Map.Entry<String, Double> e : new TreeMap<>(PaymentController.ZONE_MULT).entrySet())
            m.addRow(new Object[]{e.getKey() + " multiplier", "× " + e.getValue()});
        for (Map.Entry<String, Double> e : new TreeMap<>(PaymentController.TYPE_SURCHARGE).entrySet())
            m.addRow(new Object[]{e.getKey() + " surcharge", "+" + Math.round(e.getValue() * 100) + "%"});
        JPanel pricing = UI.card(new BorderLayout(0, 10));
        pricing.add(UI.title("Pricing (PaymentController)"), BorderLayout.NORTH);
        pricing.add(UI.tableCard(UI.table(m, null)), BorderLayout.CENTER);

        JPanel left = new JPanel(new GridLayout(3, 1, 0, 14));
        left.setOpaque(false);
        left.add(account);
        left.add(backup);
        left.add(system);

        JPanel grid = new JPanel(new GridLayout(1, 2, 16, 0));
        grid.setOpaque(false);
        grid.add(left);
        grid.add(pricing);

        add(UI.page(UI.header("Settings", "Account, backup and system information."), grid));
    }
}
