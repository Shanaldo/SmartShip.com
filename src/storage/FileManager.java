package storage;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

import model.Customer;
import model.Payment;
import model.Shipment;

/**
 * FileManager
 * -----------
 * Centralized class for all file-based data operations (customers, shipments, payments).
 * Uses UTF-8 encoding for compatibility and CSV-style text storage.
 */
public class FileManager {

    // ============================================================
    //  FILE PATHS
    // ============================================================
    private static final String USER_FILE     = "customers.txt";
    private static final String SHIPMENT_FILE = "shipments.txt";
    private static final String PAYMENT_FILE  = "payments.txt";

    // Prefer full date-time, fall back to date-only for legacy rows
    private static final SimpleDateFormat DATE_TIME_FMT = new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
    private static final SimpleDateFormat DATE_FMT      = new SimpleDateFormat("yyyy-MM-dd");
    static {
        DATE_TIME_FMT.setLenient(false);
        DATE_FMT.setLenient(false);
    }

    static {
        ensureFileExists(USER_FILE);
        ensureFileExists(SHIPMENT_FILE);
        ensureFileExists(PAYMENT_FILE);
    }

    // ============================================================
    //  UTILITIES
    // ============================================================

    /** Ensures the specified data file exists before use. */
    private static void ensureFileExists(String filename) {
        File file = new File(filename);
        if (!file.exists()) {
            try {
                if (file.createNewFile()) {
                    System.out.println("Created data file: " + filename);
                }
            } catch (IOException e) {
                System.err.println("Could not create file: " + filename + " | " + e.getMessage());
            }
        }
    }

    /** Safely removes commas from text fields to prevent CSV breakage. */
    private static String sanitize(String value) {
        return value == null ? "" : value.replace(",", " ");
    }

    private static double parseDoubleSafe(String s, double def) {
        if (s == null || s.isBlank()) return def;
        try { return Double.parseDouble(s.trim()); } catch (Exception e) { return def; }
    }

    /** Parse date string trying full date-time first, then date-only (legacy). */
    private static Date parseDateSafe(String s) {
        if (s == null || s.isBlank()) return null;
        String trimmed = s.trim();
        try {
            return DATE_TIME_FMT.parse(trimmed);
        } catch (ParseException ignored) {
            try {
                return DATE_FMT.parse(trimmed);
            } catch (ParseException ignored2) {
                return null;
            }
        }
    }

    // ============================================================
    //  CUSTOMER SECTION
    // ============================================================

    /**
     * Loads all customers from the file.
     *
     * Layout:
     *  Legacy rows: username,password,email,trn,phone
     *  New rows:    username,password,email,trn,phone,address
     */
    public static List<Customer> loadCustomers() {
        ensureFileExists(USER_FILE);
        List<Customer> customers = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(USER_FILE), StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] parts = line.split(",");

