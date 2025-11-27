package storage;

import model.Customer;
import model.Shipment;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ShipmentDAO {

    // ---------------- INSERT ----------------
    public boolean insert(Shipment s) {
        String sql = "INSERT INTO shipment " +
                "(customer_id, tracking_number, sender_name, sender_phone, sender_address, " +
                " recipient_name, recipient_phone, recipient_address, " +
                " weight, length, width, height, distance_km, " +
                " shipment_type, distination_zone, status, driver_id, assigned_driver) " +
                // 18 columns  → 18 placeholders
                "VALUES (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1,  s.getCustomerIdForDb());
            ps.setString(2,  s.getTrackingNumber());
            ps.setString(3,  s.getSenderName());
            ps.setString(4,  s.getSenderPhone());
            ps.setString(5,  s.getSenderAddress());

            ps.setString(6,  s.getRecipientName());
            ps.setString(7,  s.getRecipientPhone());
            ps.setString(8,  s.getRecipientAddress());

            ps.setDouble(9,  s.getWeight());
            ps.setDouble(10, s.getLength());
            ps.setDouble(11, s.getWidth());
            ps.setDouble(12, s.getHeight());
            ps.setDouble(13, s.getDistance());        // distance_km

            ps.setString(14, s.getType());            // shipment_type
            ps.setString(15, s.getZone());            // distination_zone (DB typo)
            ps.setString(16, s.getStatus());
            ps.setString(17, s.getDriverIdForDb());   // driver_id (licence # or null)
            ps.setString(18, s.getAssignedDriver());  // assigned_driver (full name or null)

            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("[ShipmentDAO.insert] DB error");
            e.printStackTrace();
            return false;
        }
    }

    // ---------------- MAP RESULTSET -> Shipment ----------------
    private Shipment mapRow(ResultSet rs) throws SQLException {
        Shipment s = new Shipment();

        s.setShipmentId(rs.getInt("shipment_id"));

        // customer_id stored in Shipment helper field
        String customerId = rs.getString("customer_id");
        s.setCustomerIdForDb(customerId);

        // username from JOIN (may be null if customer was deleted)
        String customerUsername = null;
        try {
            customerUsername = rs.getString("customer_username");
        } catch (SQLException ignored) {
            // column missing? then we probably did a simple SELECT * without join
        }

        if (customerUsername != null && !customerUsername.isBlank()) {
            Customer c = new Customer();
            c.setCustomerId(customerId);
            c.setUsername(customerUsername);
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
        s.setZone(rs.getString("distination_zone"));   // keep DB typo
        s.setStatus(rs.getString("status"));

        // Driver info from DB
        try {
            s.setAssignedDriver(rs.getString("assigned_driver"));
        } catch (SQLException ignored) {
            // older DB without column – ignore
        }
        s.setDriverLicense(rs.getString("driver_id"));

        return s;
    }

    // ---------------- SELECT ALL ----------------
    public List<Shipment> findAll() {
        List<Shipment> list = new ArrayList<>();

        String sql =
                "SELECT s.*, c.username AS customer_username " +
                "FROM shipment s " +
                "LEFT JOIN customers c ON s.customer_id = c.customer_id " +
                "ORDER BY s.shipment_id";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }

        } catch (SQLException e) {
            System.out.println("[ShipmentDAO.findAll] DB error");
            e.printStackTrace();
        }

        return list;
    }

    // ---------------- FIND BY ID ----------------
    public Shipment findById(int shipmentId) {
        String sql =
                "SELECT s.*, c.username AS customer_username " +
                "FROM shipment s " +
                "LEFT JOIN customers c ON s.customer_id = c.customer_id " +
                "WHERE s.shipment_id = ?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, shipmentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }

        } catch (SQLException e) {
            System.out.println("[ShipmentDAO.findById] DB error");
            e.printStackTrace();
        }
        return null;
    }

    // ---------------- UPDATE STATUS ----------------
    public boolean updateStatus(int shipmentId, String newStatus) {
        String sql = "UPDATE shipment SET status=? WHERE shipment_id=?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, newStatus);
            ps.setInt(2, shipmentId);
            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("[ShipmentDAO.updateStatus] DB error");
            e.printStackTrace();
            return false;
        }
    }

    // ---------------- ASSIGN DRIVER ----------------
    public boolean assignDriver(int shipmentId, String driverId, String driverName) {
        String sql = "UPDATE shipment SET driver_id=?, assigned_driver=? WHERE shipment_id=?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, driverId);      // e.g. licence #
            ps.setString(2, driverName);    // full name for display
            ps.setInt(3, shipmentId);

            int rows = ps.executeUpdate();
            if (rows != 1) {
                System.out.println("[ShipmentDAO.assignDriver] No rows updated for shipment_id=" + shipmentId);
            }
            return rows == 1;

        } catch (SQLException e) {
            System.out.println("[ShipmentDAO.assignDriver] DB error");
            e.printStackTrace();
            return false;
        }
    }

    // ---------------- CLEAR DRIVER FROM ALL SHIPMENTS ----------------
    public boolean clearDriver(String driverId) {
        String sql = "UPDATE shipment SET driver_id=NULL, assigned_driver=NULL WHERE driver_id=?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, driverId);
            ps.executeUpdate();  // don't care how many, just clear
            return true;

        } catch (SQLException e) {
            System.out.println("[ShipmentDAO.clearDriver] DB error");
            e.printStackTrace();
            return false;
        }
    }
}
