package model;

import java.io.Serializable;
import java.text.SimpleDateFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Date;

/**
 * Shipment
 * --------
 * Represents a package shipment created by a customer.
 *
 * Used by:
 *  - ShipmentController
 *  - File backup (shipments.txt via toCSV)
 *  - Database (table: shipment)
 *
 * CSV layout (current):
 *  0  - shipmentId
 *  1  - customer username
 *  2  - senderName
 *  3  - senderPhone
 *  4  - senderAddress
 *  5  - recipientName
 *  6  - recipientPhone
 *  7  - recipientAddress
 *  8  - weight
 *  9  - length
 *  10 - width
 *  11 - height
 *  12 - distance
 *  13 - type
 *  14 - zone
 *  15 - status
 *  16 - assignedDriver
 *  17 - trackingNumber
 *  18 - amountPaid
 *  19 - paymentDate (yyyy-MM-dd'T'HH:mm:ss)
 *  20 - driverLicense
 */
public class Shipment implements Serializable {

    private int shipmentId;
    private Customer customer;

    // used when we load from DB but don’t build the Customer object
    private String customerIdForDb;

    private String senderName;
    private String senderPhone;
    private String senderAddress;
    private String recipientName;
    private String recipientPhone;
    private String recipientAddress;
    private double weight;
    private double length;
    private double width;
    private double height;
    private String type;          // e.g. "Standard", "Express", "Fragile"
    private String zone;          // e.g. "Zone 1", "Zone 2", "Zone 3"
    private String status;        // e.g. "Pending", "Processed", "Paid", "Delivered"
    private String assignedDriver;   // driver display name
    private String trackingNumber;
    private double distance;      // km

    // driver licence number (we map this to driver_id in the DB)
    private String driverLicense;

    // Payment-related fields
    private double amountPaid;
    private Date paymentDate;

    // Shipment creation date (for UI; DB has created_at timestamp too)
    private LocalDateTime createdDate;

    public Shipment() {
        this.createdDate = LocalDateTime.now();
    }

    /**
     * Legacy-style constructor (no driverLicense).
     */
    public Shipment(int shipmentId, Customer customer,
                    String senderName, String senderPhone, String senderAddress,
                    String recipientName, String recipientPhone, String recipientAddress,
                    double weight, double length, double width, double height,
                    String type, String zone, String status, String assignedDriver) {

        this(shipmentId, customer,
                senderName, senderPhone, senderAddress,
                recipientName, recipientPhone, recipientAddress,
                weight, length, width, height,
                type, zone, status,
                assignedDriver, "");  // driverLicense defaults to empty
    }

    /**
     * Constructor including driverLicense.
     */
    public Shipment(int shipmentId, Customer customer,
                    String senderName, String senderPhone, String senderAddress,
                    String recipientName, String recipientPhone, String recipientAddress,
                    double weight, double length, double width, double height,
                    String type, String zone, String status,
                    String assignedDriver, String driverLicense) {

        this.shipmentId = shipmentId;
        this.customer = customer;
        this.senderName = senderName;
        this.senderPhone = senderPhone;
        this.senderAddress = senderAddress;
        this.recipientName = recipientName;
        this.recipientPhone = recipientPhone;
        this.recipientAddress = recipientAddress;
        this.weight = weight;
        this.length = length;
        this.width = width;
        this.height = height;
        this.type = type;
        this.zone = zone;
        this.status = status;
        this.assignedDriver = assignedDriver;
        this.driverLicense = driverLicense;
        this.trackingNumber = "";
        this.amountPaid = 0.0;
        this.paymentDate = null;
        this.distance = 0.0;
        this.createdDate = LocalDateTime.now(); // timestamp for creation
    }

    // --- Distance ---
    public double getDistance() { return distance; }
    public void setDistance(double distance) { this.distance = distance; }

    // Wrappers
    public double getDistanceKm() { return distance; }
    public void setDistanceKm(double distanceKm) { this.distance = distanceKm; }

