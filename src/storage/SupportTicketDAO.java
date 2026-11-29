package storage;

import model.SupportTicket;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** SupportTicketDAO – SQL for the support_tickets table. */
public class SupportTicketDAO {

    private static final String SELECT =
            "SELECT t.*, c.username AS customer_name FROM support_tickets t "
          + "LEFT JOIN customers c ON c.customer_id = t.customer_id ";

    private static SupportTicket map(ResultSet rs) throws SQLException {
        SupportTicket t = new SupportTicket();
        t.setTicketId(rs.getInt("ticket_id"));
        t.setCustomerId(rs.getString("customer_id"));
        t.setCustomerName(rs.getString("customer_name"));
        t.setSubject(rs.getString("subject"));
        t.setMessage(rs.getString("message"));
        t.setResponse(rs.getString("response"));
        t.setRespondedBy(rs.getString("responded_by"));
        t.setStatus(rs.getString("status"));
        t.setCreatedAt(Database.dateTime(rs, "created_at"));
        t.setUpdatedAt(Database.dateTime(rs, "updated_at"));
        return t;
    }

    public List<SupportTicket> findAll() {
        return Database.query(SELECT + "ORDER BY (t.status = 'Open') DESC, t.updated_at DESC", SupportTicketDAO::map);
    }

    public List<SupportTicket> findByCustomer(String customerId) {
        return Database.query(SELECT + "WHERE t.customer_id = ? ORDER BY t.updated_at DESC",
                SupportTicketDAO::map, customerId);
    }

    public SupportTicket findById(int id) {
        return Database.queryOne(SELECT + "WHERE t.ticket_id = ?", SupportTicketDAO::map, id);
    }

    public int countOpen() {
        Integer n = Database.queryOne("SELECT COUNT(*) FROM support_tickets WHERE status = 'Open'", rs -> rs.getInt(1));
        return n == null ? 0 : n;
    }

    public int insert(SupportTicket t) {
        return Database.insert("INSERT INTO support_tickets (customer_id, subject, message, status, created_at, updated_at) "
                + "VALUES (?,?,?,'Open',NOW(),NOW())", t.getCustomerId(), t.getSubject(), t.getMessage());
    }

    public boolean respond(int ticketId, String response, String staffName) {
        return Database.update("UPDATE support_tickets SET response=?, responded_by=?, status='Answered', "
                + "updated_at=NOW() WHERE ticket_id=?", response, staffName, ticketId) == 1;
    }

    /** Customer follow-up: appended to the original message and the ticket re-opens. */
    public boolean addCustomerReply(int ticketId, String fullMessage) {
        return Database.update("UPDATE support_tickets SET message=?, status='Open', updated_at=NOW() WHERE ticket_id=?",
                fullMessage, ticketId) == 1;
    }

    public boolean updateStatus(int ticketId, String status) {
        return Database.update("UPDATE support_tickets SET status=?, updated_at=NOW() WHERE ticket_id=?",
                status, ticketId) == 1;
    }
}
