package controller;

import model.Customer;
import model.Payment;
import model.Shipment;
import storage.CustomerDAO;
import storage.FileManager;
import storage.InvoiceGenerator;
import storage.PaymentDAO;
import storage.ReceiptGenerator;

import javax.swing.*;
import java.time.LocalDateTime;
import java.util.*;

/**
 * PaymentController
 * -----------------
 * Handles invoice creation, quoting, and payment processing.
 * - Use quote(...) to compute charges (storing to the database).
 * - Clerks can create invoices (Unpaid) via createOrUpdateInvoiceFor(...).
 * - Customers/clerks can complete payments via processPayment(...).
 *
 * Now:
 *  - We keep all legacy file storage (payments.txt) for compatibility.
 *  - ALSO mirrors all payments into MySQL via PaymentDAO.
 *  - Refreshes Customer from DB before generating invoice (so TRN/email/phone are filled).
 */
public class PaymentController {

    // =========================
    // PRICING CONSTANTS
    // =========================
    private static final double BASE_FEE        = 640.00;
    private static final double RATE_PER_KG     = 1280.10;
    private static final double RATE_PER_KM     = 170.24;
    private static final double MIN_CHARGE      = 19.99;
    private static final double FUEL_SURCHARGE  = 0.10;
    private static final double DIM_DIVISOR_CM  = 5000.0;

    private static final Map<String, Double> ZONE_MULT = Map.of(
            "Zone 1", 1.00,
            "Zone 2", 1.18,
            "Zone 3", 1.35,
            "Zone 4", 1.55
    );

    private static final Map<String, Double> TYPE_SURCHARGE = Map.of(
            "Standard", 0.00,
            "Express",  0.30,
            "Fragile",  0.18
    );

    private final List<String> paymentHistory = new ArrayList<>();

    // DB access for payments
    private final PaymentDAO paymentDAO = new PaymentDAO();

    // =========================
    // QUOTING
    // =========================
    public double quote(Shipment s) {
        if (s == null) return 0.0;

        double weightKg = Math.max(0, s.getWeight());
        double volKg = 0.0;

        if (s.getLength() > 0 && s.getWidth() > 0 && s.getHeight() > 0) {
            volKg = (s.getLength() * s.getWidth() * s.getHeight()) / DIM_DIVISOR_CM;
        }

        double billableKg = Math.max(weightKg, volKg);
        double distKm = Math.max(0, s.getDistance());

        double subtotal = BASE_FEE
                + billableKg * RATE_PER_KG
                + distKm * RATE_PER_KM;

        subtotal *= ZONE_MULT.getOrDefault(s.getZone(), 1.0);

        double typeSur = TYPE_SURCHARGE.getOrDefault(
                s.getType() == null ? "Standard" : s.getType(), 0.0);
        subtotal *= (1.0 + typeSur);
        subtotal *= (1.0 + FUEL_SURCHARGE);

        return round2(Math.max(subtotal, MIN_CHARGE));
    }

    public double quote(String idOrTracking) {
        if (idOrTracking == null || idOrTracking.isBlank()) return 0.0;
        List<Shipment> fresh = FileManager.loadShipments();
        for (Shipment s : fresh) {
            boolean match =
                    String.valueOf(s.getShipmentId()).equalsIgnoreCase(idOrTracking.trim()) ||
                            (s.getTrackingNumber() != null && s.getTrackingNumber().equalsIgnoreCase(idOrTracking.trim()));
            if (match) return quote(s);
        }
        return 0.0;
    }

