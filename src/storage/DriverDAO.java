package storage;

import model.Driver;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * DriverDAO
 * ---------
 * All SQL for the drivers table. driver_id is the licence number.
 */
public class DriverDAO {

    private static final String COLUMNS =
            "driver_id, username, password, fname, lname, phone_number, vehicle_type, vehicle_capacity, status";

    private static Driver map(ResultSet rs) throws SQLException {
        Driver d = new Driver();
        d.setLicenseNumber(rs.getString("driver_id"));
        d.setUsername(rs.getString("username"));
        d.setPassword(rs.getString("password"));
        d.setFname(rs.getString("fname"));
        d.setLname(rs.getString("lname"));
        d.setPhoneNumber(rs.getString("phone_number"));
        d.setVehicleType(rs.getString("vehicle_type"));
        d.setVehicleCapacity(rs.getInt("vehicle_capacity"));   // after type, so a saved "Other" capacity wins
        d.setStatus(rs.getString("status"));
        return d;
    }

    public List<Driver> findAll() {
        return Database.query("SELECT " + COLUMNS + " FROM drivers ORDER BY lname, fname", DriverDAO::map);
    }

    public Driver findById(String driverId) {
        return Database.queryOne("SELECT " + COLUMNS + " FROM drivers WHERE driver_id = ?", DriverDAO::map, driverId);
    }

    /** Drivers log in with their licence number (also stored as username). */
    public Driver findByLoginIdentifier(String identifier) {
        return Database.queryOne("SELECT " + COLUMNS + " FROM drivers WHERE driver_id = ? OR username = ? LIMIT 1",
                DriverDAO::map, identifier, identifier);
    }

    public boolean exists(String driverId) {
        return Database.queryOne("SELECT 1 FROM drivers WHERE driver_id = ?", rs -> 1, driverId) != null;
    }

    public boolean insert(Driver d) {
        return Database.update("INSERT INTO drivers (" + COLUMNS + ") VALUES (?,?,?,?,?,?,?,?,?)",
                d.getLicenseNumber(), d.getUsername(), d.getPassword(), d.getFname(), d.getLname(),
                d.getPhoneNumber(), d.getVehicleType(), d.getVehicleCapacity(), d.getStatus()) == 1;
    }

    /** Updates details but NOT the password – editing a driver no longer resets it. */
    public boolean updateDetails(Driver d) {
        return Database.update("UPDATE drivers SET fname=?, lname=?, phone_number=?, vehicle_type=?, "
                        + "vehicle_capacity=?, status=? WHERE driver_id=?",
                d.getFname(), d.getLname(), d.getPhoneNumber(), d.getVehicleType(),
                d.getVehicleCapacity(), d.getStatus(), d.getLicenseNumber()) == 1;
    }

    public boolean updateStatus(String driverId, String status) {
        return Database.update("UPDATE drivers SET status=? WHERE driver_id=?", status, driverId) == 1;
    }

    public boolean updatePassword(String driverId, String hashedPassword) {
        return Database.update("UPDATE drivers SET password=? WHERE driver_id=?", hashedPassword, driverId) == 1;
    }

    public boolean delete(String driverId) {
        return Database.update("DELETE FROM drivers WHERE driver_id=?", driverId) == 1;
    }
}
