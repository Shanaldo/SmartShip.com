package storage;

import model.Payment;
import model.Shipment;
import util.Format;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/**
 * InvoiceGenerator
 * ----------------
 * Builds the invoice text from the database records and saves a copy to
 * invoices/Invoice_<tracking>.txt.
 *
 * The text is always rebuilt from the current data, so an invoice can never
 * show an old amount or the wrong paid/unpaid status.
 */
public final class InvoiceGenerator {

    private static final String DIR = "invoices";

    private InvoiceGenerator() {}

    public static String getInvoiceText(Shipment s, Payment invoice) {
        String status = invoice == null ? "NOT YET ISSUED" : invoice.getDisplayStatus().toUpperCase();
        String number = invoice == null ? "—" : "INV-" + String.format("%05d", invoice.getPaymentId());
        String customer = s.getCustomer() == null ? "" : s.getCustomer().getUsername();
        String trn = s.getCustomerTrn();
        String email = s.getCustomer() == null ? "" : Format.safe(s.getCustomer().getEmail());
        String phone = s.getCustomer() == null ? "" : Format.safe(s.getCustomer().getPhone());

        StringBuilder sb = new StringBuilder();
        sb.append("==============================================\n");
        sb.append("          SMARTSHIP JAMAICA — INVOICE\n");
        sb.append("==============================================\n\n");
        sb.append(String.format("Invoice No.   : %s%n", number));
        sb.append(String.format("Date issued   : %s%n", invoice == null ? "—" : Format.dateTime(invoice.getDateTime())));
        sb.append(String.format("Status        : %s%n%n", status));

        sb.append("BILL TO\n");
        sb.append(String.format("  Name        : %s%n", customer));
        sb.append(String.format("  TRN         : %s%n", trn));
        sb.append(String.format("  Email       : %s%n", email));
        sb.append(String.format("  Phone       : %s%n%n", phone));

        sb.append("SHIPMENT\n");
        sb.append(String.format("  Shipment ID : %d%n", s.getShipmentId()));
        sb.append(String.format("  Tracking #  : %s%n", s.getTrackingNumber()));
        sb.append(String.format("  From        : %s%n", Format.safe(s.getSenderAddress())));
        sb.append(String.format("  To          : %s (%s)%n", Format.safe(s.getRecipientName()), Format.safe(s.getRecipientAddress())));
        sb.append(String.format("  Weight      : %.2f kg%n", s.getWeight()));
        sb.append(String.format("  Dimensions  : %.0f x %.0f x %.0f cm%n", s.getLength(), s.getWidth(), s.getHeight()));
        sb.append(String.format("  Type / Zone : %s / %s%n", s.getType(), s.getZone()));
        sb.append(String.format("  Distance    : %.1f km%n%n", s.getDistance()));

        sb.append("----------------------------------------------\n");
        sb.append(String.format("  AMOUNT DUE  : %s%n", invoice == null ? "—" : Format.money(invoice.getAmount())));
        if (invoice != null && invoice.isPaid()) {
            sb.append(String.format("  PAID        : %s via %s%n", Format.dateTime(invoice.getDateTime()), invoice.getMethod()));
        }
        sb.append("----------------------------------------------\n\n");
        if (invoice != null && invoice.isUnpaid()) {
            sb.append("Pay online from your SmartShip account, or at\n");
            sb.append("any SmartShip branch (cash or card).\n\n");
        }
        sb.append("Thank you for choosing SmartShip Jamaica.\n");
        return sb.toString();
    }

    /** Saves the invoice text to the invoices folder. */
    public static void save(Shipment s, Payment invoice) {
        writeFile(DIR, "Invoice_" + s.getTrackingNumber() + ".txt", getInvoiceText(s, invoice));
    }

    static void writeFile(String dir, String name, String text) {
        try {
            File folder = new File(dir);
            Files.createDirectories(folder.toPath());
            Files.writeString(new File(folder, name).toPath(), text, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("[Documents] Could not save " + name + ": " + e.getMessage());
        }
    }
}
