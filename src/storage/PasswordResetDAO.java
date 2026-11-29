package storage;

import java.time.LocalDateTime;

/**
 * PasswordResetDAO
 * ----------------
 * One-time password-reset codes (table password_resets). Only a hash of each
 * code is stored, never the code itself.
 */
public class PasswordResetDAO {

    /** The newest code for a customer. */
    public record Reset(int id, String codeHash, String channel, LocalDateTime createdAt,
                        LocalDateTime expiresAt, int attempts, boolean used) {}

    public Reset latest(String customerId) {
        return Database.queryOne("SELECT * FROM password_resets WHERE customer_id = ? ORDER BY reset_id DESC LIMIT 1",
                rs -> new Reset(rs.getInt("reset_id"), rs.getString("code_hash"), rs.getString("channel"),
                        Database.dateTime(rs, "created_at"), Database.dateTime(rs, "expires_at"),
                        rs.getInt("attempts"), rs.getInt("used") == 1),
                customerId);
    }

    /** Cancels any earlier unused codes, then stores the new one. */
    public boolean create(String customerId, String codeHash, String channel, LocalDateTime now, LocalDateTime expires) {
        Database.update("UPDATE password_resets SET used = 1 WHERE customer_id = ? AND used = 0", customerId);
        return Database.insert("INSERT INTO password_resets (customer_id, code_hash, channel, created_at, expires_at) "
                + "VALUES (?,?,?,?,?)", customerId, codeHash, channel, now, expires) > 0;
    }

    public void addAttempt(int id) {
        Database.update("UPDATE password_resets SET attempts = attempts + 1 WHERE reset_id = ?", id);
    }

    /** Marks the code as used. Returns false if it was already used (e.g. a second click). */
    public boolean markUsed(int id) {
        return Database.update("UPDATE password_resets SET used = 1 WHERE reset_id = ? AND used = 0", id) == 1;
    }

    /** Removes the attempt/expiry window: called when the code was not delivered. */
    public void cancel(int id) {
        Database.update("UPDATE password_resets SET used = 1 WHERE reset_id = ?", id);
    }
}
