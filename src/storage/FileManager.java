package storage;

import model.*;
import util.Format;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Function;

/**
 * FileManager
 * -----------
 * Writes CSV backup copies of the database to the folder data/backup/.
 *
 * MySQL is the ONE place the program reads data from. These files are
 * export-only: they are rewritten after every change so there is always a
 * readable copy (you can open them in Excel), but the program never loads
 * from them. In the original version the program read from both, and the
 * two copies kept overwriting each other – that caused the lost payments.
 *
 * Passwords are never written to the backup files.
 */
public final class FileManager {

    public static final File BACKUP_DIR = new File("data" + File.separator + "backup");

    private FileManager() {}

    // ---------------- One file per table ----------------

    public static void saveCustomers(List<Customer> list) {
        write("customers.csv", list,
                new String[]{"customer_id", "name", "trn", "email", "phone", "address", "status", "pickup_location", "credit_balance"},
                c -> new Object[]{c.getCustomerId(), c.getUsername(), c.getTrn(), c.getEmail(), c.getPhone(),
                        c.getAddressDisplay(), c.getStatus(), c.getPickupLocation(), c.getCreditBalance()});
    }

    public static void saveShipments(List<Shipment> list) {
        write("shipments.csv", list,
                new String[]{"shipment_id", "tracking_number", "customer", "customer_trn", "sender", "sender_phone",
                        "sender_address", "recipient", "recipient_phone", "recipient_address", "weight_kg",
                        "length_cm", "width_cm", "height_cm", "distance_km", "type", "zone", "status",
                        "driver_licence", "driver_name", "amount_paid", "payment_date", "created"},
                s -> new Object[]{s.getShipmentId(), s.getTrackingNumber(), s.getCustomerName(), s.getCustomerTrn(),
                        s.getSenderName(), s.getSenderPhone(), s.getSenderAddress(), s.getRecipientName(),
                        s.getRecipientPhone(), s.getRecipientAddress(), s.getWeight(), s.getLength(), s.getWidth(),
                        s.getHeight(), s.getDistance(), s.getType(), s.getZone(), s.getStatus(),
                        s.getDriverLicense(), s.getAssignedDriver(), s.getAmountPaid(),
                        Format.dateTime(s.getPaymentDate()), Format.dateTime(s.getCreatedDate())});
    }

    public static void savePayments(List<Payment> list) {
        write("payments.csv", list,
                new String[]{"payment_id", "customer_trn", "shipment_id", "amount", "method", "status", "date"},
                p -> new Object[]{p.getPaymentId(), p.getCustomerTrn(), p.getShipmentId(), p.getAmount(),
                        p.getMethod(), p.getStatus(), Format.dateTime(p.getDateTime())});
    }

    public static void saveDrivers(List<Driver> list) {
        write("drivers.csv", list,
                new String[]{"licence", "first_name", "last_name", "phone", "vehicle", "capacity", "status"},
                d -> new Object[]{d.getLicenseNumber(), d.getFname(), d.getLname(), d.getPhoneNumber(),
                        d.getVehicleType(), d.getVehicleCapacity(), d.getStatus()});
    }

    public static void saveClerks(List<Clerk> list) {
        write("clerks.csv", list,
                new String[]{"clerk_id", "username", "name", "email", "phone", "status"},
                c -> new Object[]{c.getClerkId(), c.getUsername(), c.getName(), c.getEmail(),
                        c.getPhoneNumber(), c.getStatus()});
    }

    /** Writes every backup file now (Manager → Settings → Export backup). Returns the folder used. */
    public static File exportAll() {
        saveCustomers(new CustomerDAO().findAll());
        saveShipments(new ShipmentDAO().findAll());
        savePayments(new PaymentDAO().findAll());
        saveDrivers(new DriverDAO().findAll());
        saveClerks(new ClerkDAO().findAll());
        return BACKUP_DIR.getAbsoluteFile();
    }

    // ---------------- CSV writer ----------------

    private static <T> void write(String fileName, List<T> rows, String[] header, Function<T, Object[]> toRow) {
        try {
            Files.createDirectories(BACKUP_DIR.toPath());
            Path path = BACKUP_DIR.toPath().resolve(fileName);
            try (BufferedWriter w = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                w.write(String.join(",", header));
                w.newLine();
                for (T row : rows) {
                    Object[] values = toRow.apply(row);
                    StringBuilder line = new StringBuilder();
                    for (int i = 0; i < values.length; i++) {
                        if (i > 0) line.append(',');
                        line.append(csv(values[i]));
                    }
                    w.write(line.toString());
                    w.newLine();
                }
            }
        } catch (IOException e) {
            System.err.println("[FileManager] Could not write backup " + fileName + ": " + e.getMessage());
        }
    }

    /** Quotes a value if it contains a comma, quote or line break (standard CSV rules). */
    static String csv(Object value) {
        if (value == null) return "";
        String s = value.toString();
        if (s.contains(",") || s.contains("\"") || s.contains("\n")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
