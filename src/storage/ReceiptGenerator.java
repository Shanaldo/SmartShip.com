package storage;

import model.Customer;
import model.Shipment;
import model.Payment;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;

/**
 * ReceiptGenerator
 * ----------------
 * Handles creation and retrieval of customer payment receipts (.txt files).
 *
 * Used when a payment is completed.
 * Saves receipts under: /receipts/Receipt_<TrackingNumber>.txt
 */
public class ReceiptGenerator {

    private static final String RECEIPT_DIR = "receipts";
    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // ======================================================
    // RECEIPT GENERATION
    // ======================================================

    public static void generateReceipt(Customer customer, Shipment shipment, Payment payment) {
        if (customer == null || shipment == null || payment == null) {
            System.err.println("[ReceiptGenerator] Missing details — receipt not created.");
            return;
        }

        try {
            File folder = new File(RECEIPT_DIR);
            if (!folder.exists()) folder.mkdir();

            String fileName = RECEIPT_DIR + "/Receipt_" + shipment.getTrackingNumber() + ".txt";
            File file = new File(fileName);

            try (BufferedWriter writer = new BufferedWriter(
                    new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
                writer.write(getReceiptText(customer, shipment, payment));
            }

            System.out.println("Receipt saved: " + fileName);
        } catch (IOException e) {
            System.err.println("[ReceiptGenerator] Error writing receipt: " + e.getMessage());
        }
    }

    public static String getReceiptText(Customer customer, Shipment shipment, Payment payment) {
        return String.format(
                "========================================\n" +
                "        SMARTSHIP JAMAICA RECEIPT\n" +
                "========================================\n\n" +
                "*** CUSTOMER INFORMATION ***\n" +
                "Name: %s\n" +
                "TRN: %s\n\n" +
                "*** SHIPMENT DETAILS ***\n" +
                "Shipment ID: %d\n" +
                "Tracking #: %s\n" +
                "Status: %s\n" +
                "Amount Paid: $%.2f\n\n" +
                "*** PAYMENT INFORMATION ***\n" +
                "Payment ID: %d\n" +
                "Method: %s\n" +
                "Date: %s\n\n" +
                "========================================\n" +
                "Thank you for using SmartShip Jamaica!\n" +
                "For support: support@smartship.com\n" +
                "========================================",
                customer.getUsername(),
                customer.getTrn(),
                shipment.getShipmentId(),
                shipment.getTrackingNumber(),
                shipment.getStatus(),
                payment.getAmount(),
                payment.getPaymentId(),
                payment.getMethod(),
                payment.getDateTime().format(FORMAT)
        );
    }

    // ======================================================
    // FILE LOADERS (Shared)
    // ======================================================

    public static String loadReceiptText(File file) {
        if (file == null || !file.exists()) return null;
        try {
            return new String(java.nio.file.Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[ReceiptGenerator] Error loading receipt: " + e.getMessage());
            return null;
        }
    }

    public static String getOrGenerateReceipt(Customer customer, Shipment shipment, Payment payment) {
        File file = new File(RECEIPT_DIR + "/Receipt_" + shipment.getTrackingNumber() + ".txt");
        String text = loadReceiptText(file);

        if (text == null) {
            generateReceipt(customer, shipment, payment);
            text = getReceiptText(customer, shipment, payment);
        }

        return text;
    }
}
