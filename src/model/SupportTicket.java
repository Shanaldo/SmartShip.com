package model;

import java.time.LocalDateTime;

/**
 * SupportTicket
 * -------------
 * A question or complaint a customer sends to SmartShip. Clerks and managers
 * reply to it from the Support screen.
 *
 * Status: Open → Answered → Closed (a customer reply re-opens it).
 */
public class SupportTicket {

    public static final String OPEN     = "Open";
    public static final String ANSWERED = "Answered";
    public static final String CLOSED   = "Closed";

    private int ticketId;
    private String customerId;
    private String customerName;     // joined from customers, for display
    private String subject;
    private String message;
    private String response;
    private String respondedBy;
    private String status = OPEN;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public int getTicketId() { return ticketId; }
    public void setTicketId(int ticketId) { this.ticketId = ticketId; }

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }

    public String getCustomerName() { return customerName; }
    public void setCustomerName(String customerName) { this.customerName = customerName; }

    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public String getResponse() { return response; }
    public void setResponse(String response) { this.response = response; }

    public String getRespondedBy() { return respondedBy; }
    public void setRespondedBy(String respondedBy) { this.respondedBy = respondedBy; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
