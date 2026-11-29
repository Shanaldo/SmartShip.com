package view.panel;

import controller.SupportController;
import model.SupportTicket;
import util.Format;
import view.SmartShipMainFrame;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/**
 * SupportTicketsPanel
 * -------------------
 * Staff side of customer support, used by both clerks and managers.
 * Open tickets are listed first; staff reply or close them.
 */
public class SupportTicketsPanel extends JPanel {

    private final SupportController support;
    private final String staffName;

    private final DefaultTableModel model = UI.model("#", "Customer", "Subject", "Status", "Last update");
    private final JTable table = UI.table(model, "No tickets. ✓");
    private final List<SupportTicket> rows = new ArrayList<>();
    private final JComboBox<String> filter = UI.combo(new String[]{"Needs reply", "All", SupportTicket.ANSWERED, SupportTicket.CLOSED});
    private final JTextArea conversation = UI.textArea(12);
    private final JTextArea reply = UI.textArea(4);
    private final JButton send = UI.primaryButton("Send reply");
    private final JButton close = UI.secondaryButton("Close ticket");

    /** @param onBack where the Back button goes (the clerk's or manager's dashboard) */
    public SupportTicketsPanel(SmartShipMainFrame frame, String staffName, Runnable onBack) {
        this.support = frame.getSupportController();
        this.staffName = staffName;
        setLayout(new BorderLayout());

        JButton refresh = UI.headerButton("Refresh");
        refresh.addActionListener(e -> load());

        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getSelectionModel().addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showSelected(); });
        filter.addActionListener(e -> load());
        conversation.setEditable(false);
        conversation.setBackground(Theme.ROW_ALT);
        conversation.setForeground(Theme.TEXT);
        send.addActionListener(e -> sendReply());
        close.addActionListener(e -> closeTicket());

        JPanel left = new JPanel(new BorderLayout(0, 8));
        left.setOpaque(false);
        left.add(UI.toolbar(new JComponent[]{UI.filter("Show", filter)}), BorderLayout.NORTH);
        left.add(UI.tableCard(table), BorderLayout.CENTER);

        JPanel right = UI.card(new BorderLayout(0, 10));
        right.add(UI.title("Conversation"), BorderLayout.NORTH);
        right.add(new JScrollPane(conversation), BorderLayout.CENTER);
        JPanel replyBox = new JPanel(new BorderLayout(0, 6));
        replyBox.setOpaque(false);
        JScrollPane rs = new JScrollPane(reply);
        rs.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        replyBox.add(UI.muted("Reply as " + staffName), BorderLayout.NORTH);
        replyBox.add(rs, BorderLayout.CENTER);
        replyBox.add(UI.rowRight(close, send), BorderLayout.SOUTH);
        right.add(replyBox, BorderLayout.SOUTH);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, left, right);
        split.setResizeWeight(0.5);
        split.setBorder(null);
        split.setOpaque(false);

        add(UI.page(UI.header("Support Tickets", "Answer customer questions.", refresh), split));
        load();
    }

    private void load() {
        model.setRowCount(0);
        rows.clear();
        String f = (String) filter.getSelectedItem();
        for (SupportTicket t : support.getAllTickets()) {
            if ("Needs reply".equals(f) && !SupportTicket.OPEN.equals(t.getStatus())) continue;
            if (!"All".equals(f) && !"Needs reply".equals(f) && !f.equals(t.getStatus())) continue;
            rows.add(t);
            model.addRow(new Object[]{t.getTicketId(), t.getCustomerName(), t.getSubject(), t.getStatus(),
                    Format.dateTime(t.getUpdatedAt())});
        }
        showSelected();
    }

    private SupportTicket selected() {
        int i = UI.selectedModelRow(table);
        return i < 0 ? null : rows.get(i);
    }

    private void showSelected() {
        SupportTicket t = selected();
        boolean open = t != null && !SupportTicket.CLOSED.equals(t.getStatus());
        send.setEnabled(open);
        close.setEnabled(open);
        reply.setEnabled(open);
        if (t == null) {
            conversation.setText("Select a ticket to read it.");
            return;
        }
        conversation.setText(CustomerSupportPanel.conversationText(t));
        conversation.setCaretPosition(0);
    }

    private void sendReply() {
        SupportTicket t = selected();
        if (t == null) return;
        String err = support.respond(t, staffName, reply.getText());
        if (err != null) { UI.warn(this, err); return; }
        reply.setText("");
        UI.info(this, "Reply sent to " + t.getCustomerName() + ".");
        load();
    }

    private void closeTicket() {
        SupportTicket t = selected();
        if (t == null || !UI.confirm(this, "Close ticket #" + t.getTicketId() + "?")) return;
        String err = support.close(t);
        if (err != null) UI.warn(this, err);
        load();
    }
}
