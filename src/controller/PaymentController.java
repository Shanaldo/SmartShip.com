package controller;

import model.*;
import storage.FileManager;
import storage.ReceiptGenerator;
import storage.InvoiceGenerator;

import javax.swing.*;
import java.time.LocalDateTime;
import java.util.*;

/**
 * PaymentController
 * -----------------
 * Handles invoice creation, quoting, and payment processing.
 * - Use quote(...) to compute charges (single source of truth).
 * - Clerks can create invoices (Unpaid) via createOrUpdateInvoiceFor(...).
 * - Customers can complete payments (Completed) via processPayment(...).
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
    public Payment createOrUpdateInvoiceFor(Customer customer, Shipment shipment) {
        if (customer == null || shipment == null) return null;

        String trn = customer.getTrn();
        String shipmentKey = String.valueOf(shipment.getShipmentId());
        double amount = quote(shipment);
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
            FileManager.savePayments(payments);
        }

        // Generate Invoice File
        InvoiceGenerator.generateInvoice(customer, shipment, amount);

        paymentHistory.add("[Invoice Created/Updated] TRN=" + trn +
                ", Shipment=" + shipmentKey + ", Amount=$" + amount);
        return target;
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

        // === 1) Update shipment ===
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

        // === 2) Update payment record ===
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

        // === 3) Generate and show receipt ===
        if (matched != null && finalPayment != null) {
            // Generate .txt receipt file
            ReceiptGenerator.generateReceipt(customer, matched, finalPayment);

            // Update invoice status (UNPAID → PAID)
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

        // === 4) Log ===
        paymentHistory.add("Customer: " + customer.getUsername() +
                " paid $" + round2(amount) + " via " + (method != null ? method : "Online") +
                " for shipment " + shipmentKey +
                " on " + new Date());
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