    // =========================
    // INVOICING
    // =========================
    /**
     * Create or update an UNPAID invoice for the given shipment.
     *
     * - Updates/creates a Payment record in:
     *      1) payments.txt (legacy)
     *      2) payments table (via PaymentDAO)
     * - Generates/updates the invoice text file.
     *
     * @return Payment object (from file side) mainly for compatibility.
     */
    public Payment createOrUpdateInvoiceFor(Customer customer, Shipment shipment) {
        if (customer == null || shipment == null) return null;

        // ---- Refresh full Customer from DB so TRN/email/phone are not null ----
        try {
            CustomerDAO cdao = new CustomerDAO();
            String dbCustomerId = shipment.getCustomerIdForDb();
            if (dbCustomerId != null && !dbCustomerId.isBlank()) {
                Customer dbCustomer = cdao.findById(dbCustomerId);
                if (dbCustomer != null) {
                    customer = dbCustomer;
                }
            }
        } catch (Exception ex) {
            System.out.println("[PaymentController] Could not refresh customer from DB: " + ex.getMessage());
        }

        String trn = customer.getTrn();
        String shipmentKey = String.valueOf(shipment.getShipmentId());
        double amount = quote(shipment);

        // ---- 1) FILE-BASED invoice record (payments.txt) ----
        List<Payment> payments = FileManager.loadPayments();
        Payment target = null;
        for (Payment p : payments) {
            if (p.getCustomerTrn() != null &&
                    p.getCustomerTrn().equalsIgnoreCase(trn) &&
                    p.getShipmentId() != null &&
                    p.getShipmentId().equalsIgnoreCase(shipmentKey) &&
                    !"Completed".equalsIgnoreCase(p.getStatus())) {
                target = p;
                break;
            }
        }

        if (target == null) {
            target = new Payment(
                    generateId(),
                    trn,
                    shipmentKey,
                    amount,
                    "—",
                    "Unpaid",
                    LocalDateTime.now()
            );
            FileManager.appendPayment(target);
        } else {
            target.setAmount(amount);
            target.setStatus("Unpaid");
            target.setMethod("—");
            target.setDateTime(LocalDateTime.now());
            FileManager.savePayments(payments);
        }

        // ---- 2) DB MIRROR: payments table ----
        mirrorPaymentToDbAsUnpaid(trn, shipmentKey, amount);

        // ---- 3) Generate / update invoice text file ----
        InvoiceGenerator.generateInvoice(customer, shipment, amount);

        paymentHistory.add("[Invoice Created/Updated] TRN=" + trn +
                ", Shipment=" + shipmentKey + ", Amount=$" + amount);
        return target;
    }

    private void mirrorPaymentToDbAsUnpaid(String trn, String shipmentKey, double amount) {
        try {
            // Try to find an existing invoice for this shipment
            Payment dbExisting = paymentDAO.findLatestForShipment(shipmentKey);
            if (dbExisting == null || "Completed".equalsIgnoreCase(dbExisting.getStatus())) {
                // unpaid invoice
                Payment p = new Payment();
                p.setCustomerTrn(trn);
                p.setShipmentId(shipmentKey);
                p.setAmount(amount);
                p.setMethod("—");
                p.setStatus("Unpaid");
                p.setDateTime(LocalDateTime.now());
                paymentDAO.insert(p);
            } else {
                // Update amount / mark as unpaid
                dbExisting.setCustomerTrn(trn);
                dbExisting.setAmount(amount);
                dbExisting.setMethod("—");
                dbExisting.setStatus("Unpaid");
                dbExisting.setDateTime(LocalDateTime.now());
                paymentDAO.update(dbExisting);
            }
        } catch (Exception ex) {
            System.out.println("[PaymentController] Failed to mirror invoice to DB: " + ex.getMessage());
        }
    }

