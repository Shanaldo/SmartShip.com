package controller;

import model.Driver;
import model.Shipment;
import model.ShipmentStatus;
import storage.Database;
import storage.DriverDAO;
import storage.FileManager;
import storage.ShipmentDAO;
import util.PasswordUtil;
import util.Validators;

import java.util.*;
import java.util.stream.Collectors;

/**
 * DriverController
 * ----------------
 * Adding, editing and removing drivers, and driver passwords.
 *
 * Each driver's list of packages is worked out from the shipment table
 * every time drivers are loaded, so capacity checks always use real data.
 */
public class DriverController {

    public static final String[] VEHICLE_TYPES = {"Truck", "Van", "Car", "Bike", "Other"};
    public static final String[] STATUSES = {Driver.STATUS_AVAILABLE, Driver.STATUS_OFF_DUTY};

    private final DriverDAO driverDAO = new DriverDAO();
    private final ShipmentDAO shipmentDAO = new ShipmentDAO();

    /** All drivers, each with their current packages filled in. */
    public List<Driver> getAllDrivers() {
        List<Driver> drivers = driverDAO.findAll();
        Map<String, List<String>> active = new HashMap<>();
        for (Shipment s : shipmentDAO.findAll()) {
            if (s.hasDriver() && ShipmentStatus.isActiveForDriver(s.getStatus())) {
                active.computeIfAbsent(s.getDriverLicense().toUpperCase(), k -> new ArrayList<>())
                        .add(s.getTrackingNumber());
            }
        }
        for (Driver d : drivers) {
            d.setActivePackages(active.getOrDefault(d.getLicenseNumber().toUpperCase(), List.of()));
        }
        return drivers;
    }

    /** Drivers who are on duty and have room for another package. */
    public List<Driver> getAvailableDrivers() {
        return getAllDrivers().stream().filter(Driver::isAvailable).collect(Collectors.toList());
    }

    public Driver findByLicence(String licence) {
        if (licence == null) return null;
        return getAllDrivers().stream()
                .filter(d -> d.getLicenseNumber().equalsIgnoreCase(licence.trim()))
                .findFirst().orElse(null);
    }

    /** New driver: licence is the login, password starts as "driver123" (changed at first login). */
    public synchronized String addDriver(Driver d) {
        String err = validate(d);
        if (err != null) return err;
        if (driverDAO.exists(d.getLicenseNumber())) return "A driver with licence " + d.getLicenseNumber() + " already exists.";
        d.setUsername(d.getLicenseNumber());
        d.setPassword(PasswordUtil.hash(Driver.DEFAULT_PASSWORD));
        if (!driverDAO.insert(d)) return "Could not save the driver: " + Database.getLastError();
        backup();
        return null;
    }

    /** Saves details. Password and licence are not changed. */
    public synchronized String updateDriver(Driver d) {
        String err = validate(d);
        if (err != null) return err;
        Driver current = findByLicence(d.getLicenseNumber());
        if (current != null && d.getVehicleCapacity() < current.getNumOfPackages()) {
            return "Capacity can't be lower than the " + current.getNumOfPackages() + " packages this driver is carrying.";
        }
        if (!driverDAO.updateDetails(d)) return "Could not update the driver: " + Database.getLastError();
        shipmentDAO.renameDriver(d.getLicenseNumber(), d.getFullName());
        backup();
        return null;
    }

    /**
     * Removes a driver. Not allowed while they are out delivering. Packages
     * waiting for pickup go back to "Paid" so they can be given to someone else.
     */
    public synchronized String removeDriver(Driver d) {
        boolean inTransit = shipmentDAO.findByDriver(d.getLicenseNumber()).stream()
                .anyMatch(s -> ShipmentStatus.IN_TRANSIT.equals(s.getStatus()));
        if (inTransit) return d.getFullName() + " has packages in transit. Wait until they are delivered.";
        shipmentDAO.releaseDriver(d.getLicenseNumber());
        if (!driverDAO.delete(d.getLicenseNumber())) return "Could not remove the driver.";
        backup();
        FileManager.saveShipments(shipmentDAO.findAll());
        return null;
    }

    /** Driver's own on-duty / off-duty switch. */
    public String setDutyStatus(Driver d, String status) {
        if (!driverDAO.updateStatus(d.getLicenseNumber(), status)) return "Could not update your status.";
        d.setStatus(status);
        backup();
        return null;
    }

    public String changePassword(Driver d, String current, String newPassword) {
        Driver fresh = driverDAO.findById(d.getLicenseNumber());
        if (fresh == null || !PasswordUtil.matches(current, fresh.getPassword())) return "Your current password is incorrect.";
        if (!Validators.isStrongPassword(newPassword)) return Validators.PASSWORD_RULES;
        String h = PasswordUtil.hash(newPassword);
        if (!driverDAO.updatePassword(d.getLicenseNumber(), h)) return "Could not save the new password.";
        d.setPassword(h);
        return null;
    }

    public String resetPassword(Driver d) {
        return driverDAO.updatePassword(d.getLicenseNumber(), PasswordUtil.hash(Driver.DEFAULT_PASSWORD))
                ? null : "Could not reset the password.";
    }

    private String validate(Driver d) {
        if (!Validators.isNamePart(d.getFname()) || !Validators.isNamePart(d.getLname()))
            return "First and last name must start with a capital letter and contain letters only.";
        if (!Validators.isLicence(d.getLicenseNumber()))
            return "Licence # must be 4 digits followed by 2 capital letters (e.g. 1234AB).";
        if (!Validators.isPhone(d.getPhoneNumber()))
            return "Phone must be 10 digits or in the format 876-555-1234.";
        if (d.getVehicleCapacity() <= 0)
            return "Vehicle capacity must be at least 1 package.";
        d.setPhoneNumber(Validators.normalizePhone(d.getPhoneNumber()));
        return null;
    }

    private void backup() {
        FileManager.saveDrivers(driverDAO.findAll());
    }
}
