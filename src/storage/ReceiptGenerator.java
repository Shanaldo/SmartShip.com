package storage;

import model.Payment;
import model.Shipment;
import util.Format;

/**
 * ReceiptGenerator
 * ----------------
 * Builds a payment receipt from the database records and saves a copy to
 * receipts/Receipt_<tracking>.txt.
 */
public final class ReceiptGenerator {

    private static final String DIR = "receipts";

    private ReceiptGenerator() {}

    public static String getReceiptText(Shipment s, Payment p) {
        StringBuilder sb = new StringBuilder();
        sb.append("==============================================\n");
        sb.append("          SMARTSHIP JAMAICA — RECEIPT\n");
        sb.append("==============================================\n\n");
        sb.append(String.format("Receipt No.   : RCPT-%05d%n", p.getPaymentId()));
        sb.append(String.format("Date paid     : %s%n", Format.dateTime(p.getDateTime())));
        sb.append(String.format("Paid by       : %s (TRN %s)%n%n", s.getCustomerName(), Format.safe(p.getCustomerTrn())));

        sb.append("SHIPMENT\n");
        sb.append(String.format("  Shipment ID : %d%n", s.getShipmentId()));
        sb.append(String.format("  Tracking #  : %s%n", s.getTrackingNumber()));
        sb.append(String.format("  To          : %s%n", Format.safe(s.getRecipientName())));
        sb.append(String.format("  Weight/Zone : %.2f kg / %s%n%n", s.getWeight(), s.getZone()));

        sb.append("----------------------------------------------\n");
        sb.append(String.format("  AMOUNT PAID : %s%n", Format.money(p.getAmount())));
        sb.append(String.format("  METHOD      : %s%n", Format.safe(p.getMethod())));
        sb.append("----------------------------------------------\n\n");
        sb.append("Thank you for shipping with SmartShip Jamaica!\n");
        sb.append("Questions? Open a ticket under Support in the app.\n");
        return sb.toString();
    }

    public static void save(Shipment s, Payment p) {
        InvoiceGenerator.writeFile(DIR, "Receipt_" + s.getTrackingNumber() + ".txt", getReceiptText(s, p));
    }
}
