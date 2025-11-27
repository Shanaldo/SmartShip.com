package controller;

import model.Driver;
import storage.DriverDAO;
import storage.FileManager;
import storage.ShipmentDAO;   // <-- NEW

import java.util.ArrayList;
import java.util.List;

/**
 * DriverController
 * ----------------
 * Manages Driver objects using MySQL as the main storage
 * (via DriverDAO) and files as a backup (drivers.txt).
 */
public class DriverController {

    private final List<Driver> drivers;
    private final DriverDAO driverDAO;

    public DriverController() {
        this.drivers = new ArrayList<>();
        this.driverDAO = new DriverDAO();
        reloadDrivers();
    }

    // ---------- Load / Save ----------

    /**
     * Reload all drivers from the database and refresh file backup.
     */
    public void reloadDrivers() {
        drivers.clear();
        drivers.addAll(driverDAO.findAll());

        // backup to file 
        FileManager.saveDrivers(drivers);

        System.out.println("[DriverController] Reloaded " + drivers.size() + " driver(s) from DB.");
    }

    /**
     * Save current in-memory list to file backup only.
     * (While the DB is always updated directly via DAO.)
     */
    private void saveDriversBackup() {
        FileManager.saveDrivers(drivers);
    }

    // ---------- CRUD Methods ----------

    public boolean addDriver(Driver driver) {
        if (driver == null) return false;
        if (driver.getLicenseNumber() == null || driver.getLicenseNumber().isBlank()) {
            System.out.println("[DriverController] Cannot add driver without license number.");
            return false;
        }

        // 1) insert into DB
        boolean okDb = driverDAO.insert(driver);
        if (!okDb) {
            System.out.println("[DriverController] Failed to insert driver into DB.");
            return false;
        }

        // 2) keep in-memory + file backup
        drivers.add(driver);
        saveDriversBackup();
        System.out.println("[DriverController] Driver added: " +
                driver.getFullName() + " (" + driver.getLicenseNumber() + ")");
        return true;
    }

    public boolean updateDriver(Driver updatedDriver) {
        if (updatedDriver == null) return false;
        if (updatedDriver.getLicenseNumber() == null ||
                updatedDriver.getLicenseNumber().isBlank()) {
            return false;
        }

        // 1) update DB
        boolean okDb = driverDAO.update(updatedDriver);
        if (!okDb) {
            System.out.println("[DriverController] Failed to update driver in DB: " +
                    updatedDriver.getLicenseNumber());
            return false;
        }

        // 2) sync in-memory list
        for (int i = 0; i < drivers.size(); i++) {
            if (drivers.get(i).getLicenseNumber()
                    .equalsIgnoreCase(updatedDriver.getLicenseNumber())) {
                drivers.set(i, updatedDriver);
                break;
            }
        }

        saveDriversBackup();
        System.out.println("[DriverController] Driver updated: " +
                updatedDriver.getLicenseNumber());
        return true;
    }

    /**
     * Remove a driver and unassign them from all shipments.
     */
    public void removeDriver(String licence) {
        if (licence == null || licence.trim().isEmpty()) return;
        String licTrim = licence.trim();

        // 1) delete from DB (drivers table)
        boolean okDb = driverDAO.delete(licTrim);
        if (!okDb) {
            System.out.println("[DriverController] Failed to delete driver from DB: " + licTrim);
            return;
        }

        // 2) remove from in-memory list
        boolean removed = drivers.removeIf(d ->
                d.getLicenseNumber() != null &&
                        d.getLicenseNumber().equalsIgnoreCase(licTrim));

        if (!removed) {
            System.out.println("[DriverController] Driver not found in memory: " + licTrim);
            return;
        }

        // 3) update file backup
        saveDriversBackup();
        System.out.println("[DriverController] Driver removed: " + licTrim);

        // 4) Unassign this driver from all shipments in the DB
        ShipmentDAO shipmentDAO = new ShipmentDAO();
        boolean cleared = shipmentDAO.clearDriver(licTrim);
        if (!cleared) {
            System.out.println("[DriverController] Warning: failed to clear driver from shipments for: " + licTrim);
        }

        // 5) refresh ShipmentController in-memory cache
        try {
            ShipmentController.getInstance().reload(); 
        } catch (Exception ex) {
            System.out.println("[DriverController] Could not refresh shipments after driver removal: "
                    + ex.getMessage());
        }
    }

    // ---------- Queries ----------

    public List<Driver> getAllDrivers() {
        return new ArrayList<>(drivers);
    }

    public Driver findByLicence(String licence) {
        if (licence == null) return null;
        for (Driver d : drivers) {
            if (d.getLicenseNumber().equalsIgnoreCase(licence.trim())) {
                return d;
            }
        }
        return null;
    }

    public Driver findByUsername(String username) {
        if (username == null) return null;
        for (Driver d : drivers) {
            if (d.getUsername().equalsIgnoreCase(username.trim())) {
                return d;
            }
        }
        return null;
    }
}
