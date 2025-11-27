package storage;

import model.Driver;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DriverDAO {

    // ---------- READ ALL ----------
    public List<Driver> findAll() {
        List<Driver> list = new ArrayList<>();

        String sql = "SELECT driver_id, username, password, fname, lname, " +
                     "phone_number, vehicle_type, vehicle_capacity, status " +
                     "FROM drivers";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Driver d = new Driver();

                d.setLicenseNumber(rs.getString("driver_id"));
                d.setUsername(rs.getString("username"));
                d.setPassword(rs.getString("password"));
                d.setFname(rs.getString("fname"));
                d.setLname(rs.getString("lname"));
                d.setPhoneNumber(rs.getString("phone_number"));
                d.setVehicleType(rs.getString("vehicle_type"));
                d.setVehicleCapacity(rs.getInt("vehicle_capacity"));
                d.setStatus(rs.getString("status"));

                list.add(d);
            }

        } catch (SQLException e) {
            System.out.println("[DriverDAO.findAll] DB error");
            e.printStackTrace();
        }

        return list;
    }

    // ---------- INSERT ----------
    public boolean insert(Driver d) {
        String sql =
            "INSERT INTO drivers " +
            "(driver_id, username, password, fname, lname, phone_number, " +
            " vehicle_type, vehicle_capacity, status) " +
            "VALUES (?,?,?,?,?,?,?,?,?)";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, d.getLicenseNumber());
            ps.setString(2, d.getUsername());
            ps.setString(3, d.getPassword());
            ps.setString(4, d.getFname());
            ps.setString(5, d.getLname());
            ps.setString(6, d.getPhoneNumber());
            ps.setString(7, d.getVehicleType());
            ps.setInt(8, d.getVehicleCapacity());
            ps.setString(9, d.getStatus());

            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("[DriverDAO.insert] DB error");
            e.printStackTrace();
            return false;
        }
    }

    // ---------- FIND BY ID ----------
    public Driver findById(String driverId) {
        String sql =
            "SELECT driver_id, username, password, fname, lname, " +
            "phone_number, vehicle_type, vehicle_capacity, status " +
            "FROM drivers WHERE driver_id = ?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, driverId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Driver d = new Driver();

                    d.setLicenseNumber(rs.getString("driver_id"));
                    d.setUsername(rs.getString("username"));
                    d.setPassword(rs.getString("password"));
                    d.setFname(rs.getString("fname"));
                    d.setLname(rs.getString("lname"));
                    d.setPhoneNumber(rs.getString("phone_number"));
                    d.setVehicleType(rs.getString("vehicle_type"));
                    d.setVehicleCapacity(rs.getInt("vehicle_capacity"));
                    d.setStatus(rs.getString("status"));

                    return d;
                }
            }

        } catch (SQLException e) {
            System.out.println("[DriverDAO.findById] DB error");
            e.printStackTrace();
        }

        return null;
    }

    // ---------- UPDATE ----------
    public boolean update(Driver d) {
        String sql =
            "UPDATE drivers SET " +
            "username=?, password=?, fname=?, lname=?, phone_number=?, " +
            "vehicle_type=?, vehicle_capacity=?, status=? " +
            "WHERE driver_id=?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, d.getUsername());
            ps.setString(2, d.getPassword());
            ps.setString(3, d.getFname());
            ps.setString(4, d.getLname());
            ps.setString(5, d.getPhoneNumber());
            ps.setString(6, d.getVehicleType());
            ps.setInt(7, d.getVehicleCapacity());
            ps.setString(8, d.getStatus());
            ps.setString(9, d.getLicenseNumber());

            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("[DriverDAO.update] DB error");
            e.printStackTrace();
            return false;
        }
    }

    // ---------- DELETE ----------
    public boolean delete(String driverId) {
        String sql = "DELETE FROM drivers WHERE driver_id=?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, driverId);
            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("[DriverDAO.delete] DB error");
            e.printStackTrace();
            return false;
        }
    }
}
