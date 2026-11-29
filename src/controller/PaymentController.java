package controller;

import model.*;
import storage.*;

import java.util.List;
import java.util.Map;

/**
 * PaymentController
 * -----------------
 * Pricing, invoices and payments.
 *
 *  - quote(...) is the ONE pricing formula in the program (the original had
 *    a second, different formula in Shipment.getCost()).
 *  - An invoice is a payments row with status "Unpaid". It is issued
 *    automatically when a clerk marks a shipment Processed.
 *  - Paying it (cash, card or store credit) marks the row "Completed" and
 *    sets the shipment to "Paid" in the database – nothing is kept only in a file.
 */
public class PaymentController {

    // =========================
    // PRICING (J$)
    // =========================
    public static final double BASE_FEE       = 640.00;
    public static final double RATE_PER_KG    = 1280.10;
    public static final double RATE_PER_KM    = 170.24;
    public static final double MIN_CHARGE     = 19.99;
    public static final double FUEL_SURCHARGE = 0.10;
    public static final double DIM_DIVISOR_CM = 5000.0;   // volumetric weight = L×W×H / 5000

    public static final Map<String, Double> ZONE_MULT = Map.of(
            "Zone 1", 1.00, "Zone 2", 1.18, "Zone 3", 1.35, "Zone 4", 1.55);

    public static final Map<String, Double> TYPE_SURCHARGE = Map.of(
            "Standard", 0.00, "Express", 0.30, "Fragile", 0.18);

    public static final String METHOD_CASH   = "Cash";
    public static final String METHOD_CREDIT = "Store Credit";

    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final ShipmentDAO shipmentDAO = new ShipmentDAO();
    private final CustomerDAO customerDAO = new CustomerDAO();
    private final CreditDAO creditDAO = new CreditDAO();

    /**
     * Price of a shipment:
     *   (base + billable kg × rate + km × rate) × zone × (1 + type surcharge) × (1 + fuel)
     * where billable kg is the larger of the real weight and the volumetric weight.
     */
    public static double quote(Shipment s) {
        if (s == null) return 0.0;
        double weightKg = Math.max(0, s.getWeight());
        double volKg = 0.0;
        if (s.getLength() > 0 && s.getWidth() > 0 && s.getHeight() > 0) {
            volKg = (s.getLength() * s.getWidth() * s.getHeight()) / DIM_DIVISOR_CM;
        }
        double billableKg = Math.max(weightKg, volKg);
        double distKm = Math.max(0, s.getDistance());

        double subtotal = BASE_FEE + billableKg * RATE_PER_KG + distKm * RATE_PER_KM;
        subtotal *= ZONE_MULT.getOrDefault(s.getZone(), 1.0);
        subtotal *= 1.0 + TYPE_SURCHARGE.getOrDefault(s.getType() == null ? "Standard" : s.getType(), 0.0);
        subtotal *= 1.0 + FUEL_SURCHARGE;
        return round2(Math.max(subtotal, MIN_CHARGE));
    }

    /** Volumetric weight shown on the create-shipment screen. */
    public static double volumetricKg(double l, double w, double h) {
        return (l > 0 && w > 0 && h > 0) ? round2(l * w * h / DIM_DIVISOR_CM) : 0;
    }

    // =========================
    // INVOICES
    // =========================

    /** The current invoice/payment for a shipment, or null if none was issued yet. */
    public Payment getInvoice(Shipment s) {
        return paymentDAO.findCurrentForShipment(String.valueOf(s.getShipmentId()));
    }

    /**
     * Issues an UNPAID invoice for the shipment (or re-quotes the existing unpaid one).
     * If the shipment is already paid, the completed payment is returned unchanged.
     */
    public synchronized Payment issueInvoice(Shipment s) {
        String key = String.valueOf(s.getShipmentId());
        double amount = quote(s);
        Payment existing = paymentDAO.findCurrentForShipment(key);

        if (existing != null && existing.isPaid()) return existing;

        if (existing != null && existing.isUnpaid()) {
            paymentDAO.updateUnpaidAmount(existing.getPaymentId(), amount);
        } else {
            Payment p = new Payment();
            p.setCustomerTrn(s.getCustomerTrn());
            p.setShipmentId(key);
            p.setAmount(amount);
            p.setMethod("-");
            p.setStatus(Payment.UNPAID);
            paymentDAO.insert(p);
        }
        Payment saved = paymentDAO.findCurrentForShipment(key);
        if (saved != null) InvoiceGenerator.save(s, saved);
        backup();
        return saved;
    }

    /** Cancelled shipments: the unpaid invoice is voided so it no longer shows as owed. */
    public void voidInvoice(Shipment s) {
        Payment p = getInvoice(s);
        if (p != null && p.isUnpaid()) {
            paymentDAO.markVoid(p.getPaymentId());
            backup();
        }
    }

