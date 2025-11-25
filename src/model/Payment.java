package model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Payment
 * --------
 * Represents a payment made by a customer for a shipment.
 * Linked to a Shipment and stored in payments.txt.
 */
public class Payment implements Serializable {

    private int paymentId;
    private String customerTrn;   // linked to customer (for file references)
    private String shipmentId;    // linked to shipment
    private double amount;
    private String method;        // e.g. "Card", "Cash"    
    private String status;        // e.g. "Pending", "Completed", "Failed", "Refunded"
    private LocalDateTime dateTime;

    // === Constructors ===
    public Payment() {}

    public Payment(int paymentId, String customerTrn, String shipmentId,
                   double amount, String method, String status, LocalDateTime dateTime) {
        this.paymentId = paymentId;
        this.customerTrn = customerTrn;
        this.shipmentId = shipmentId;
        this.amount = amount;
        this.method = method;
        this.status = status;
        this.dateTime = dateTime;
    }

    /**
     * Helper constructor for quickly creating an invoice.
     * Automatically fills in customer TRN, current timestamp, and default payment method.
     */
    public Payment(Customer customer, String trackingNumber, double amount, String status) {
        this.paymentId = 0; // will be assigned later by PaymentController
        this.customerTrn = customer != null ? customer.getTrn() : "";
        this.shipmentId = trackingNumber;
        this.amount = amount;
        this.method = "Unpaid"; // invoice created but not yet paid
        this.status = status;
        this.dateTime = LocalDateTime.now();
    }

    // === Getters and Setters ===
    public int getPaymentId() { return paymentId; }
    public void setPaymentId(int paymentId) { this.paymentId = paymentId; }

    public String getCustomerTrn() { return customerTrn; }
    public void setCustomerTrn(String customerTrn) { this.customerTrn = customerTrn; }

    public String getShipmentId() { return shipmentId; }
    public void setShipmentId(String shipmentId) { this.shipmentId = shipmentId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getDateTime() { return dateTime; }
    public void setDateTime(LocalDateTime dateTime) { this.dateTime = dateTime; }

    // === Legacy Compatibility Methods ===
    public void setPaymentID(int id) { this.paymentId = id; }
    public int getPaymentID() { return paymentId; }

    public void setPaymentAmount(double amount) { this.amount = amount; }
    public double getPaymentAmount() { return amount; }

    public void setPaymentMethod(String method) { this.method = method; }
    public String getPaymentMethod() { return method; }

    public void setPaymentStatus(String status) { this.status = status; }
    public String getPaymentStatus() { return status; }

    public void setPaymentDate(LocalDateTime dateTime) { this.dateTime = dateTime; }
    public LocalDateTime getPaymentDate() { return dateTime; }

    public void setPaymentCustomerTrn(String trn) { this.customerTrn = trn; }
    public String getPaymentCustomerTrn() { return customerTrn; }

    public void setPaymentShipmentId(String shipmentId) { this.shipmentId = shipmentId; }
    public String getPaymentShipmentId() { return shipmentId; }

    // === Utility ===
    @Override
    public String toString() {
        return String.format("Payment #%d - Shipment %s - $%.2f (%s)",
                paymentId, shipmentId, amount, status);
    }

    public String getFormattedDate() {
        if (dateTime == null) return "";
        return dateTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
    }

    // === CSV Conversion ===
    public String toCSV() {
        return String.join(",",
                String.valueOf(paymentId),
                safe(customerTrn),
                safe(shipmentId),
                String.valueOf(amount),
                safe(method),
                safe(status),
                getFormattedDate()
        );
    }

    public static Payment fromCSV(String line) {
        try {
            String[] parts = line.split(",");
            if (parts.length < 7) return null;

            int paymentId = Integer.parseInt(parts[0]);
            String customerTrn = parts[1];
            String shipmentId = parts[2];
            double amount = Double.parseDouble(parts[3]);
            String method = parts[4];
            String status = parts[5];
            LocalDateTime dateTime = LocalDateTime.parse(parts[6], DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));

            return new Payment(paymentId, customerTrn, shipmentId, amount, method, status, dateTime);
        } catch (Exception e) {
            System.err.println("[Payment] Error parsing CSV: " + e.getMessage());
            return null;
        }
    }

    private String safe(String val) {
        return val == null ? "" : val.replace(",", " ");
    }
}
