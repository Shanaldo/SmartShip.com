package model;

import java.util.List;

/**
 * ShipmentStatus
 * --------------
 * The shipment life cycle in one place:
 *
 *   Pending → Received → Processing → Processed (invoice issued)
 *           → Paid → Ready for Pickup (driver assigned) → In Transit → Delivered
 *
 *   Cancelled can happen any time before the package is paid for.
 *
 * Statuses are stored as text in the database, so these are plain strings.
 */
public final class ShipmentStatus {

    public static final String PENDING          = "Pending";
    public static final String RECEIVED         = "Received";
    public static final String PROCESSING       = "Processing";
    public static final String PROCESSED        = "Processed";
    public static final String PAID             = "Paid";
    public static final String READY_FOR_PICKUP = "Ready for Pickup";
    public static final String IN_TRANSIT       = "In Transit";
    public static final String DELIVERED        = "Delivered";
    public static final String CANCELLED        = "Cancelled";

    /** In order, for filters and the manager's status picker. */
    public static final List<String> ALL = List.of(
            PENDING, RECEIVED, PROCESSING, PROCESSED, PAID,
            READY_FOR_PICKUP, IN_TRANSIT, DELIVERED, CANCELLED);

    private ShipmentStatus() {}

    /** The clerk's "Advance" button: Pending → Received → Processing → Processed. */
    public static String nextWarehouseStep(String current) {
        if (current == null || current.isBlank()) return RECEIVED;
        return switch (current) {
            case PENDING    -> RECEIVED;
            case RECEIVED   -> PROCESSING;
            case PROCESSING -> PROCESSED;
            default         -> null;   // nothing more for the warehouse to do
        };
    }

    /** The driver's next step for a shipment they hold. */
    public static String nextDriverStep(String current) {
        if (READY_FOR_PICKUP.equals(current)) return IN_TRANSIT;
        if (IN_TRANSIT.equals(current))       return DELIVERED;
        return null;
    }

    /** A driver can be (re)assigned once the shipment is paid and not yet out for delivery. */
    public static boolean canAssignDriver(String status) {
        return PAID.equals(status) || READY_FOR_PICKUP.equals(status);
    }

    /** Can still be cancelled (nothing paid yet). */
    public static boolean canCancel(String status) {
        return status == null || PENDING.equals(status) || RECEIVED.equals(status)
                || PROCESSING.equals(status) || PROCESSED.equals(status);
    }

    /** Still counts against a driver's vehicle capacity. */
    public static boolean isActiveForDriver(String status) {
        return READY_FOR_PICKUP.equals(status) || IN_TRANSIT.equals(status);
    }

    public static boolean isFinished(String status) {
        return DELIVERED.equals(status) || CANCELLED.equals(status);
    }
}
