package storage;

import model.Customer;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * CustomerDAO
 * -----------
 * All SQL for the customers table.
 */
public class CustomerDAO {

    private static final String COLUMNS =
            "customer_id, username, password, email, trn, phone, address, status, pickup_location, credit_balance";

    static Customer map(ResultSet rs) throws SQLException {
        Customer c = new Customer();
        c.setCustomerId(rs.getString("customer_id"));
        c.setUsername(rs.getString("username"));
        c.setPassword(rs.getString("password"));
        c.setEmail(rs.getString("email"));
        c.setTrn(rs.getString("trn"));
        c.setPhone(rs.getString("phone"));
        c.setAddress(rs.getString("address"));
        c.setStatus(rs.getString("status"));
        c.setPickupLocation(rs.getString("pickup_location"));
        c.setCreditBalance(rs.getDouble("credit_balance"));
        return c;
    }

    public List<Customer> findAll() {
        return Database.query("SELECT " + COLUMNS + " FROM customers ORDER BY username", CustomerDAO::map);
    }

    public Customer findById(String customerId) {
        return Database.queryOne("SELECT " + COLUMNS + " FROM customers WHERE customer_id = ?",
                CustomerDAO::map, customerId);
    }

    public Customer findByTrn(String trn) {
        return Database.queryOne("SELECT " + COLUMNS + " FROM customers WHERE trn = ?", CustomerDAO::map, trn);
    }

    /**
     * Login lookup: identifier may be the TRN or the username (full name).
     * Returns a list because two customers can share a name; the TRN match comes first.
     */
    public List<Customer> findByLoginIdentifier(String identifier) {
        return Database.query("SELECT " + COLUMNS + " FROM customers WHERE trn = ? OR username = ? "
                        + "ORDER BY (trn = ?) DESC",
                CustomerDAO::map, identifier, identifier, identifier);
    }

    public boolean trnExists(String trn) {
        return Database.queryOne("SELECT 1 FROM customers WHERE trn = ?", rs -> 1, trn) != null;
    }

    public boolean insert(Customer c) {
        return Database.update("INSERT INTO customers (" + COLUMNS + ") VALUES (?,?,?,?,?,?,?,?,?,?)",
                c.getCustomerId(), c.getUsername(), c.getPassword(), c.getEmail(), c.getTrn(),
                c.getPhone(), c.getAddress(), c.getStatus(), c.getPickupLocation(), c.getCreditBalance()) == 1;
    }

    /** Updates profile fields. Password and credit have their own methods so they can't be overwritten by accident. */
    public boolean updateProfile(Customer c) {
        return Database.update("UPDATE customers SET username=?, email=?, phone=?, address=?, pickup_location=? "
                        + "WHERE customer_id=?",
                c.getUsername(), c.getEmail(), c.getPhone(), c.getAddress(), c.getPickupLocation(),
                c.getCustomerId()) == 1;
    }

    public boolean updatePassword(String customerId, String hashedPassword) {
        return Database.update("UPDATE customers SET password=? WHERE customer_id=?",
                hashedPassword, customerId) == 1;
    }

    public boolean updateStatus(String customerId, String status) {
        return Database.update("UPDATE customers SET status=? WHERE customer_id=?", status, customerId) == 1;
    }

    public double getCreditBalance(String customerId) {
        Double d = Database.queryOne("SELECT credit_balance FROM customers WHERE customer_id=?",
                rs -> rs.getDouble(1), customerId);
        return d == null ? 0 : d;
    }

    public boolean addCredit(String customerId, double amount) {
        return Database.update("UPDATE customers SET credit_balance = credit_balance + ? WHERE customer_id=?",
                amount, customerId) == 1;
    }

    /**
     * Takes credit only if the balance is high enough. The check and the
     * subtraction happen in one SQL statement, so two payments at the same
     * moment can never overdraw the account.
     */
    public boolean deductCredit(String customerId, double amount) {
        return Database.update("UPDATE customers SET credit_balance = credit_balance - ? "
                        + "WHERE customer_id=? AND credit_balance >= ?",
                amount, customerId, amount) == 1;
    }
}