    // =========================
    // PAYMENT PROCESSING
    // =========================
    public void processPayment(Customer customer, String shipmentIdOrTracking, double amount, String method) {
        if (customer == null || shipmentIdOrTracking == null) {
            System.out.println("[PaymentController] Invalid payment request.");
            return;
        }

        String trn = customer.getTrn();
        boolean shipmentUpdated = false;
        Shipment matched = null;

        // === 1) Update shipment (still via file for now; DB is synced elsewhere) ===
        List<Shipment> shipments = FileManager.loadShipments();
        for (Shipment s : shipments) {
            boolean matches =
                    String.valueOf(s.getShipmentId()).equalsIgnoreCase(shipmentIdOrTracking) ||
                            (s.getTrackingNumber() != null && s.getTrackingNumber().equalsIgnoreCase(shipmentIdOrTracking));

            if (matches && s.getCustomer() != null &&
                    s.getCustomer().getTrn().equalsIgnoreCase(trn)) {
                matched = s;
                s.setStatus("Paid");
                s.setPaymentDate(new Date());
                s.setAmountPaid(amount > 0 ? amount : quote(s));
                shipmentUpdated = true;
                break;
            }
        }

        if (shipmentUpdated) FileManager.saveShipments(shipments);

        // === 2) Update payment record in FILE ===
        List<Payment> payments = FileManager.loadPayments();
        boolean paymentUpdated = false;
        Payment finalPayment = null;
        String shipmentKey = matched != null ? String.valueOf(matched.getShipmentId()) : shipmentIdOrTracking;

        for (Payment p : payments) {
            if (p.getCustomerTrn().equalsIgnoreCase(trn) &&
                    p.getShipmentId().equalsIgnoreCase(shipmentKey)) {

                if (!"Completed".equalsIgnoreCase(p.getStatus())) {
                    p.setStatus("Completed");
                    p.setMethod(method != null ? method : "Online");
                    p.setAmount(amount > 0 ? amount : quote(matched));
                    p.setDateTime(LocalDateTime.now());
                    finalPayment = p;
                    paymentUpdated = true;
                }
                break;
            }
        }

        if (paymentUpdated) {
            FileManager.savePayments(payments);
            System.out.println("[PaymentController] Payment marked as Completed in payments.txt");
        } else {
            double finalAmount = amount > 0 ? amount : (matched != null ? quote(matched) : 0.0);
            finalPayment = new Payment(
                    generateId(),
                    trn,
                    shipmentKey,
                    finalAmount,
                    method != null ? method : "Online",
                    "Completed",
                    LocalDateTime.now()
            );
            FileManager.appendPayment(finalPayment);
            System.out.println("[PaymentController] Payment record created for " + shipmentKey);
        }

        // === 3) Mirror FINAL payment to DB as Completed ===
        mirrorPaymentToDbAsCompleted(finalPayment);

        // === 4) Generate and show receipt ===
        if (matched != null && finalPayment != null) {
            // Generate .txt receipt file
            ReceiptGenerator.generateReceipt(customer, matched, finalPayment);

            // Update invoice status (UNPAID → PAID) in the invoice text
            InvoiceGenerator.updateInvoiceStatus(matched, "Paid");

            // Show on-screen receipt preview
            String receiptPreview = String.format(
                    "=========================\n" +
                            "  SMARTSHIP RECEIPT\n" +
                            "=========================\n\n" +
                            "Customer: %s\n" +
                            "Shipment ID: %d\n" +
                            "Tracking #: %s\n" +
                            "Amount Paid: $%.2f\n" +
                            "Payment Method: %s\n" +
                            "Status: %s\n" +
                            "Date: %s\n\n" +
                            "Origin: %s\n" +
                            "Destination: %s\n" +
                            "Weight: %.2f kg\n" +
                            "Zone: %s\n\n" +
                            "Thank you for shipping with SmartShip Jamaica!\n",
                    customer.getUsername(),
                    matched.getShipmentId(),
                    matched.getTrackingNumber(),
                    finalPayment.getAmount(),
                    finalPayment.getMethod(),
                    finalPayment.getStatus(),
                    finalPayment.getFormattedDate(),
                    matched.getSenderAddress(),
                    matched.getRecipientAddress(),
                    matched.getWeight(),
                    matched.getZone()
            );

            JTextArea textArea = new JTextArea(receiptPreview);
            textArea.setEditable(false);
            textArea.setFont(new java.awt.Font("Monospaced", java.awt.Font.PLAIN, 12));
            JOptionPane.showMessageDialog(null, new JScrollPane(textArea),
                    "Receipt for Shipment " + matched.getTrackingNumber(),
                    JOptionPane.INFORMATION_MESSAGE);
        }

        // === 5) Log ===
        paymentHistory.add("Customer: " + customer.getUsername() +
                " paid $" + round2(amount) + " via " + (method != null ? method : "Online") +
                " for shipment " + shipmentKey +
                " on " + new Date());
    }

    private void mirrorPaymentToDbAsCompleted(Payment finalPayment) {
        if (finalPayment == null) return;

        try {
            String shipmentKey = finalPayment.getShipmentId();
            Payment dbExisting = paymentDAO.findLatestForShipment(shipmentKey);

            if (dbExisting == null) {
                Payment p = new Payment();
                p.setCustomerTrn(finalPayment.getCustomerTrn());
                p.setShipmentId(finalPayment.getShipmentId());
                p.setAmount(finalPayment.getAmount());
                p.setMethod(finalPayment.getMethod());
                p.setStatus("Completed");
                p.setDateTime(finalPayment.getDateTime());
                paymentDAO.insert(p);
            } else {
                dbExisting.setCustomerTrn(finalPayment.getCustomerTrn());
                dbExisting.setAmount(finalPayment.getAmount());
                dbExisting.setMethod(finalPayment.getMethod());
                dbExisting.setStatus("Completed");
                dbExisting.setDateTime(LocalDateTime.now());
                paymentDAO.update(dbExisting);
            }
        } catch (Exception ex) {
            System.out.println("[PaymentController] Failed to mirror completed payment to DB: " + ex.getMessage());
        }
    }

    // =========================
    // UTILITIES
    // =========================
    private int generateId() {
        return Math.abs(UUID.randomUUID().toString().hashCode());
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    public List<String> getPaymentHistory() {
        return new ArrayList<>(paymentHistory);
    }
}
