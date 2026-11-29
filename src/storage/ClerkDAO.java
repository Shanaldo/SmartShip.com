package storage;

import model.Clerk;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * ClerkDAO
 * --------
 * All SQL for the clerks table (now including email and phone, which the
 * original version lost on every restart).
 */
public class ClerkDAO {

    private static final String COLUMNS = "clerk_id, username, password, name, email, phone_number, status";

    private static Clerk map(ResultSet rs) throws SQLException {
        Clerk c = new Clerk();
        c.setClerkId(rs.getString("clerk_id"));
        c.setUsername(rs.getString("username"));
        c.setPassword(rs.getString("password"));
        c.setName(rs.getString("name"));
        c.setEmail(rs.getString("email"));
        c.setPhoneNumber(rs.getString("phone_number"));
        c.setStatus(rs.getString("status"));
        return c;
    }

    public List<Clerk> findAll() {
        return Database.query("SELECT " + COLUMNS + " FROM clerks ORDER BY clerk_id", ClerkDAO::map);
    }

    /** Login lookup by username or clerk ID. */
    public Clerk findByLoginIdentifier(String identifier) {
        return Database.queryOne("SELECT " + COLUMNS + " FROM clerks WHERE username = ? OR clerk_id = ? LIMIT 1",
                ClerkDAO::map, identifier, identifier);
    }

    public boolean usernameExists(String username) {
        return Database.queryOne("SELECT 1 FROM clerks WHERE username = ?", rs -> 1, username) != null;
    }

    /** Next free ID: C001, C002, ... */
    public String nextId() {
        Integer max = Database.queryOne(
                "SELECT MAX(CAST(SUBSTRING(clerk_id, 2) AS UNSIGNED)) FROM clerks WHERE clerk_id LIKE 'C%'",
                rs -> rs.getInt(1));
        return String.format("C%03d", (max == null ? 0 : max) + 1);
    }

    public boolean insert(Clerk c) {
        return Database.update("INSERT INTO clerks (" + COLUMNS + ") VALUES (?,?,?,?,?,?,?)",
                c.getClerkId(), c.getUsername(), c.getPassword(), c.getName(),
                c.getEmail(), c.getPhoneNumber(), c.getStatus()) == 1;
    }

    /** Updates details but NOT the password (that has its own method). */
    public boolean updateDetails(Clerk c) {
        return Database.update("UPDATE clerks SET name=?, email=?, phone_number=?, status=? WHERE clerk_id=?",
                c.getName(), c.getEmail(), c.getPhoneNumber(), c.getStatus(), c.getClerkId()) == 1;
    }

    public boolean updatePassword(String clerkId, String hashedPassword) {
        return Database.update("UPDATE clerks SET password=? WHERE clerk_id=?", hashedPassword, clerkId) == 1;
    }

    public boolean delete(String clerkId) {
        return Database.update("DELETE FROM clerks WHERE clerk_id=?", clerkId) == 1;
    }
}
