package controller;

import model.*;
import storage.Database;
import storage.FileManager;
import storage.ShipmentDAO;
import util.Validators;

import java.security.SecureRandom;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * ShipmentController
 * ------------------
 * Creating shipments and moving them through their life cycle
 * (see model.ShipmentStatus for the order of statuses).
 *
 * There is exactly ONE ShipmentController in the program, created by
 * SmartShipMainFrame, and it always reads from MySQL. The original version
 * had several copies with their own in-memory lists, which went stale.
 *
 * Methods that change data return null on success, or an error message.
 */
public class ShipmentController {

    public static final String[] TYPES = {"Standard", "Express", "Fragile"};
    public static final String[] ZONES = {"Zone 1", "Zone 2", "Zone 3", "Zone 4"};

    private final ShipmentDAO shipmentDAO = new ShipmentDAO();
    private final PaymentController paymentController;
    private final Random random = new SecureRandom();

    public ShipmentController(PaymentController paymentController) {
        this.paymentController = paymentController;
    }

    // =====================================================================
    // Queries (always fresh from the database)
    // =====================================================================

    public List<Shipment> getAllShipments()               { return shipmentDAO.findAll(); }
    public Shipment getShipmentById(int id)               { return shipmentDAO.findById(id); }
    public Shipment findByTracking(String tracking)       { return tracking == null ? null : shipmentDAO.findByTracking(tracking.trim().toUpperCase()); }
    public List<Shipment> getShipmentsByCustomer(Customer c) { return shipmentDAO.findByCustomer(c.getCustomerId()); }
    public List<Shipment> getShipmentsByDriver(String licence) { return shipmentDAO.findByDriver(licence); }

