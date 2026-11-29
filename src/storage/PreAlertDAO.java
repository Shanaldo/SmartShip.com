package storage;

import model.PreAlert;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/** PreAlertDAO – SQL for the pre_alerts table. */
public class PreAlertDAO {

    private static final String SELECT =
            "SELECT a.*, c.username AS customer_name FROM pre_alerts a "
          + "LEFT JOIN customers c ON c.customer_id = a.customer_id ";

    private static PreAlert map(ResultSet rs) throws SQLException {
        PreAlert a = new PreAlert();
        a.setAlertId(rs.getInt("alert_id"));
        a.setCustomerId(rs.getString("customer_id"));
        a.setCustomerName(rs.getString("customer_name"));
        a.setCarrier(rs.getString("carrier"));
        a.setCarrierTracking(rs.getString("carrier_tracking"));
        a.setDescription(rs.getString("description"));
        a.setDeclaredValue(rs.getDouble("declared_value"));
        a.setExpectedDate(Database.date(rs, "expected_date"));
        a.setStatus(rs.getString("status"));
        a.setCreatedAt(Database.dateTime(rs, "created_at"));
        return a;
    }

    public List<PreAlert> findAll() {
        return Database.query(SELECT + "ORDER BY a.created_at DESC", PreAlertDAO::map);
    }

    public List<PreAlert> findByCustomer(String customerId) {
        return Database.query(SELECT + "WHERE a.customer_id = ? ORDER BY a.created_at DESC",
                PreAlertDAO::map, customerId);
    }

    public int insert(PreAlert a) {
        return Database.insert("INSERT INTO pre_alerts (customer_id, carrier, carrier_tracking, description, "
                        + "declared_value, expected_date, status, created_at) VALUES (?,?,?,?,?,?,?,NOW())",
                a.getCustomerId(), a.getCarrier(), a.getCarrierTracking(), a.getDescription(),
                a.getDeclaredValue(), a.getExpectedDate(), a.getStatus());
    }

    public boolean updateStatus(int alertId, String status) {
        return Database.update("UPDATE pre_alerts SET status=? WHERE alert_id=?", status, alertId) == 1;
    }

    /** Customers may delete an alert only while it is still awaiting arrival. */
    public boolean deleteIfAwaiting(int alertId, String customerId) {
        return Database.update("DELETE FROM pre_alerts WHERE alert_id=? AND customer_id=? AND status=?",
                alertId, customerId, PreAlert.AWAITING) == 1;
    }
}
