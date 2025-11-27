package controller;

import model.Customer;
import model.Shipment;
import storage.FileManager;
import storage.ShipmentDAO;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;

public class ShipmentController {

    private static ShipmentController instance;

    private final List<Shipment> shipments;
    private final ShipmentDAO shipmentDAO;

    public ShipmentController() {
        this.shipments   = new ArrayList<>();
        this.shipmentDAO = new ShipmentDAO();
        reload();   // load from DB on startup
    }

    public static synchronized ShipmentController getInstance() {
        if (instance == null) {
            instance = new ShipmentController();
        }
        return instance;
    }

    // -------------------------------------------------
    // CREATE
    // -------------------------------------------------
    /** Create new shipment: DB first, then reload + backup file. */
    public boolean addShipment(Shipment shipment) {
        if (shipment == null) return false;

        boolean okDb = shipmentDAO.insert(shipment);
        if (!okDb) {
            System.out.println("[ShipmentController] Failed to insert shipment into database.");
            return false;
        }

        // reload from DB so we have the DB-generated ID, etc.
        reload();
        return true;
    }

    // -------------------------------------------------
    // READ
    // -------------------------------------------------
    /** All shipments for a specific customer (by customer_id). */
    public List<Shipment> getShipmentsByCustomer(Customer customer) {
        if (customer == null) return Collections.emptyList();
        reload(); // making sure we have fresh data

        String cid = customer.getCustomerId();
        if (cid == null) return Collections.emptyList();

        List<Shipment> result = new ArrayList<>();
        for (Shipment s : shipments) {
            String sCid = s.getCustomerIdForDb();
            if (sCid != null && sCid.equalsIgnoreCase(cid)) {
                result.add(s);
            }
        }
        return result;
    }

    /** All shipments in system (copy). */
    public List<Shipment> getAllShipments() {
        return new ArrayList<>(shipments);
    }

    /** Find shipment by tracking number (case-insensitive). */
    public Shipment findShipmentByTracking(String trackingNumber) {
        if (trackingNumber == null || trackingNumber.isBlank()) return null;

        String t = trackingNumber.trim();
        for (Shipment s : shipments) {
            if (s.getTrackingNumber() != null &&
                s.getTrackingNumber().equalsIgnoreCase(t)) {
                return s;
            }
        }
        return null;
    }

    /** Find by numeric shipment_id. */
    public Shipment getShipmentById(int id) {
        for (Shipment s : shipments) {
            if (s.getShipmentId() == id) {
                return s;
            }
        }
        return null;
    }

    // -------------------------------------------------
    // GENERIC UPDATE (still file + memory; used rarely)
    // -------------------------------------------------
    public void updateShipment(Shipment updatedShipment) {
        if (updatedShipment == null) return;

        boolean updated = false;
        for (int i = 0; i < shipments.size(); i++) {
            if (shipments.get(i).getShipmentId() == updatedShipment.getShipmentId()) {
                shipments.set(i, updatedShipment);
                updated = true;
                break;
            }
        }

        if (updated) {
            FileManager.saveShipments(shipments); // backup only
        } else {
            System.err.println("[ShipmentController] Shipment not found for update: ID=" +
                    updatedShipment.getShipmentId());
        }
    }

    // -------------------------------------------------
    // STATUS UPDATE → DB
    // -------------------------------------------------
    /**
     * Update status by shipment ID or tracking number.
     * Writes to DB (ShipmentDAO.updateStatus) then reloads and returns updated Shipment.
     */
    public Shipment updateShipmentStatusByIdOrTracking(String idOrTracking, String newStatus) {
        if (idOrTracking == null || idOrTracking.isBlank()) return null;
        if (newStatus == null || newStatus.trim().isEmpty()) return null;

        String trimmed = idOrTracking.trim();
        boolean okDb = false;
        Integer id = null;

        // Try numeric ID first
        try {
            id = Integer.parseInt(trimmed);
            okDb = shipmentDAO.updateStatus(id, newStatus.trim());
        } catch (NumberFormatException ignored) {
            // not an int → treat as tracking
        }

        // If not numeric, treat as tracking number
        if (!okDb && id == null) {
            // reload because we need current list to find the ID
            reload();
            Shipment byTracking = findShipmentByTracking(trimmed);
            if (byTracking == null) return null;

            id = byTracking.getShipmentId();
            okDb = shipmentDAO.updateStatus(id, newStatus.trim());
        }

        if (!okDb || id == null) {
            System.out.println("[ShipmentController] Failed to update status in DB for: " + idOrTracking);
            return null;
        }

        // DB updated → reload into memory + file backup
        reload();

        return getShipmentById(id);
    }

    // -------------------------------------------------
    // DRIVER ASSIGNMENT → DB
    // -------------------------------------------------
    /*
     * Assign driver to shipment (DB + reload).
     */
    public boolean assignDriverToShipment(int shipmentId, String driverId, String driverName) {
        boolean okDb = shipmentDAO.assignDriver(shipmentId, driverId, driverName);
        if (!okDb) {
            System.out.println("[ShipmentController] Failed to assign driver in DB for shipment " + shipmentId);
            return false;
        }

        // keep memory + backup in sync
        reload();
        return true;
    }

    // (DriverController already calls ShipmentDAO.clearDriver directly.)

    // -------------------------------------------------
    // RELOAD
    // -------------------------------------------------
    /** Reloads shipments from DB and rewrites backup file. */
    public void reload() {
        shipments.clear();
        shipments.addAll(shipmentDAO.findAll());
        FileManager.saveShipments(shipments);   // backup
        System.out.println("[ShipmentController] Reloaded "
                + shipments.size() + " shipment(s) from database.");
    }
}