    // --- Getters / Setters ---
    public int getShipmentId() { return shipmentId; }
    public void setShipmentId(int shipmentId) { this.shipmentId = shipmentId; }

    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }

    public String getSenderName() { return senderName; }
    public void setSenderName(String senderName) { this.senderName = senderName; }

    public String getSenderPhone() { return senderPhone; }
    public void setSenderPhone(String senderPhone) { this.senderPhone = senderPhone; }

    public String getSenderAddress() { return senderAddress; }
    public void setSenderAddress(String senderAddress) { this.senderAddress = senderAddress; }

    public String getRecipientName() { return recipientName; }
    public void setRecipientName(String recipientName) { this.recipientName = recipientName; }

    public String getRecipientPhone() { return recipientPhone; }
    public void setRecipientPhone(String recipientPhone) { this.recipientPhone = recipientPhone; }

    public String getRecipientAddress() { return recipientAddress; }
    public void setRecipientAddress(String recipientAddress) { this.recipientAddress = recipientAddress; }

    public double getWeight() { return weight; }
    public void setWeight(double weight) { this.weight = weight; }

    public double getLength() { return length; }
    public void setLength(double length) { this.length = length; }

    public double getWidth() { return width; }
    public void setWidth(double width) { this.width = width; }

    public double getHeight() { return height; }
    public void setHeight(double height) { this.height = height; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getZone() { return zone; }
    public void setZone(String zone) { this.zone = zone; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getAssignedDriver() { return assignedDriver; }
    public void setAssignedDriver(String assignedDriver) { this.assignedDriver = assignedDriver; }

    public String getTrackingNumber() { return trackingNumber; }
    public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }

    public double getAmountPaid() { return amountPaid; }
    public void setAmountPaid(double amountPaid) { this.amountPaid = amountPaid; }

    public Date getPaymentDate() { return paymentDate; }
    public void setPaymentDate(Date paymentDate) { this.paymentDate = paymentDate; }

    public String getDriverLicense() { return driverLicense; }
    public void setDriverLicense(String driverLicense) { this.driverLicense = driverLicense; }

    /** TRN helper for controllers */
    public String getCustomerTrn() {
        return (customer != null) ? customer.getTrn() : "";
    }

    // === DB helpers ===

    /** Which customer_id should we store in the shipment table? */
    public String getCustomerIdForDb() {
        if (customer != null &&
            customer.getCustomerId() != null &&
            !customer.getCustomerId().isBlank()) {
            return customer.getCustomerId();
        }
        return customerIdForDb;
    }

    /** Used by DAO when reading from DB. */
    public void setCustomerIdForDb(String customerIdForDb) {
        this.customerIdForDb = customerIdForDb;
    }

    /** Which driver_id should we store? (we’re using licence as driver_id) */
    public String getDriverIdForDb() {
        return driverLicense;
    }

    /** Convenience for UIs */
    public String getFormattedPaymentDate() {
        if (paymentDate == null) return "N/A";
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(paymentDate);
    }

    // --- Creation date helpers ---
    public LocalDateTime getCreatedDate() { return createdDate; }
    public void setCreatedDate(LocalDateTime createdDate) { this.createdDate = createdDate; }

    public String getCreatedDateFormatted() {
        if (createdDate == null) return "N/A";
        return createdDate.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    // --- Cost Calculation ---
    public double getCost() {
        double baseRate   = 650.0;
        double weightRate = 680.0 * weight;
        double sizeRate   = (length * width * height) / 4000.0;

        double zoneMultiplier = 1.0;
        if (zone != null) {
            switch (zone.trim().toLowerCase()) {
                case "zone 1": zoneMultiplier = 1.0; break;
                case "zone 2": zoneMultiplier = 1.2; break;
                case "zone 3": zoneMultiplier = 1.4; break;
                case "zone 4": zoneMultiplier = 1.6; break;
            }
        }

        double distanceCost = distance * 683;
        double total = (baseRate + weightRate + sizeRate + distanceCost) * zoneMultiplier;

        if (type != null) {
            if (type.equalsIgnoreCase("Express")) total *= 1.5;
            if (type.equalsIgnoreCase("Fragile")) total *= 1.2;
        }

        return total;
    }

    // --- Amount to pay (unpaid balance) ---
    public double getAmountToPay() {
        return Math.max(0, getCost() - amountPaid);
    }

    @Override
    public String toString() {
        return String.format(
                "Shipment #%d - %s to %s (%s) [%s] | %.1f km | Driver: %s (%s)",
                shipmentId,
                senderName,
                recipientName,
                trackingNumber,
                status,
                distance,
                assignedDriver != null ? assignedDriver : "",
                driverLicense != null ? driverLicense : ""
        );
    }

    /**
     * Convert to CSV line for storage (file backup).
     */
    public String toCSV() {
        return String.join(",",
                String.valueOf(getShipmentId()),
                safe(getCustomer() != null ? getCustomer().getUsername() : ""),
                safe(getSenderName()),
                safe(getSenderPhone()),
                safe(getSenderAddress()),
                safe(getRecipientName()),
                safe(getRecipientPhone()),
                safe(getRecipientAddress()),
                String.valueOf(getWeight()),
                String.valueOf(getLength()),
                String.valueOf(getWidth()),
                String.valueOf(getHeight()),
                String.valueOf(getDistance()),
                safe(getType()),
                safe(getZone()),
                safe(getStatus()),
                safe(getAssignedDriver()),
                safe(getTrackingNumber()),
                String.valueOf(getAmountPaid()),
                formatDate(getPaymentDate()),
                safe(getDriverLicense())
        );
    }

    private String safe(String s) {
        return s == null ? "" : s.replace(",", " ");
    }

    private String formatDate(Date date) {
        if (date == null) return "";
        return new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss").format(date);
    }
}
