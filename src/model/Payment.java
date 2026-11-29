package model;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * Payment
 * -------
 * One row of the payments table. The same row is first an invoice
 * (status "Unpaid") and becomes a payment when it is paid ("Completed").
 * A cancelled shipment's invoice is marked "Void".
 */
public class Payment implements Serializable {
    private static final long serialVersionUID = 2L;

    public static final String UNPAID    = "Unpaid";
    public static final String COMPLETED = "Completed";
    public static final String VOID      = "Void";

    private int paymentId;
    private String customerTrn;
    private String shipmentId;      // stored as text in the payments table
    private double amount;
    private String method;          // Cash, Card •••• 1234, Store Credit, or "—" while unpaid
    private String status;
    private LocalDateTime dateTime; // issue date while unpaid, payment date once completed

    public Payment() {}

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

    public boolean isPaid()   { return COMPLETED.equalsIgnoreCase(status); }
    public boolean isUnpaid() { return UNPAID.equalsIgnoreCase(status); }

    /** "Paid" / "Unpaid" / "Void" – friendlier than the stored value. */
    public String getDisplayStatus() {
        if (isPaid()) return "Paid";
        return status == null ? "" : status;
    }

    @Override
    public String toString() {
        return String.format("Payment #%d - Shipment %s - %.2f (%s)", paymentId, shipmentId, amount, status);
    }
}
