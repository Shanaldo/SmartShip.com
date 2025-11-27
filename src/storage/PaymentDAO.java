package storage;

import model.Payment;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * PaymentDAO
 * ----------
 * Handles all DB operations for the payments table.
 */
public class PaymentDAO {

    // ---------- Helper: map a ResultSet row -> Payment ----------
    private Payment mapRow(ResultSet rs) throws SQLException {
        Payment p = new Payment();
        p.setPaymentId(rs.getInt("payment_id"));
        p.setCustomerTrn(rs.getString("customer_trn"));
        p.setShipmentId(rs.getString("shipment_id")); // numeric id stored as string in model
        p.setAmount(rs.getDouble("amount"));
        p.setMethod(rs.getString("method"));
        p.setStatus(rs.getString("status"));

        Timestamp ts = rs.getTimestamp("paid_at");
        if (ts != null) {
            p.setDateTime(ts.toLocalDateTime());
        }
        return p;
    }

    // ---------- INSERT ----------
    /** Insert a new payment/invoice. Sets generated payment_id back on the object. */
    public boolean insert(Payment p) {
        String sql = "INSERT INTO payments " +
                "(customer_trn, shipment_id, amount, method, status, paid_at) " +
                "VALUES (?, ?, ?, ?, ?, ?)";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            ps.setString(1, p.getCustomerTrn());
            ps.setString(2, p.getShipmentId());
            ps.setDouble(3, p.getAmount());
            ps.setString(4, p.getMethod());
            ps.setString(5, p.getStatus());

            LocalDateTime dt = p.getDateTime();
            if (dt == null) dt = LocalDateTime.now();
            ps.setTimestamp(6, Timestamp.valueOf(dt));

            int rows = ps.executeUpdate();
            if (rows != 1) return false;

            // get generated ID
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    p.setPaymentId(keys.getInt(1));
                }
            }

            return true;

        } catch (SQLException e) {
            System.out.println("[PaymentDAO.insert] DB error");
            e.printStackTrace();
            return false;
        }
    }

    // ---------- READ ----------
    public Payment findById(int id) {
        String sql = "SELECT * FROM payments WHERE payment_id = ?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }

        } catch (SQLException e) {
            System.out.println("[PaymentDAO.findById] DB error");
            e.printStackTrace();
        }
        return null;
    }

    /** All payments. */
    public List<Payment> findAll() {
        List<Payment> list = new ArrayList<>();
        String sql = "SELECT * FROM payments ORDER BY paid_at DESC";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }

        } catch (SQLException e) {
            System.out.println("[PaymentDAO.findAll] DB error");
            e.printStackTrace();
        }
        return list;
    }

    /** All payments for a specific customer TRN. */
    public List<Payment> findByCustomerTrn(String trn) {
        List<Payment> list = new ArrayList<>();
        String sql = "SELECT * FROM payments WHERE customer_trn = ? ORDER BY paid_at DESC";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, trn);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }

        } catch (SQLException e) {
            System.out.println("[PaymentDAO.findByCustomerTrn] DB error");
            e.printStackTrace();
        }
        return list;
    }

    /** All payments for a specific shipment (shipment_id column). */
    public List<Payment> findByShipment(String shipmentId) {
        List<Payment> list = new ArrayList<>();
        String sql = "SELECT * FROM payments WHERE shipment_id = ? ORDER BY paid_at DESC";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, shipmentId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }

        } catch (SQLException e) {
            System.out.println("[PaymentDAO.findByShipment] DB error");
            e.printStackTrace();
        }
        return list;
    }

    /** Find the most recent payment (or invoice) for a shipment. */
    public Payment findLatestForShipment(String shipmentId) {
        String sql = "SELECT * FROM payments " +
                     "WHERE shipment_id = ? " +
                     "ORDER BY paid_at DESC, payment_id DESC LIMIT 1";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, shipmentId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }

        } catch (SQLException e) {
            System.out.println("[PaymentDAO.findLatestForShipment] DB error");
            e.printStackTrace();
        }
        return null;
    }

    // ---------- UNPAID + COMPLETED LISTS FOR CLERK PANEL ----------

    /** All UNPAID invoices, with optional TRN + shipment filters. */
    public List<Payment> findUnpaid(String trnFilter, String shipmentFilter) {
        List<Payment> list = new ArrayList<>();

        StringBuilder sql = new StringBuilder(
                "SELECT * FROM payments WHERE status = 'Unpaid'"
        );
        List<Object> params = new ArrayList<>();

        if (trnFilter != null && !trnFilter.isBlank()) {
            sql.append(" AND customer_trn = ?");
            params.add(trnFilter.trim());
        }

        if (shipmentFilter != null && !shipmentFilter.isBlank()) {
            sql.append(" AND shipment_id = ?");
            params.add(shipmentFilter.trim());
        }

        sql.append(" ORDER BY paid_at DESC, payment_id DESC");

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }

        } catch (SQLException e) {
            System.out.println("[PaymentDAO.findUnpaid] DB error");
            e.printStackTrace();
        }

        return list;
    }

    /** All COMPLETED payments (history), TRN filter. */
    public List<Payment> findCompleted(String trnFilter) {
        List<Payment> list = new ArrayList<>();

        StringBuilder sql = new StringBuilder(
                "SELECT * FROM payments WHERE status = 'Completed'"
        );
        List<Object> params = new ArrayList<>();

        if (trnFilter != null && !trnFilter.isBlank()) {
            sql.append(" AND customer_trn = ?");
            params.add(trnFilter.trim());
        }

        sql.append(" ORDER BY paid_at DESC, payment_id DESC");

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    list.add(mapRow(rs));
                }
            }

        } catch (SQLException e) {
            System.out.println("[PaymentDAO.findCompleted] DB error");
            e.printStackTrace();
        }

        return list;
    }

    // ---------- UPDATE ----------
    /** Full update. */
    public boolean update(Payment p) {
        String sql = "UPDATE payments SET " +
                "customer_trn=?, shipment_id=?, amount=?, method=?, status=?, paid_at=? " +
                "WHERE payment_id=?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, p.getCustomerTrn());
            ps.setString(2, p.getShipmentId());
            ps.setDouble(3, p.getAmount());
            ps.setString(4, p.getMethod());
            ps.setString(5, p.getStatus());

            LocalDateTime dt = p.getDateTime();
            if (dt == null) dt = LocalDateTime.now();
            ps.setTimestamp(6, Timestamp.valueOf(dt));

            ps.setInt(7, p.getPaymentId());

            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("[PaymentDAO.update] DB error");
            e.printStackTrace();
            return false;
        }
    }

    /** Update just method + status. */
    public boolean updateStatusAndMethod(int paymentId, String method, String status) {
        String sql = "UPDATE payments SET method=?, status=? WHERE payment_id=?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, method);
            ps.setString(2, status);
            ps.setInt(3, paymentId);

            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("[PaymentDAO.updateStatusAndMethod] DB error");
            e.printStackTrace();
            return false;
        }
    }

    // ---------- DELETE ----------
    public boolean delete(int paymentId) {
        String sql = "DELETE FROM payments WHERE payment_id=?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, paymentId);
            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("[PaymentDAO.delete] DB error");
            e.printStackTrace();
            return false;
        }
    }
}
