package model;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * PreAlert
 * --------
 * A customer's notice that a package bought online is on its way to the
 * SmartShip warehouse (e.g. from Amazon via UPS). Clerks mark it as
 * Arrived when it comes in, and Collected when the customer picks it up.
 */
public class PreAlert {

    public static final String AWAITING  = "Awaiting Arrival";
    public static final String ARRIVED   = "Arrived";
    public static final String COLLECTED = "Collected";

    private int alertId;
    private String customerId;
    private String customerName;   // joined, for the clerk's view
    private String carrier;
    private String carrierTracking;
    private String description;
    private double declaredValue;  // USD, as on the merchant's invoice
    private LocalDate expectedDate;
    private String status = AWAITING;
    private LocalDateTime createdAt;

    public int getAlertId() { return alertId; }
    public void setAlertId(int alertId) { this.alertId = alertId; }

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getCarrier() { return carrier; }
    public void setCarrier(String carrier) { this.carrier = carrier; }

    public String getCarrierTracking() { return carrierTracking; }
    public void setCarrierTracking(String carrierTracking) { this.carrierTracking = carrierTracking; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public double getDeclaredValue() { return declaredValue; }
    public void setDeclaredValue(double declaredValue) { this.declaredValue = declaredValue; }

    public LocalDate getExpectedDate() { return expectedDate; }
    public void setExpectedDate(LocalDate expectedDate) { this.expectedDate = expectedDate; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
