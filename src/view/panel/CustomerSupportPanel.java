package view.panel;

import controller.SupportController;
import model.Customer;
import model.SupportTicket;
import util.Format;
import view.SmartShipMainFrame;
import view.util.Icons;
import view.util.Theme;
import view.util.UI;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;

/**
 * CustomerSupportPanel
 * --------------------
 * "Your conversations": the customer's enquiries on the left, the selected
 * conversation and a reply box on the right. Staff answer in SupportTicketsPanel.
 */
public class CustomerSupportPanel extends JPanel {

    private final SupportController support;
    private final Customer customer;

    private final DefaultListModel<SupportTicket> listModel = new DefaultListModel<>();
    private final JList<SupportTicket> list = new JList<>(listModel);
    private final JLabel listTitle = UI.title("Your enquiries");
    private final CardLayout leftCards = new CardLayout();
    private final JPanel leftBody = new JPanel(leftCards);
    private final CardLayout rightCards = new CardLayout();
    private final JPanel rightBody = new JPanel(rightCards);

    private final JLabel convTitle = UI.title(" ");
    private final JLabel convMeta = UI.muted(" ");
    private final JTextArea conversation = UI.textArea(12);
    private final JTextArea reply = UI.textArea(3);
    private final JButton send = UI.primaryButton("Send", "send");

    public CustomerSupportPanel(SmartShipMainFrame frame, Customer customer) {
        this.support = frame.getSupportController();
        this.customer = customer;
        setLayout(new BorderLayout());

        JButton newTicket = UI.primaryButton("New enquiry", "plus");
        newTicket.addActionListener(e -> openTicket());

        // ---- left: list of enquiries ----
        list.setCellRenderer(new TicketRenderer());
        list.setFixedCellHeight(78);
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.addListSelectionListener(e -> { if (!e.getValueIsAdjusting()) showSelected(); });
        JScrollPane ls = new JScrollPane(list);
        ls.setBorder(null);
        leftBody.setOpaque(false);
        leftBody.add(UI.emptyState("chat", "No enquiries yet", "Send a message and we'll reply here."), "empty");
        leftBody.add(ls, "list");

        JPanel left = UI.card(new BorderLayout(0, 14));
        left.add(listTitle, BorderLayout.NORTH);
        left.add(leftBody, BorderLayout.CENTER);
        left.setPreferredSize(new Dimension(420, 0));

        // ---- right: conversation ----
        conversation.setEditable(false);
        conversation.setBackground(Theme.ROW_ALT);
        conversation.setForeground(Theme.TEXT);
        JScrollPane cs = new JScrollPane(conversation);
        cs.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        JScrollPane rs = new JScrollPane(reply);
        rs.setBorder(BorderFactory.createLineBorder(Theme.BORDER));
        send.addActionListener(e -> sendReply());

        JPanel convHead = new JPanel(new GridLayout(2, 1, 0, 4));
        convHead.setOpaque(false);
        convHead.add(convTitle);
        convHead.add(convMeta);
        JPanel replyBox = new JPanel(new BorderLayout(10, 0));
        replyBox.setOpaque(false);
        replyBox.add(rs, BorderLayout.CENTER);
        JPanel sendHolder = new JPanel(new GridBagLayout());
        sendHolder.setOpaque(false);
        sendHolder.add(send);
        replyBox.add(sendHolder, BorderLayout.EAST);

        JPanel conv = new JPanel(new BorderLayout(0, 14));
        conv.setOpaque(false);
        conv.add(convHead, BorderLayout.NORTH);
        conv.add(cs, BorderLayout.CENTER);
        conv.add(replyBox, BorderLayout.SOUTH);

        rightBody.setOpaque(false);
        rightBody.add(UI.emptyState("chat", "Select an enquiry", "You'll see the full conversation here."), "empty");
        rightBody.add(conv, "conv");
        JPanel right = UI.card(new BorderLayout());
        right.add(rightBody);

        JPanel content = new JPanel(new BorderLayout(22, 0));
        content.setOpaque(false);
        content.add(left, BorderLayout.WEST);
        content.add(right, BorderLayout.CENTER);

        add(UI.page(UI.header("Your conversations", "Support", "Ask a question and follow up with our team in one place.", newTicket), content));
        load(-1);
    }

