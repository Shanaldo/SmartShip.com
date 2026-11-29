package controller;

import model.Customer;
import model.SupportTicket;
import storage.Database;
import storage.SupportTicketDAO;
import util.Format;
import util.Validators;

import java.time.LocalDateTime;
import java.util.List;

/**
 * SupportController
 * -----------------
 * Customer support tickets: customers open them, clerks and managers reply.
 */
public class SupportController {

    public static final String[] TOPICS = {
            "Shipment status", "Invoice / payment", "Damaged or missing package",
            "Account / login", "Pre-alert", "Other"
    };

    private final SupportTicketDAO dao = new SupportTicketDAO();

    public List<SupportTicket> getAllTickets()                 { return dao.findAll(); }
    public List<SupportTicket> getTicketsFor(Customer c)       { return dao.findByCustomer(c.getCustomerId()); }
    public SupportTicket refresh(SupportTicket t)              { SupportTicket f = dao.findById(t.getTicketId()); return f == null ? t : f; }
    public int countOpen()                                     { return dao.countOpen(); }

    public String openTicket(Customer c, String topic, String subject, String message) {
        if (Validators.isBlank(subject) || subject.trim().length() < 4) return "Please give your ticket a short subject.";
        if (Validators.isBlank(message) || message.trim().length() < 10) return "Please describe the problem (at least 10 characters).";
        if (subject.length() > 120) return "The subject is too long (max 120 characters).";
        SupportTicket t = new SupportTicket();
        t.setCustomerId(c.getCustomerId());
        t.setSubject("[" + topic + "] " + subject.trim());
        t.setMessage(message.trim());
        return dao.insert(t) > 0 ? null : "Could not send your ticket: " + Database.getLastError();
    }

    /** Customer adds more information; the ticket goes back to Open. */
    public String customerReply(SupportTicket t, String text) {
        if (Validators.isBlank(text)) return "Please type a message.";
        SupportTicket fresh = refresh(t);
        if (SupportTicket.CLOSED.equals(fresh.getStatus())) return "This ticket is closed. Please open a new one.";
        String combined = fresh.getMessage()
                + "\n\n--- Follow-up " + Format.dateTime(LocalDateTime.now()) + " ---\n" + text.trim();
        return dao.addCustomerReply(t.getTicketId(), combined) ? null : "Could not send your reply.";
    }

    public String respond(SupportTicket t, String staffName, String response) {
        if (Validators.isBlank(response) || response.trim().length() < 5) return "Please write a reply.";
        SupportTicket fresh = refresh(t);
        String header = "--- " + staffName + ", " + Format.dateTime(LocalDateTime.now()) + " ---\n";
        String all = (Validators.isBlank(fresh.getResponse()) ? "" : fresh.getResponse() + "\n\n") + header + response.trim();
        return dao.respond(t.getTicketId(), all, staffName) ? null : "Could not save the reply.";
    }

    public String close(SupportTicket t) {
        return dao.updateStatus(t.getTicketId(), SupportTicket.CLOSED) ? null : "Could not close the ticket.";
    }
}
