package model;

import java.time.LocalDateTime;

/**
 * CreditTransaction
 * -----------------
 * One movement of a customer's store credit: a top-up (positive amount)
 * or an invoice paid with credit (negative amount).
 */
public class CreditTransaction {

    public static final String TOP_UP  = "Top-up";
    public static final String PAYMENT = "Payment";

    private int transactionId;
    private String customerId;
    private double amount;
    private String type;
    private String note;
    private LocalDateTime createdAt;

    public int getTransactionId() { return transactionId; }
    public void setTransactionId(int transactionId) { this.transactionId = transactionId; }

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }

    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }

    public String getType() { return type; }
    public void setType(String type) { this.type = type; }

    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