    private void load(int selectId) {
        listModel.clear();
        List<SupportTicket> tickets = support.getTicketsFor(customer);
        for (SupportTicket t : tickets) listModel.addElement(t);
        listTitle.setText("<html>Your enquiries <span style='color:" + Theme.hex(Theme.TEXT_MUTED) + ";font-weight:normal'>" + tickets.size() + "</span></html>");
        leftCards.show(leftBody, tickets.isEmpty() ? "empty" : "list");
        for (int i = 0; i < listModel.size(); i++) {
            if (listModel.get(i).getTicketId() == selectId) list.setSelectedIndex(i);
        }
        showSelected();
    }

    private void showSelected() {
        SupportTicket t = list.getSelectedValue();
        if (t == null) {
            rightCards.show(rightBody, "empty");
            return;
        }
        rightCards.show(rightBody, "conv");
        convTitle.setText(t.getSubject());
        convMeta.setText("Ticket #" + t.getTicketId() + "  ·  " + t.getStatus() + "  ·  opened " + Format.dateTime(t.getCreatedAt()));
        conversation.setText(conversationText(t));
        conversation.setCaretPosition(0);
        boolean open = !SupportTicket.CLOSED.equals(t.getStatus());
        send.setEnabled(open);
        reply.setEnabled(open);
    }

    /** Shared with the staff screen: the whole ticket as readable text. */
    static String conversationText(SupportTicket t) {
        StringBuilder sb = new StringBuilder();
        sb.append("--- ").append(Format.safe(t.getCustomerName()).isEmpty() ? "Customer" : t.getCustomerName())
          .append(", ").append(Format.dateTime(t.getCreatedAt())).append(" ---\n");
        sb.append(t.getMessage()).append("\n\n");
        if (t.getResponse() != null && !t.getResponse().isBlank()) {
            sb.append("===== SmartShip replies =====\n").append(t.getResponse()).append('\n');
        } else {
            sb.append("(No reply yet – we'll get back to you soon.)\n");
        }
        if (SupportTicket.CLOSED.equals(t.getStatus())) sb.append("\nThis enquiry is closed.");
        return sb.toString();
    }

    private void openTicket() {
        JComboBox<String> topic = UI.combo(SupportController.TOPICS);
        JTextField subject = UI.field("Short summary");
        JTextArea message = UI.textArea(6);
        JScrollPane ms = new JScrollPane(message);
        ms.setPreferredSize(new Dimension(420, 140));
        UI.Form f = new UI.Form().add("Topic", topic).add("Subject", subject).add("Message", ms)
                .addWide(UI.muted("Include your tracking number if it's about a shipment."));

        while (UI.formDialog(this, "New enquiry", f.panel())) {
            String err = support.openTicket(customer, (String) topic.getSelectedItem(), subject.getText(), message.getText());
            if (err == null) {
                load(-1);
                if (!listModel.isEmpty()) list.setSelectedIndex(0);
                return;
            }
            UI.warn(this, err);
        }
    }

    private void sendReply() {
        SupportTicket t = list.getSelectedValue();
        if (t == null) return;
        String err = support.customerReply(t, reply.getText());
        if (err != null) { UI.warn(this, err); return; }
        reply.setText("");
        load(t.getTicketId());
    }

    /** One enquiry in the list: subject, status and date. */
    private static class TicketRenderer extends JPanel implements ListCellRenderer<SupportTicket> {
        private final JLabel subject = new JLabel(), meta = new JLabel(), status = new JLabel();

        TicketRenderer() {
            super(new BorderLayout(12, 4));
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER), new EmptyBorder(12, 12, 12, 12)));
            subject.setFont(Theme.bold(14));
            meta.setFont(Theme.regular(13));
            status.setFont(Theme.bold(12));
            JPanel text = new JPanel(new GridLayout(2, 1, 0, 4));
            text.setOpaque(false);
            text.add(subject);
            text.add(meta);
            add(new JLabel(Icons.get("chat", 22, Theme.PRIMARY_DARK)), BorderLayout.WEST);
            add(text, BorderLayout.CENTER);
            add(status, BorderLayout.EAST);
        }

        @Override
        public Component getListCellRendererComponent(JList<? extends SupportTicket> l, SupportTicket t, int i,
                                                      boolean sel, boolean focus) {
            setBackground(sel ? Theme.SELECTION : Theme.CARD);
            subject.setText(t.getSubject());
            subject.setForeground(Theme.TEXT);
            meta.setText("#" + t.getTicketId() + " · " + Format.dateTime(t.getUpdatedAt()));
            meta.setForeground(Theme.TEXT_MUTED);
            status.setText(t.getStatus());
            status.setForeground(Theme.statusColor(t.getStatus()));
            return this;
        }
    }
}
