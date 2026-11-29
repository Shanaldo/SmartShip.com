package model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Shipment
 * --------
 * A package sent by a customer. Stored in the database table "shipment".
 *
 * amountPaid and paymentDate are not columns of the shipment table: the
 * ShipmentDAO reads them from the payments table, so there is only ever
 * one record of a payment.
 *
 * Prices are calculated in one place only: controller.PaymentController.quote(...)
 */
public class Shipment implements Serializable {
    private static final long serialVersionUID = 2L;

    private int shipmentId;
    private Customer customer;          // filled by the DAO (joined from customers)
    private String customerIdForDb;     // customer_id column

    private String trackingNumber;
    private String senderName;
    private String senderPhone;
    private String senderAddress;
    private String recipientName;
    private String recipientPhone;
    private String recipientAddress;

    private double weight;   // kg
    private double length;   // cm
    private double width;    // cm
    private double height;   // cm
    private double distance; // km

    private String type;     // Standard / Express / Fragile
    private String zone;     // Zone 1..4
    private String status = ShipmentStatus.PENDING;

    private String driverLicense;   // driver_id column
    private String assignedDriver;  // driver's display name

    private double amountPaid;
    private LocalDateTime paymentDate;
    private LocalDateTime createdDate = LocalDateTime.now();

    public Shipment() {}

    // ---------------- Getters / setters ----------------
    public int getShipmentId() { return shipmentId; }
    public void setShipmentId(int shipmentId) { this.shipmentId = shipmentId; }

    public Customer getCustomer() { return customer; }
    public void setCustomer(Customer customer) { this.customer = customer; }

    /** customer_id to store: taken from the Customer object if we have one. */
    public String getCustomerIdForDb() {
        if (customer != null && customer.getCustomerId() != null && !customer.getCustomerId().isBlank()) {
            return customer.getCustomerId();
        }
        return customerIdForDb;
    }
    public void setCustomerIdForDb(String id) { this.customerIdForDb = id; }

    public String getCustomerName() { return customer == null ? "" : customer.getUsername(); }
    public String getCustomerTrn()  { return customer == null ? "" : customer.getTrn(); }

    public String getTrackingNumber() { return trackingNumber; }
    public void setTrackingNumber(String trackingNumber) { this.trackingNumber = trackingNumber; }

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

    public double getDistance() { return distance; }
    public void setDistance(double distance) { this.distance = distance; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getZone() { return zone; }
    public void setZone(String zone) { this.zone = zone; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getDriverLicense() { return driverLicense; }
    public void setDriverLicense(String driverLicense) { this.driverLicense = driverLicense; }

    public String getAssignedDriver() { return assignedDriver; }
    public void setAssignedDriver(String assignedDriver) { this.assignedDriver = assignedDriver; }

    public boolean hasDriver() { return driverLicense != null && !driverLicense.isBlank(); }

    public double getAmountPaid() { return amountPaid; }
    public void setAmountPaid(double amountPaid) { this.amountPaid = amountPaid; }

    public LocalDateTime getPaymentDate() { return paymentDate; }
    public void setPaymentDate(LocalDateTime paymentDate) { this.paymentDate = paymentDate; }

    public LocalDateTime getCreatedDate() { return createdDate; }
    public void setCreatedDate(LocalDateTime createdDate) { this.createdDate = createdDate; }

    @Override
    public String toString() {
        return String.format("Shipment #%d (%s) [%s]", shipmentId, trackingNumber, status);
    }
}
