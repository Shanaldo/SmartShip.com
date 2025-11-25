package controller;

import model.Customer;
import model.Shipment;
import storage.FileManager;

import java.util.*;

/**
 * ShipmentController
 * ------------------
 * Handles creation, storage, and retrieval of Shipment records.
 * Uses FileManager for file-based persistence (shipments.txt).
 */
public class ShipmentController {

    private static ShipmentController instance; // Singleton reference
    private final List<Shipment> shipments;

    // Private constructor (Singleton pattern)
    public ShipmentController() {
        this.shipments = FileManager.loadShipments(); // static method
    }

    /** Singleton accessor */
    public static ShipmentController getInstance() {
        if (instance == null) {
            instance = new ShipmentController();
        }
        return instance;
    }

    /**
     * Adds a new shipment and saves it to file.
     * @return true if added successfully
     */
    public boolean addShipment(Shipment shipment) {
        if (shipment == null) return false;

        // Auto-generate an ID if missing
        if (shipment.getShipmentId() <= 0) {
            shipment.setShipmentId(getNextId());
        }

        shipments.add(shipment);
        FileManager.saveShipments(shipments);
        return true;
    }

    /**
     * Get all shipments belonging to a specific customer (from in-memory list).
     */
    public List<Shipment> getShipmentsByCustomer(Customer customer) {
        if (customer == null) return Collections.emptyList();

        List<Shipment> results = new ArrayList<>();
        for (Shipment s : shipments) {
            if (s.getCustomer() != null &&
                s.getCustomer().getUsername().equalsIgnoreCase(customer.getUsername())) {
                results.add(s);
            }
        }
        return results;
    }

    /**
     * Get all shipments in the system (copy of in-memory list).
     */
    public List<Shipment> getAllShipments() {
        return new ArrayList<>(shipments);
    }

    /**
     * Find a shipment by its tracking number (case-insensitive).
     * Loads the latest shipments from file to ensure data is current.
     */
    public Shipment findShipmentByTracking(String trackingNumber) {
        if (trackingNumber == null || trackingNumber.isBlank()) return null;

        // Always load from file (ensures latest data after payments etc.)
        List<Shipment> fresh = FileManager.loadShipments();

        for (Shipment s : fresh) {
            if (s.getTrackingNumber() != null &&
                s.getTrackingNumber().equalsIgnoreCase(trackingNumber.trim())) {
                return s;
            }
        }
        return null;
    }

    /**
     * Find a shipment by its unique ID.
     * First check the in-memory list; if missing, fallback to fresh file scan (handles external updates).
     */
    public Shipment getShipmentById(int id) {
        for (Shipment s : shipments) {
            if (s.getShipmentId() == id) {
                return s;
            }
        }
        // Fallback: look in file in case memory is stale
        List<Shipment> fresh = FileManager.loadShipments();
        for (Shipment s : fresh) {
            if (s.getShipmentId() == id) return s;
        }
        return null;
    }

    /**
     * Updates an existing shipment (by ID) in memory and persists to file.
     */
    public void updateShipment(Shipment updatedShipment) {
        boolean updated = false;
        for (int i = 0; i < shipments.size(); i++) {
            if (shipments.get(i).getShipmentId() == updatedShipment.getShipmentId()) {
                shipments.set(i, updatedShipment);
                updated = true;
                break;
            }
        }

        if (updated) {
            FileManager.saveShipments(shipments);
        } else {
            System.err.println("Shipment not found for update: ID=" + updatedShipment.getShipmentId());
        }
    }

    /**
     * Convenience: update any shipment (by numeric ID or tracking number) with a mutator, persist, then reload.
     * Returns the updated shipment (fresh from disk) or null if not found.
     */
    public Shipment updateShipmentByIdOrTracking(String idOrTracking, java.util.function.Consumer<Shipment> mutator) {
        if (idOrTracking == null || idOrTracking.isBlank() || mutator == null) return null;

        // Load fresh list to guarantee we edit the latest state
        List<Shipment> fresh = FileManager.loadShipments();
        Shipment target = null;

        // Try parse as ID
        try {
            int id = Integer.parseInt(idOrTracking.trim());
            for (Shipment s : fresh) {
                if (s.getShipmentId() == id) { target = s; break; }
            }
        } catch (NumberFormatException ignore) {
            // Not a numeric ID; fall through to tracking lookup
        }

        if (target == null) {
            for (Shipment s : fresh) {
                if (s.getTrackingNumber() != null && s.getTrackingNumber().equalsIgnoreCase(idOrTracking.trim())) {
                    target = s; break;
                }
            }
        }

        if (target == null) return null;

        // Apply change and persist
        mutator.accept(target);
        FileManager.saveShipments(fresh);

        // Keep in-memory list in sync
        reload();

        // Return updated copy (fresh read)
        if (target.getTrackingNumber() != null) {
            return findShipmentByTracking(target.getTrackingNumber());
        }
        return getShipmentById(target.getShipmentId());
    }

    /**
     * Convenience: set status by ID or Tracking (e.g., "Paid", "Processed") and persist. Returns updated shipment or null.
     */
    public Shipment updateShipmentStatusByIdOrTracking(String idOrTracking, String newStatus) {
        return updateShipmentByIdOrTracking(idOrTracking, s -> s.setStatus(newStatus));
    }

    /**
     * Generates the next shipment ID based on the current list.
     */
    private int getNextId() {
        int max = 0;
        for (Shipment s : shipments) {
            if (s.getShipmentId() > max) max = s.getShipmentId();
        }
        return max + 1;
    }

    /**
     * Refresh shipment list from file.
     */
    public void reload() {
        shipments.clear();
        shipments.addAll(FileManager.loadShipments());
    }
}