                if (parts.length >= 5) {
                    String username = parts[0].trim();
                    String password = parts[1].trim();
                    String email    = parts[2].trim();
                    String trn      = parts[3].trim();
                    String phone    = parts[4].trim();

                    Customer c = new Customer(username, password, email, trn, phone);

                    // Optional address (new format: 6th column)
                    if (parts.length >= 6) {
                        c.setAddress(parts[5].trim());
                    } else {
                        c.setAddress(""); // no address stored in legacy row
                    }

                    customers.add(c);
                }
            }

            System.out.println("Loaded " + customers.size() + " customers.");
        } catch (IOException e) {
            System.err.println("Error loading customers: " + e.getMessage());
        }

        return customers;
    }

    /**
     * Saves the full list of customers (overwrites file).
     *
     * New layout: username,password,email,trn,phone,address
     */
    public static void saveCustomers(List<Customer> customers) {
        ensureFileExists(USER_FILE);
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(USER_FILE, false), StandardCharsets.UTF_8))) {

            for (Customer c : customers) {
                writer.write(String.join(",",
                        sanitize(c.getUsername()),
                        sanitize(c.getPassword()),
                        sanitize(c.getEmail()),
                        sanitize(c.getTrn()),
                        sanitize(c.getPhone()),
                        sanitize(c.getAddress())
                ));
                writer.newLine();
            }

            System.out.println("Saved " + customers.size() + " customers.");
        } catch (IOException e) {
            System.err.println("Error saving customers: " + e.getMessage());
        }
    }

    /**
     * Appends a single customer record to the end of the file.
     *
     * New layout: username,password,email,trn,phone,address
     */
    public static void appendCustomer(Customer c) {
        ensureFileExists(USER_FILE);
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(USER_FILE, true), StandardCharsets.UTF_8))) {

            writer.write(String.join(",",
                    sanitize(c.getUsername()),
                    sanitize(c.getPassword()),
                    sanitize(c.getEmail()),
                    sanitize(c.getTrn()),
                    sanitize(c.getPhone()),
                    sanitize(c.getAddress())
            ));
            writer.newLine();
            writer.flush();

            System.out.println("Added customer: " + c.getUsername());
        } catch (IOException e) {
            System.err.println("Error appending customer: " + e.getMessage());
        }
    }

    // ============================================================
    //  SHIPMENT SECTION
    // ============================================================

    /** Loads all shipments (without requiring customer list). */
    public static List<Shipment> loadShipments() {
        return loadShipments(loadCustomers());
    }

    /**
     * Loads shipments and maps them to existing customers (by username).
     *
     * CSV layout (current):
     *  0  - shipmentId
     *  1  - customer username
     *  2  - senderName
     *  3  - senderPhone
     *  4  - senderAddress
     *  5  - recipientName
     *  6  - recipientPhone
     *  7  - recipientAddress
     *  8  - weight
     *  9  - length
     *  10 - width
     *  11 - height
     *  12 - distance (legacy)
     *  13 - type
     *  14 - zone
     *  15 - status
     *  16 - assignedDriver
     *  17 - trackingNumber
     *  18 - amountPaid
     *  19 - paymentDate
     *  20 - distanceNew OR driverLicense (mixed, see logic below)
     */
    public static List<Shipment> loadShipments(List<Customer> customers) {
        ensureFileExists(SHIPMENT_FILE);
        List<Shipment> shipments = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(SHIPMENT_FILE), StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;

                String[] p = line.split(",");

                // Minimal columns check (up to tracking number)
                if (p.length >= 18) {
                    String username = p[1].trim();
                    Customer linkedCustomer = customers.stream()
                            .filter(c -> c.getUsername().equalsIgnoreCase(username))
                            .findFirst()
                            .orElse(null);

                    Shipment s = new Shipment();
                    s.setShipmentId((int) parseDoubleSafe(safeGet(p, 0), 0));
                    s.setCustomer(linkedCustomer);
                    s.setSenderName(safeGet(p, 2));
                    s.setSenderPhone(safeGet(p, 3));
                    s.setSenderAddress(safeGet(p, 4));
                    s.setRecipientName(safeGet(p, 5));
                    s.setRecipientPhone(safeGet(p, 6));
                    s.setRecipientAddress(safeGet(p, 7));
                    s.setWeight(parseDoubleSafe(safeGet(p, 8), 0));
                    s.setLength(parseDoubleSafe(safeGet(p, 9), 0));
                    s.setWidth(parseDoubleSafe(safeGet(p,10), 0));
                    s.setHeight(parseDoubleSafe(safeGet(p,11), 0));

                    // ---- DISTANCE (legacy/new) + driverLicense handling ----
                    double distanceLegacy = parseDoubleSafe(indexExists(p,12) ? p[12] : null, 0);
                    double distanceNew    = parseDoubleSafe(indexExists(p,20) ? p[20] : null, Double.NaN);
                    double finalDistance  = distanceLegacy;

                    // If column 20 is numeric, treat as new distance (old format)
                    if (!Double.isNaN(distanceNew)) {
                        finalDistance = distanceNew;
                    }
                    s.setDistance(finalDistance);

                    s.setType(safeGet(p,13));
                    s.setZone(safeGet(p,14));
                    s.setStatus(safeGet(p,15));
                    s.setAssignedDriver(safeGet(p,16));
                    s.setTrackingNumber(safeGet(p,17));

                    // Amount Paid
                    if (indexExists(p,18)) {
                        s.setAmountPaid(parseDoubleSafe(p[18], 0));
                    }

                    // Payment Date (supports date-time + legacy date-only)
                    if (indexExists(p,19)) {
                        s.setPaymentDate(parseDateSafe(p[19]));
                    }

                    // Driver Licence (NEW) - if column 20 is NON-numeric, treat as licence
                    if (indexExists(p,20)) {
                        String col20 = p[20].trim();
                        if (!col20.isEmpty()) {
                            // "numeric" check: if it's pure number (old distanceNew), ignore for licence
                            if (!col20.matches("-?\\d+(\\.\\d+)?")) {
                                s.setDriverLicense(col20);
                            }
                        }
                    }

                    shipments.add(s);
                }
            }

            System.out.println("Loaded " + shipments.size() + " shipments.");
        } catch (IOException e) {
            System.err.println("Error loading shipments: " + e.getMessage());
        }

        return shipments;
    }

    /** Saves all shipments (overwrites file). */
    public static void saveShipments(List<Shipment> shipments) {
        ensureFileExists(SHIPMENT_FILE);
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(SHIPMENT_FILE, false), StandardCharsets.UTF_8))) {

            for (Shipment s : shipments) {
                writer.write(s.toCSV());  // toCSV writes distance + driverLicense
                writer.newLine();
            }

            System.out.println("Saved " + shipments.size() + " shipments.");
        } catch (IOException e) {
            System.err.println("Error saving shipments: " + e.getMessage());
        }
    }

    /** Adds one shipment to the end of the file. */
    public static void appendShipment(Shipment s) {
        ensureFileExists(SHIPMENT_FILE);
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(SHIPMENT_FILE, true), StandardCharsets.UTF_8))) {

            writer.write(s.toCSV());
            writer.newLine();
            writer.flush();

            System.out.println("Added shipment #" + s.getShipmentId());
        } catch (IOException e) {
            System.err.println("Error appending shipment: " + e.getMessage());
        }
    }

    // ============================================================
    //  PAYMENT SECTION
    // ============================================================

    /** Overwrites all payment records. */
    public static void savePayments(List<Payment> payments) {
        ensureFileExists(PAYMENT_FILE);
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(PAYMENT_FILE, false), StandardCharsets.UTF_8))) {

            for (Payment p : payments) {
                writer.write(p.toCSV());
                writer.newLine();
            }

            System.out.println("Saved " + payments.size() + " payments.");
        } catch (IOException e) {
            System.err.println("Error saving payments: " + e.getMessage());
        }
    }

    /** Saves a single payment record (append mode). */
    public static void appendPayment(Payment payment) {
        ensureFileExists(PAYMENT_FILE);
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(PAYMENT_FILE, true), StandardCharsets.UTF_8))) {

            writer.write(payment.toCSV());
            writer.newLine();
            writer.flush();

            System.out.println("Saved payment for shipment " + payment.getShipmentId());
        } catch (IOException e) {
            System.err.println("Error saving payment: " + e.getMessage());
        }
    }

    /** Loads all payments. */
    public static List<Payment> loadPayments() {
        ensureFileExists(PAYMENT_FILE);
        List<Payment> payments = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(PAYMENT_FILE), StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;

                Payment payment = Payment.fromCSV(line);
                if (payment != null) payments.add(payment);
            }

            System.out.println("Loaded " + payments.size() + " payments.");
        } catch (IOException e) {
            System.err.println("Error loading payments: " + e.getMessage());
        }

        return payments;
    }

    // ============================================================
    //  INTERNAL HELPERS
    // ============================================================

    private static boolean indexExists(String[] arr, int idx) {
        return arr != null && idx >= 0 && idx < arr.length;
    }

    private static String safeGet(String[] arr, int idx) {
        return indexExists(arr, idx) ? arr[idx] : "";
    }
}
