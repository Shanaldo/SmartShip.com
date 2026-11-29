package storage;

import model.Customer;
import model.Shipment;
import model.ShipmentStatus;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * ShipmentDAO
 * -----------
 * All SQL for the shipment table.
 *
 * Every SELECT joins:
 *   - customers  → so each Shipment carries its full Customer (name, TRN, email…)
 *   - payments   → so amountPaid / paymentDate come from the real payment records
 * This is why screens no longer need to read shipments.txt to find a TRN.
 */
public class ShipmentDAO {

    private static final String SELECT =
            "SELECT s.*, "
          + "c.username AS c_username, c.email AS c_email, c.trn AS c_trn, c.phone AS c_phone, "
          + "c.address AS c_address, c.status AS c_status, "
          + "p.paid_total, p.last_paid "
          + "FROM shipment s "
          + "LEFT JOIN customers c ON c.customer_id = s.customer_id "
          + "LEFT JOIN (SELECT shipment_id, SUM(amount) AS paid_total, MAX(paid_at) AS last_paid "
          + "           FROM payments WHERE status = 'Completed' GROUP BY shipment_id) p "
          + "       ON p.shipment_id = s.shipment_id ";

    private static Shipment map(ResultSet rs) throws SQLException {
        Shipment s = new Shipment();
        s.setShipmentId(rs.getInt("shipment_id"));
        s.setCustomerIdForDb(rs.getString("customer_id"));

        if (rs.getString("c_username") != null) {
            Customer c = new Customer();
            c.setCustomerId(rs.getString("customer_id"));
            c.setUsername(rs.getString("c_username"));
            c.setEmail(rs.getString("c_email"));
            c.setTrn(rs.getString("c_trn"));
            c.setPhone(rs.getString("c_phone"));
            c.setAddress(rs.getString("c_address"));
            c.setStatus(rs.getString("c_status"));
            s.setCustomer(c);
        }

        s.setTrackingNumber(rs.getString("tracking_number"));
        s.setSenderName(rs.getString("sender_name"));
        s.setSenderPhone(rs.getString("sender_phone"));
        s.setSenderAddress(rs.getString("sender_address"));
        s.setRecipientName(rs.getString("recipient_name"));
        s.setRecipientPhone(rs.getString("recipient_phone"));
        s.setRecipientAddress(rs.getString("recipient_address"));
        s.setWeight(rs.getDouble("weight"));
        s.setLength(rs.getDouble("length"));
        s.setWidth(rs.getDouble("width"));
        s.setHeight(rs.getDouble("height"));
        s.setDistance(rs.getDouble("distance_km"));
        s.setType(rs.getString("shipment_type"));
        s.setZone(rs.getString("distination_zone"));      // column name kept from the original database
        String status = rs.getString("status");
        s.setStatus(status == null || status.isBlank() ? ShipmentStatus.PENDING : status);
        s.setDriverLicense(rs.getString("driver_id"));
        s.setAssignedDriver(rs.getString("assigned_driver"));
        s.setCreatedDate(Database.dateTime(rs, "created_at"));
        s.setAmountPaid(rs.getDouble("paid_total"));
        s.setPaymentDate(Database.dateTime(rs, "last_paid"));
        return s;
    }

    public List<Shipment> findAll() {
        return Database.query(SELECT + "ORDER BY s.shipment_id DESC", ShipmentDAO::map);
    }

    public Shipment findById(int shipmentId) {
        return Database.queryOne(SELECT + "WHERE s.shipment_id = ?", ShipmentDAO::map, shipmentId);
    }

    public Shipment findByTracking(String trackingNumber) {
        return Database.queryOne(SELECT + "WHERE s.tracking_number = ?", ShipmentDAO::map, trackingNumber);
    }

    public List<Shipment> findByCustomer(String customerId) {
        return Database.query(SELECT + "WHERE s.customer_id = ? ORDER BY s.shipment_id DESC",
                ShipmentDAO::map, customerId);
    }

    public List<Shipment> findByDriver(String driverId) {
        return Database.query(SELECT + "WHERE s.driver_id = ? ORDER BY s.shipment_id DESC",
                ShipmentDAO::map, driverId);
    }

    public boolean trackingExists(String trackingNumber) {
        return Database.queryOne("SELECT 1 FROM shipment WHERE tracking_number = ?", rs -> 1, trackingNumber) != null;
    }

    /** Inserts a new shipment and returns its generated ID (or -1). */
    public int insert(Shipment s) {
        return Database.insert(
                "INSERT INTO shipment (customer_id, tracking_number, sender_name, sender_phone, sender_address, "
              + "recipient_name, recipient_phone, recipient_address, weight, length, width, height, distance_km, "
              + "shipment_type, distination_zone, status, driver_id, assigned_driver, created_at) "
              + "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,NOW())",
                s.getCustomerIdForDb(), s.getTrackingNumber(), s.getSenderName(), s.getSenderPhone(),
                s.getSenderAddress(), s.getRecipientName(), s.getRecipientPhone(), s.getRecipientAddress(),
                s.getWeight(), s.getLength(), s.getWidth(), s.getHeight(), s.getDistance(),
                s.getType(), s.getZone(), s.getStatus(), s.getDriverLicense(), s.getAssignedDriver());
    }

    public boolean updateStatus(int shipmentId, String newStatus) {
        return Database.update("UPDATE shipment SET status=? WHERE shipment_id=?", newStatus, shipmentId) == 1;
    }

    /** Sets the driver and the new status in one statement. Pass null driver values to unassign. */
    public boolean assignDriver(int shipmentId, String driverId, String driverName, String newStatus) {
        return Database.update("UPDATE shipment SET driver_id=?, assigned_driver=?, status=? WHERE shipment_id=?",
                driverId, driverName, newStatus, shipmentId) == 1;
    }

    /** When a driver is removed: unassign them, and put waiting packages back to Paid. */
    public boolean releaseDriver(String driverId) {
        return Database.update("UPDATE shipment SET status = CASE WHEN status = ? THEN ? ELSE status END, "
                        + "driver_id = NULL, assigned_driver = NULL WHERE driver_id = ?",
                ShipmentStatus.READY_FOR_PICKUP, ShipmentStatus.PAID, driverId) >= 0;
    }

    /** Keeps the driver's display name on shipments up to date after an edit. */
    public boolean renameDriver(String driverId, String newName) {
        return Database.update("UPDATE shipment SET assigned_driver=? WHERE driver_id=?", newName, driverId) >= 0;
    }
}
