package storage;

import model.CreditTransaction;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** CreditDAO – the history of store-credit top-ups and payments (credit_transactions table). */
public class CreditDAO {

    private static CreditTransaction map(ResultSet rs) throws SQLException {
        CreditTransaction t = new CreditTransaction();
        t.setTransactionId(rs.getInt("transaction_id"));
        t.setCustomerId(rs.getString("customer_id"));
        t.setAmount(rs.getDouble("amount"));
        t.setType(rs.getString("type"));
        t.setNote(rs.getString("note"));
        t.setCreatedAt(Database.dateTime(rs, "created_at"));
        return t;
    }

    public List<CreditTransaction> findByCustomer(String customerId) {
        return Database.query("SELECT * FROM credit_transactions WHERE customer_id = ? "
                + "ORDER BY created_at DESC, transaction_id DESC", CreditDAO::map, customerId);
    }

    public int insert(String customerId, double amount, String type, String note) {
        return Database.insert("INSERT INTO credit_transactions (customer_id, amount, type, note, created_at) "
                + "VALUES (?,?,?,?,NOW())", customerId, amount, type, note);
    }
}
