package storage;

import model.Customer;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class CustomerDAO {

    // ---------- Helper: map a ResultSet row -> Customer ----------
    private Customer mapRow(ResultSet rs) throws SQLException {
        Customer c = new Customer();
        c.setCustomerId(rs.getString("customer_id"));
        c.setUsername(rs.getString("username"));
        c.setPassword(rs.getString("password"));
        c.setEmail(rs.getString("email"));
        c.setTrn(rs.getString("trn"));
        c.setPhone(rs.getString("phone"));
        c.setAddress(rs.getString("address"));
        c.setStatus(rs.getString("status"));
        return c;
    }

    // ---------- READ: all customers ----------
    public List<Customer> findAll() {
        List<Customer> list = new ArrayList<>();

        String sql = "SELECT customer_id, username, password, email, trn, phone, address, status " +
                     "FROM customers";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }

        } catch (SQLException e) {
            System.out.println("[CustomerDAO.findAll] DB error:");
            e.printStackTrace();
        }
        return list;
    }

    // ---------- READ: by primary key ----------
    public Customer findById(String customerId) {
        String sql = "SELECT customer_id, username, password, email, trn, phone, address, status " +
                     "FROM customers WHERE customer_id = ?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, customerId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }

        } catch (SQLException e) {
            System.out.println("[CustomerDAO.findById] DB error:");
            e.printStackTrace();
        }
        return null;
    }

    // ---------- INSERT ----------
    public boolean insert(Customer c) {
        String sql = "INSERT INTO customers " +
                "(customer_id, username, password, email, trn, phone, address, status) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, c.getCustomerId());
            ps.setString(2, c.getUsername());
            ps.setString(3, c.getPassword());
            ps.setString(4, c.getEmail());
            ps.setString(5, c.getTrn());
            ps.setString(6, c.getPhone());
            ps.setString(7, c.getAddress());
            ps.setString(8, c.getStatus());

            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("[CustomerDAO.insert] DB error:");
            e.printStackTrace();
            return false;
        }
    }

    // ---------- UPDATE: full customer record ----------
    public boolean update(Customer c) {
        String sql = "UPDATE customers SET " +
                "username = ?, " +
                "password = ?, " +
                "email = ?, " +
                "trn = ?, " +
                "phone = ?, " +
                "address = ?, " +
                "status = ? " +
                "WHERE customer_id = ?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, c.getUsername());
            ps.setString(2, c.getPassword());  // password updated here
            ps.setString(3, c.getEmail());
            ps.setString(4, c.getTrn());
            ps.setString(5, c.getPhone());
            ps.setString(6, c.getAddress());   // address updated here
            ps.setString(7, c.getStatus());
            ps.setString(8, c.getCustomerId());

            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("[CustomerDAO.update] DB error:");
            e.printStackTrace();
            return false;
        }
    }

    // ---------- DELETE ----------
    /** Delete by primary key (customer_id). */
    public boolean deleteById(String customerId) {
        String sql = "DELETE FROM customers WHERE customer_id = ?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, customerId);
            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("[CustomerDAO.deleteById] DB error:");
            e.printStackTrace();
            return false;
        }
    }

    /** Delete by username OR TRN (which is handy for removeCustomer(identifier)). */
    public boolean deleteByUsernameOrTrn(String identifier) {
        String sql = "DELETE FROM customers WHERE username = ? OR trn = ?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, identifier);
            ps.setString(2, identifier);
            ps.executeUpdate();   
            return true;

        } catch (SQLException e) {
            System.out.println("[CustomerDAO.deleteByUsernameOrTrn] DB error:");
            e.printStackTrace();
            return false;
        }
    }

    // ---------- EXISTS checks ----------
    public boolean trnExists(String trn) {
        String sql = "SELECT 1 FROM customers WHERE trn = ? LIMIT 1";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, trn);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            System.out.println("[CustomerDAO.trnExists] DB error:");
            e.printStackTrace();
            return false;
        }
    }

    public boolean usernameExists(String username) {
        String sql = "SELECT 1 FROM customers WHERE username = ? LIMIT 1";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, username);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            System.out.println("[CustomerDAO.usernameExists] DB error:");
            e.printStackTrace();
            return false;
        }
    }

    // ---------- Update helpers (here because old code uses them) ----------
    public boolean updateAddress(Customer c) {
        String sql = "UPDATE customers SET address = ? WHERE trn = ?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, c.getAddress());
            ps.setString(2, c.getTrn());
            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("[CustomerDAO.updateAddress] DB error:");
            e.printStackTrace();
            return false;
        }
    }

    public boolean updatePassword(Customer c) {
        String sql = "UPDATE customers SET password = ? WHERE trn = ?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, c.getPassword());
            ps.setString(2, c.getTrn());
            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("[CustomerDAO.updatePassword] DB error:");
            e.printStackTrace();
            return false;
        }
    }

    // ---------- LOGIN ----------
    public Customer findByLogin(String identifier, String password) {
        String sql = "SELECT customer_id, username, password, email, trn, phone, address, status " +
                     "FROM customers " +
                     "WHERE (username = ? OR trn = ?) AND password = ? " +
                     "LIMIT 1";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, identifier);
            ps.setString(2, identifier);
            ps.setString(3, password);

            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next()) return null;
                return mapRow(rs);
            }

        } catch (SQLException e) {
            System.out.println("[CustomerDAO.findByLogin] DB error:");
            e.printStackTrace();
            return null;
        }
    }
}