    // =========================
    // PAYMENTS
    // =========================

    /**
     * Pays an invoice with cash or card.
     * @param method "Cash" or a card description such as "Card ending 4242"
     * @return null on success, or an error message
     */
    public synchronized String payInvoice(Payment invoice, String method) {
        String err = checkPayable(invoice);
        if (err != null) return err;
        if (!paymentDAO.markPaid(invoice.getPaymentId(), method)) {
            return "This invoice was already paid or could not be updated.";
        }
        afterPayment(invoice);
        return null;
    }

    /** Pays an invoice from the customer's store credit balance. */
    public synchronized String payWithCredit(Customer customer, Payment invoice) {
        String err = checkPayable(invoice);
        if (err != null) return err;

        double amount = invoice.getAmount();
        // 1) take the credit (only succeeds if the balance is enough)
        if (!customerDAO.deductCredit(customer.getCustomerId(), amount)) {
            return "Not enough store credit. Your balance is "
                    + util.Format.money(customerDAO.getCreditBalance(customer.getCustomerId())) + ".";
        }
        // 2) mark the invoice paid – if that fails, give the credit back
        if (!paymentDAO.markPaid(invoice.getPaymentId(), METHOD_CREDIT)) {
            customerDAO.addCredit(customer.getCustomerId(), amount);
            return "This invoice was already paid or could not be updated. Your credit was not charged.";
        }
        creditDAO.insert(customer.getCustomerId(), -amount, CreditTransaction.PAYMENT,
                "Invoice INV-" + String.format("%05d", invoice.getPaymentId()) + " (shipment " + invoice.getShipmentId() + ")");
        customer.setCreditBalance(customerDAO.getCreditBalance(customer.getCustomerId()));
        afterPayment(invoice);
        return null;
    }

    private String checkPayable(Payment invoice) {
        if (invoice == null) return "No invoice selected.";
        Payment fresh = paymentDAO.findById(invoice.getPaymentId());
        if (fresh == null) return "That invoice no longer exists.";
        if (fresh.isPaid()) return "This invoice has already been paid.";
        if (!fresh.isUnpaid()) return "This invoice is " + fresh.getStatus() + " and cannot be paid.";
        invoice.setAmount(fresh.getAmount());
        return null;
    }

    /**
     * The shipment a payment belongs to. Payments store the shipment ID as text;
     * a few rows made by the original version stored the tracking number instead,
     * so both are tried.
     */
    public Shipment findShipmentFor(Payment p) {
        if (p == null || p.getShipmentId() == null) return null;
        String key = p.getShipmentId().trim();
        if (key.matches("\\d+")) return shipmentDAO.findById(Integer.parseInt(key));
        return shipmentDAO.findByTracking(key);
    }

    /** Shared by every payment method: shipment → Paid, receipt + invoice files, backup. */
    private void afterPayment(Payment invoice) {
        Shipment s = findShipmentFor(invoice);
        if (s != null) {
            shipmentDAO.updateStatus(s.getShipmentId(), ShipmentStatus.PAID);
            s.setStatus(ShipmentStatus.PAID);
        }
        Payment paid = paymentDAO.findById(invoice.getPaymentId());
        if (s != null && paid != null) {
            ReceiptGenerator.save(s, paid);
            InvoiceGenerator.save(s, paid);
        }
        if (paid != null) {
            invoice.setStatus(paid.getStatus());
            invoice.setMethod(paid.getMethod());
            invoice.setDateTime(paid.getDateTime());
        }
        backup();
        FileManager.saveShipments(shipmentDAO.findAll());
    }

    // =========================
    // QUERIES
    // =========================

    public List<Payment> getAllPayments()        { return paymentDAO.findAll(); }
    public List<Payment> getUnpaidInvoices()     { return paymentDAO.findByStatus(Payment.UNPAID); }
    public List<Payment> getCompletedPayments()  { return paymentDAO.findByStatus(Payment.COMPLETED); }
    public List<Payment> getPaymentsFor(Customer c) { return paymentDAO.findByCustomerTrn(c.getTrn()); }
    public double getTotalRevenue()              { return paymentDAO.totalRevenue(); }
    public Payment findPayment(int paymentId)    { return paymentDAO.findById(paymentId); }

    public String getInvoiceText(Shipment s) {
        return InvoiceGenerator.getInvoiceText(s, getInvoice(s));
    }

    public String getReceiptText(Shipment s, Payment p) {
        return ReceiptGenerator.getReceiptText(s, p);
    }

    private void backup() {
        FileManager.savePayments(paymentDAO.findAll());
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }
}
