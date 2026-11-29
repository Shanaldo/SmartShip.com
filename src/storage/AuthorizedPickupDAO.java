package storage;

import model.AuthorizedPickup;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** AuthorizedPickupDAO – SQL for the authorized_pickups table. */
public class AuthorizedPickupDAO {

    private static AuthorizedPickup map(ResultSet rs) throws SQLException {
        AuthorizedPickup p = new AuthorizedPickup();
        p.setPickupId(rs.getInt("pickup_id"));
        p.setCustomerId(rs.getString("customer_id"));
        p.setFullName(rs.getString("full_name"));
        p.setPhone(rs.getString("phone"));
        p.setRelationship(rs.getString("relationship"));
        return p;
    }

    public List<AuthorizedPickup> findByCustomer(String customerId) {
        return Database.query("SELECT * FROM authorized_pickups WHERE customer_id = ? ORDER BY full_name",
                AuthorizedPickupDAO::map, customerId);
    }

    public int insert(AuthorizedPickup p) {
        return Database.insert("INSERT INTO authorized_pickups (customer_id, full_name, phone, relationship) VALUES (?,?,?,?)",
                p.getCustomerId(), p.getFullName(), p.getPhone(), p.getRelationship());
    }

    /** Deletes only if the row belongs to that customer. */
    public boolean delete(int pickupId, String customerId) {
        return Database.update("DELETE FROM authorized_pickups WHERE pickup_id = ? AND customer_id = ?",
                pickupId, customerId) == 1;
    }
}
