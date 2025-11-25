package controller;

import model.Driver;
import model.Shipment;
import storage.FileManager;

import java.util.ArrayList;
import java.util.List;

/**
 * DriverController
 * ----------------
 * Manages Driver objects separately from UserController.
 * Now also cleans up shipments when a driver is removed.
 */
public class DriverController {

    private final List<Driver> drivers;

    public DriverController() {
        this.drivers = new ArrayList<>();
        loadDrivers();
    }

    // ---------- Load / Save ----------

    public void loadDrivers() {
        try {
            drivers.clear();
            drivers.addAll(FileManager.loadDrivers());
        } catch (Exception e) {
            System.out.println("No drivers file yet. Starting fresh.");
        }
    }

    public void saveDrivers() {
        FileManager.saveDrivers(drivers);
    }

    // ---------- CRUD Methods ----------

    public void addDriver(Driver driver) {
        drivers.add(driver);
        saveDrivers();
    }

    public void updateDriver(Driver updatedDriver) {
        for (int i = 0; i < drivers.size(); i++) {
            if (drivers.get(i).getLicenseNumber()
                    .equalsIgnoreCase(updatedDriver.getLicenseNumber())) {
                drivers.set(i, updatedDriver);
                saveDrivers();
                return;
            }
        }
    }

    /**
     * Remove a driver AND automatically unassign them from any shipments.
     */
    public void removeDriver(String licence) {
        if (licence == null || licence.trim().isEmpty()) return;
        String licTrim = licence.trim();

        // 1) Remove driver from list
        boolean removed = drivers.removeIf(d ->
                d.getLicenseNumber() != null &&
                d.getLicenseNumber().equalsIgnoreCase(licTrim));

        if (!removed) return;

        // Save updated drivers
        saveDrivers();

        // 2) Unassign this driver from shipments
        List<Shipment> shipments = FileManager.loadShipments();
        boolean changed = false;

        for (Shipment s : shipments) {
            String shipLic = s.getDriverLicense();
            if (shipLic != null && shipLic.equalsIgnoreCase(licTrim)) {
                s.setAssignedDriver("");   // clear name
                s.setDriverLicense("");    // clear licence
                changed = true;
            }
        }

        if (changed) {
            FileManager.saveShipments(shipments);
        }
    }

    // ---------- Queries ----------

    public List<Driver> getAllDrivers() {
        return new ArrayList<>(drivers);
    }

    public Driver findByLicence(String licence) {
        for (Driver d : drivers) {
            if (d.getLicenseNumber().equalsIgnoreCase(licence)) {
                return d;
            }
        }
        return null;
    }

    public Driver findByUsername(String username) {
        for (Driver d : drivers) {
            if (d.getUsername().equalsIgnoreCase(username)) {
                return d;
            }
        }
        return null;
    }
}