    /** Number of shipments in each status, in life-cycle order (for dashboards and reports). */
    public Map<String, Integer> countByStatus(List<Shipment> shipments) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String st : ShipmentStatus.ALL) counts.put(st, 0);
        for (Shipment s : shipments) counts.merge(s.getStatus(), 1, Integer::sum);
        return counts;
    }

    // =====================================================================
    // Create
    // =====================================================================

    /** Random but realistic distance for each delivery zone (km). */
    public double distanceForZone(String zone) {
        return switch (zone == null ? "" : zone) {
            case "Zone 1" -> 5 + random.nextDouble() * 15;     // 5–20 km
            case "Zone 2" -> 21 + random.nextDouble() * 29;    // 21–50 km
            case "Zone 3" -> 51 + random.nextDouble() * 99;    // 51–150 km
            case "Zone 4" -> 151 + random.nextDouble() * 149;  // 151–300 km
            default -> 10;
        };
    }

    /** Validates and saves a new shipment (status Pending). Sets the new ID and tracking number on it. */
    public synchronized String createShipment(Shipment s) {
        if (s.getCustomer() == null) return "No customer is linked to this shipment.";
        if (Validators.isBlank(s.getSenderName()) || Validators.isBlank(s.getSenderAddress())
                || Validators.isBlank(s.getRecipientAddress())) {
            return "Please fill in every field.";
        }
        if (!Validators.isPhone(s.getSenderPhone()))    return "Sender phone must be in the format 876-555-1234.";
        if (!Validators.isFullName(s.getRecipientName())) return "Recipient name needs a first and last name, both capitalised (e.g. Jane Doe).";
        if (!Validators.isPhone(s.getRecipientPhone())) return "Recipient phone must be in the format 876-555-1234.";
        if (s.getWeight() <= 0 || s.getWeight() > 500)  return "Weight must be between 0.01 and 500 kg.";
        if (s.getLength() <= 0 || s.getWidth() <= 0 || s.getHeight() <= 0) return "All three dimensions must be greater than 0.";

        s.setSenderPhone(Validators.normalizePhone(s.getSenderPhone()));
        s.setRecipientPhone(Validators.normalizePhone(s.getRecipientPhone()));
        s.setStatus(ShipmentStatus.PENDING);
        s.setDriverLicense(null);
        s.setAssignedDriver(null);

        String tracking;
        do { tracking = generateTrackingNumber(); } while (shipmentDAO.trackingExists(tracking));
        s.setTrackingNumber(tracking);

        int id = shipmentDAO.insert(s);
        if (id <= 0) return "Could not save the shipment: " + Database.getLastError();
        s.setShipmentId(id);
        backup();
        return null;
    }

    /** Two letters + 10 digits, e.g. SJ0123456789. */
    private String generateTrackingNumber() {
        char a = (char) ('A' + random.nextInt(26));
        char b = (char) ('A' + random.nextInt(26));
        long digits = (long) (random.nextDouble() * 10_000_000_000L);
        return String.format("%c%c%010d", a, b, digits);
    }

    // =====================================================================
    // Status changes
    // =====================================================================

    /**
     * Clerk's "Advance" button: Pending → Received → Processing → Processed.
     * Reaching Processed issues the invoice automatically.
     */
    public synchronized String advanceWarehouseStatus(Shipment s) {
        Shipment fresh = shipmentDAO.findById(s.getShipmentId());
        if (fresh == null) return "Shipment not found.";
        String next = ShipmentStatus.nextWarehouseStep(fresh.getStatus());
        if (next == null) return "This shipment is \"" + fresh.getStatus() + "\" – there is no warehouse step left.";
        if (!shipmentDAO.updateStatus(fresh.getShipmentId(), next)) return "Could not update: " + Database.getLastError();
        fresh.setStatus(next);
        if (ShipmentStatus.PROCESSED.equals(next)) paymentController.issueInvoice(fresh);
        s.setStatus(next);
        backup();
        return null;
    }

    /**
     * Manager override – any status except "Paid", which only a real payment can set
     * (otherwise revenue and receipts would not match).
     */
    public synchronized String setStatusAsManager(Shipment s, String newStatus) {
        if (ShipmentStatus.PAID.equals(newStatus)) {
            return "\"Paid\" is set automatically when a payment is recorded (Clerk → Payments).";
        }
        Shipment fresh = shipmentDAO.findById(s.getShipmentId());
        if (fresh == null) return "Shipment not found.";
        if (ShipmentStatus.CANCELLED.equals(newStatus)) return cancel(fresh);

        boolean needsDriver = ShipmentStatus.READY_FOR_PICKUP.equals(newStatus) || ShipmentStatus.IN_TRANSIT.equals(newStatus);
        if (needsDriver && !fresh.hasDriver()) return "Assign a driver before setting \"" + newStatus + "\".";

        if (!shipmentDAO.updateStatus(fresh.getShipmentId(), newStatus)) return "Could not update: " + Database.getLastError();
        if (ShipmentStatus.PROCESSED.equals(newStatus)) {
            fresh.setStatus(newStatus);
            paymentController.issueInvoice(fresh);
        }
        s.setStatus(newStatus);
        backup();
        return null;
    }

    /** Cancels a shipment that has not been paid yet, and voids its invoice. */
    public synchronized String cancel(Shipment s) {
        Shipment fresh = shipmentDAO.findById(s.getShipmentId());
        if (fresh == null) return "Shipment not found.";
        if (!ShipmentStatus.canCancel(fresh.getStatus())) {
            return "A shipment that is \"" + fresh.getStatus() + "\" can no longer be cancelled.";
        }
        if (!shipmentDAO.updateStatus(fresh.getShipmentId(), ShipmentStatus.CANCELLED)) return "Could not cancel the shipment.";
        paymentController.voidInvoice(fresh);
        s.setStatus(ShipmentStatus.CANCELLED);
        backup();
        return null;
    }

    // =====================================================================
    // Drivers
    // =====================================================================

    /**
     * Gives a paid shipment to a driver → "Ready for Pickup".
     * Checks the driver is on duty and has room in the vehicle, counting
     * their real shipments in the database.
     */
    public synchronized String assignDriver(Shipment s, Driver driver) {
        Shipment fresh = shipmentDAO.findById(s.getShipmentId());
        if (fresh == null) return "Shipment not found.";
        if (!ShipmentStatus.canAssignDriver(fresh.getStatus())) {
            return "Only paid shipments can be given to a driver (this one is \"" + fresh.getStatus() + "\").";
        }
        if (driver.getLicenseNumber().equalsIgnoreCase(fresh.getDriverLicense())) {
            return "This shipment is already assigned to " + driver.getFullName() + ".";
        }
        if (!Driver.STATUS_AVAILABLE.equalsIgnoreCase(driver.getStatus())) {
            return driver.getFullName() + " is " + driver.getStatus() + ".";
        }
        long active = shipmentDAO.findByDriver(driver.getLicenseNumber()).stream()
                .filter(x -> ShipmentStatus.isActiveForDriver(x.getStatus())).count();
        if (active >= driver.getVehicleCapacity()) {
            return driver.getFullName() + "'s vehicle is full (" + driver.getVehicleCapacity() + " packages).";
        }
        if (!shipmentDAO.assignDriver(fresh.getShipmentId(), driver.getLicenseNumber(), driver.getFullName(),
                ShipmentStatus.READY_FOR_PICKUP)) {
            return "Could not assign the driver: " + Database.getLastError();
        }
        s.setDriverLicense(driver.getLicenseNumber());
        s.setAssignedDriver(driver.getFullName());
        s.setStatus(ShipmentStatus.READY_FOR_PICKUP);
        backup();
        return null;
    }

    /** Driver's button: Ready for Pickup → In Transit → Delivered (only for their own shipments). */
    public synchronized String advanceAsDriver(Shipment s, Driver driver) {
        Shipment fresh = shipmentDAO.findById(s.getShipmentId());
        if (fresh == null) return "Shipment not found.";
        if (!driver.getLicenseNumber().equalsIgnoreCase(fresh.getDriverLicense())) {
            return "This shipment is not assigned to you.";
        }
        String next = ShipmentStatus.nextDriverStep(fresh.getStatus());
        if (next == null) return "Nothing to update – this shipment is \"" + fresh.getStatus() + "\".";
        if (!shipmentDAO.updateStatus(fresh.getShipmentId(), next)) return "Could not update: " + Database.getLastError();
        s.setStatus(next);
        backup();
        return null;
    }

    /** Clerk's dispatch screen: same steps as the driver, for any assigned shipment. */
    public synchronized String advanceDelivery(Shipment s) {
        Shipment fresh = shipmentDAO.findById(s.getShipmentId());
        if (fresh == null) return "Shipment not found.";
        if (!fresh.hasDriver()) return "Assign a driver first.";
        String next = ShipmentStatus.nextDriverStep(fresh.getStatus());
        if (next == null) return "Nothing to update – this shipment is \"" + fresh.getStatus() + "\".";
        if (!shipmentDAO.updateStatus(fresh.getShipmentId(), next)) return "Could not update: " + Database.getLastError();
        s.setStatus(next);
        backup();
        return null;
    }

    /** Active (not yet delivered) shipments for one driver. */
    public List<Shipment> getActiveForDriver(String licence) {
        return getShipmentsByDriver(licence).stream()
                .filter(s -> ShipmentStatus.isActiveForDriver(s.getStatus()))
                .collect(Collectors.toList());
    }

    private void backup() {
        FileManager.saveShipments(shipmentDAO.findAll());
    }
}
