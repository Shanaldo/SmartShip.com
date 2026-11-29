package storage;

import model.Payment;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * PaymentDAO
 * ----------
 * All SQL for the payments table. One row per invoice; the row becomes a
 * payment record when it is marked Completed.
 */
public class PaymentDAO {

    private static Payment map(ResultSet rs) throws SQLException {
        Payment p = new Payment();
        p.setPaymentId(rs.getInt("payment_id"));
        p.setCustomerTrn(rs.getString("customer_trn"));
        p.setShipmentId(rs.getString("shipment_id"));
        p.setAmount(rs.getDouble("amount"));
        p.setMethod(rs.getString("method"));
        p.setStatus(rs.getString("status"));
        p.setDateTime(Database.dateTime(rs, "paid_at"));
        return p;
    }

    private static final String SELECT = "SELECT * FROM payments ";
    private static final String NEWEST = " ORDER BY paid_at DESC, payment_id DESC";

    public List<Payment> findAll() {
        return Database.query(SELECT + NEWEST, PaymentDAO::map);
    }

    public Payment findById(int id) {
        return Database.queryOne(SELECT + "WHERE payment_id = ?", PaymentDAO::map, id);
    }

    /** The current invoice/payment for a shipment (newest row that is not void). */
    public Payment findCurrentForShipment(String shipmentId) {
        return Database.queryOne(SELECT + "WHERE shipment_id = ? AND (status IS NULL OR status <> 'Void')"
                + NEWEST + " LIMIT 1", PaymentDAO::map, shipmentId);
    }

    public List<Payment> findByCustomerTrn(String trn) {
        return Database.query(SELECT + "WHERE customer_trn = ?" + NEWEST, PaymentDAO::map, trn);
    }

    public List<Payment> findByStatus(String status) {
        return Database.query(SELECT + "WHERE status = ?" + NEWEST, PaymentDAO::map, status);
    }

    /** Creates a new invoice row and returns its ID. */
    public int insert(Payment p) {
        return Database.insert("INSERT INTO payments (customer_trn, shipment_id, amount, method, status, paid_at) "
                        + "VALUES (?,?,?,?,?,NOW())",
                p.getCustomerTrn(), p.getShipmentId(), p.getAmount(), p.getMethod(), p.getStatus());
    }

    /** Re-quotes an unpaid invoice. */
    public boolean updateUnpaidAmount(int paymentId, double amount) {
        return Database.update("UPDATE payments SET amount=?, paid_at=NOW() WHERE payment_id=? AND status='Unpaid'",
                amount, paymentId) == 1;
    }

    /**
     * Marks an invoice as paid. The "AND status='Unpaid'" makes it safe: if two
     * people try to pay the same invoice, only the first one succeeds.
     */
    public boolean markPaid(int paymentId, String method) {
        return Database.update("UPDATE payments SET status='Completed', method=?, paid_at=NOW() "
                + "WHERE payment_id=? AND status='Unpaid'", method, paymentId) == 1;
    }

    public boolean markVoid(int paymentId) {
        return Database.update("UPDATE payments SET status='Void' WHERE payment_id=? AND status='Unpaid'",
                paymentId) == 1;
    }

    /** Used only to undo a credit payment if marking it paid failed. */
    public boolean revertToUnpaid(int paymentId) {
        return Database.update("UPDATE payments SET status='Unpaid', method='-' WHERE payment_id=?", paymentId) == 1;
    }

    /** Sum of all completed payments (manager reports). */
    public double totalRevenue() {
        Double d = Database.queryOne("SELECT COALESCE(SUM(amount),0) FROM payments WHERE status='Completed'",
                rs -> rs.getDouble(1));
        return d == null ? 0 : d;
    }
}
