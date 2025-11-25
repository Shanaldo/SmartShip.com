package storage;

import model.Customer;
import model.Shipment;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * InvoiceGenerator
 * ----------------
 * Handles creation, updating, and viewing of shipment invoices (.txt files).
 *
 * Used when a shipment is created but not yet paid.
 * Each invoice is saved in the /invoices folder as:
 *      Invoice_<TrackingNumber>.txt
 */
public class InvoiceGenerator {

    private static final String INVOICE_DIR = "invoices";
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    /**
     * Generates and saves a text invoice for an unpaid shipment.
     */
    public static void generateInvoice(Customer customer, Shipment shipment, double amountDue) {
        if (customer == null || shipment == null) {
            System.err.println("[InvoiceGenerator] Missing details — invoice not created.");
            return;
        }

        try {
            File folder = new File(INVOICE_DIR);
            if (!folder.exists()) folder.mkdir();

            String fileName = INVOICE_DIR + "/Invoice_" + shipment.getTrackingNumber() + ".txt";
            File file = new File(fileName);

            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
                writer.write(getInvoiceText(customer, shipment, amountDue));
            }

            System.out.println("Invoice saved: " + fileName);
        } catch (IOException e) {
            System.err.println("[InvoiceGenerator] Error writing invoice: " + e.getMessage());
        }
    }

    /**
     * Returns a formatted invoice as plain text (for display in a popup or console).
     */
    public static String getInvoiceText(Customer customer, Shipment shipment, double amountDue) {
        return String.format(
                "========================================\n" +
                "        SMARTSHIP JAMAICA INVOICE\n" +
                "========================================\n\n" +
                "*** CUSTOMER INFORMATION ***\n" +
                "Name: %s\n" +
                "TRN: %s\n" +
                "Email: %s\n" +
                "Phone: %s\n\n" +
                "*** SHIPMENT DETAILS ***\n" +
                "Shipment ID: %d\n" +
                "Tracking #: %s\n" +
                "Origin: %s\n" +
                "Destination: %s\n" +
                "Weight: %.2f kg\n" +
                "Zone: %s\n" +
                "Distance: %.2f km\n" +
                "Created On: %s\n\n" +
                "*** PAYMENT SUMMARY ***\n" +
                "Amount Due: $%.2f\n" +
                "Status: UNPAID\n" +
                "Date Issued: %s\n\n" +
                "========================================\n" +
                "Please make payment at your nearest SmartShip branch.\n" +
                "Thank you for choosing SmartShip Jamaica.\n" +
                "========================================",
                customer.getUsername(),
                customer.getTrn(),
                customer.getEmail(),
                customer.getPhone(),
                shipment.getShipmentId(),
                shipment.getTrackingNumber(),
                shipment.getSenderAddress(),
                shipment.getRecipientAddress(),
                shipment.getWeight(),
                shipment.getZone(),
                shipment.getDistance(),
                LocalDateTime.now().format(FORMAT),
                amountDue,
                LocalDateTime.now().format(FORMAT)
        );
    }

    /**
     * Loads an existing invoice from file, if found.
     */
    public static String loadInvoiceText(File file) {
        if (file == null || !file.exists()) return null;
        try {
            return new String(java.nio.file.Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[InvoiceGenerator] Error loading invoice: " + e.getMessage());
            return null;
        }
    }

    /**
     * Loads or regenerates an invoice by tracking number.
     * Returns the invoice text for viewing.
     */
    public static String getOrGenerateInvoice(Customer customer, Shipment shipment, double amountDue) {
        File file = new File(INVOICE_DIR + "/Invoice_" + shipment.getTrackingNumber() + ".txt");
        String text = loadInvoiceText(file);

        if (text == null) {
            generateInvoice(customer, shipment, amountDue);
            text = getInvoiceText(customer, shipment, amountDue);
        }

        return text;
    }

    /**
     * Updates an existing invoice’s payment status (e.g., UNPAID → PAID).
     */
    public static void updateInvoiceStatus(Shipment shipment, String newStatus) {
        if (shipment == null || newStatus == null) return;

        File file = new File(INVOICE_DIR + "/Invoice_" + shipment.getTrackingNumber() + ".txt");
        if (!file.exists()) {
            System.err.println("[InvoiceGenerator] Invoice file not found for update: " + file.getName());
            return;
        }

        try {
            String text = loadInvoiceText(file);
            if (text == null) return;

            // Replace only the "Status: ..." line
            String updated = text.replaceFirst("Status:\\s*UNPAID", "Status: " + newStatus.toUpperCase());

            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(file, false), StandardCharsets.UTF_8))) {
                writer.write(updated);
            }

            System.out.println("Invoice status updated to " + newStatus.toUpperCase() + " for " + file.getName());
        } catch (Exception e) {
            System.err.println("[InvoiceGenerator] Failed to update invoice status: " + e.getMessage());
        }
    }
}