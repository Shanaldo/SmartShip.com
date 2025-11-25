package storage;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.*;

import model.Customer;
import model.Payment;
import model.Shipment;
import model.Driver;

/**
 * FileManager
 * -----------
 * Centralized class for all file-based data operations
 * (customers, shipments, payments, drivers).
 */
public class FileManager {

    // ============================================================
    //  FILE PATHS
    // ============================================================
    private static final String USER_FILE     = "customers.txt";
    private static final String SHIPMENT_FILE = "shipments.txt";
    private static final String PAYMENT_FILE  = "payments.txt";
    private static final String DRIVER_FILE   = "drivers.txt"; 
    private static final String CLERK_FILE   = "clerks.txt";  

    // Prefer full date-time, fall back to date-only for legacy rows
    private static final SimpleDateFormat DATE_TIME_FMT =
            new SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss");
    private static final SimpleDateFormat DATE_FMT =
            new SimpleDateFormat("yyyy-MM-dd");

    static {
        DATE_TIME_FMT.setLenient(false);
        DATE_FMT.setLenient(false);

        ensureFileExists(USER_FILE);
        ensureFileExists(SHIPMENT_FILE);
        ensureFileExists(PAYMENT_FILE);
        ensureFileExists(DRIVER_FILE);  
        ensureFileExists(CLERK_FILE);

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
        try {
            return Double.parseDouble(s.trim());
        } catch (Exception e) {
            return def;
        }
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

    private static boolean indexExists(String[] arr, int idx) {
        return arr != null && idx >= 0 && idx < arr.length;
    }

    private static String safeGet(String[] arr, int idx) {
        return indexExists(arr, idx) ? arr[idx] : "";
    }

    // ============================================================
    //  CUSTOMER SECTION
    // ============================================================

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

                    Customer c = new Customer();
                    c.setUsername(username);
                    c.setPassword(password);
                    c.setEmail(email);
                    c.setTrn(trn);
                    c.setPhone(phone);

                    // Optional address (new format: 6th column)
                    if (parts.length >= 6) {
                        c.setAddress(parts[5].trim());
                    } else {
                        c.setAddress("");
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
    //  DRIVER SECTION 
    // ============================================================

    /**
     * Layout for drivers.txt:
     *  0 - username      (also the licenceNumber)
     *  1 - password
     *  2 - first name
     *  3 - last name
     *  4 - phone number
     *  5 - vehicle type  (Truck, Van, Bike, etc.)
     */
    public static List<Driver> loadDrivers() {
        ensureFileExists(DRIVER_FILE);
        List<Driver> drivers = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(DRIVER_FILE), StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;

                String[] p = line.split(",");
                if (p.length >= 6) {
                    String username = p[0].trim();
                    String password = p[1].trim();
                    String fname    = p[2].trim();
                    String lname    = p[3].trim();
                    String phone    = p[4].trim();
                    String type     = p[5].trim();

                    Driver d = new Driver(
                            username,   // username
                            password,   // password
                            fname,      // first name
                            lname,      // last name
                            username,   // licenceNumber (using username as ID)
                            phone,      // phone
                            type        // vehicle type
                    );

                    drivers.add(d);
                }
            }

            System.out.println("Loaded " + drivers.size() + " drivers.");
        } catch (IOException e) {
            System.err.println("Error loading drivers: " + e.getMessage());
        }

        return drivers;
    }

    /** Overwrites drivers.txt with the given list. */
    public static void saveDrivers(List<Driver> drivers) {
        ensureFileExists(DRIVER_FILE);
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(DRIVER_FILE, false), StandardCharsets.UTF_8))) {

            for (Driver d : drivers) {
                writer.write(String.join(",",
                        sanitize(d.getUsername()),
                        sanitize(d.getPassword()),
                        sanitize(d.getFname()),
                        sanitize(d.getLname()),
                        sanitize(d.getPhoneNumber()),
                        sanitize(d.getVehicleType())
                ));
                writer.newLine();
            }

            System.out.println("Saved " + drivers.size() + " drivers.");
        } catch (IOException e) {
            System.err.println("Error saving drivers: " + e.getMessage());
        }
    }

    /** Optional helper – append a single driver. */
    public static void appendDriver(Driver d) {
        ensureFileExists(DRIVER_FILE);
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(DRIVER_FILE, true), StandardCharsets.UTF_8))) {

            writer.write(String.join(",",
                    sanitize(d.getUsername()),
                    sanitize(d.getPassword()),
                    sanitize(d.getFname()),
                    sanitize(d.getLname()),
                    sanitize(d.getPhoneNumber()),
                    sanitize(d.getVehicleType())
            ));
            writer.newLine();
            writer.flush();

            System.out.println("Added driver: " + d.getUsername());
        } catch (IOException e) {
            System.err.println("Error appending driver: " + e.getMessage());
        }
    }

    // ============================================================
    //  CLERK SECTION
    // ============================================================

    /**
     * Layout for clerks.txt:
     *  0 - clerkId
     *  1 - username
     *  2 - password
     *  3 - name
     *  4 - email
     *  5 - phone
     */
    public static List<model.Clerk> loadClerks() {
        ensureFileExists(CLERK_FILE);
        List<model.Clerk> clerks = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(CLERK_FILE), StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;

                String[] p = line.split(",");
                if (p.length >= 3) {
                    model.Clerk c = new model.Clerk();
                    c.setClerkId(p[0].trim());
                    c.setUsername(p[1].trim());
                    c.setPassword(p[2].trim());

                    if (p.length > 3) c.setName(p[3].trim());
                    if (p.length > 4) c.setEmail(p[4].trim());
                    if (p.length > 5) c.setPhoneNumber(p[5].trim());

                    clerks.add(c);
                }
            }

            System.out.println("Loaded " + clerks.size() + " clerks.");
        } catch (IOException e) {
            System.err.println("Error loading clerks: " + e.getMessage());
        }

        return clerks;
    }

    /** Overwrites clerks.txt */
    public static void saveClerks(List<model.Clerk> clerks) {
        ensureFileExists(CLERK_FILE);
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(CLERK_FILE, false), StandardCharsets.UTF_8))) {

            for (model.Clerk c : clerks) {
                writer.write(String.join(",",
                        sanitize(c.getClerkId()),
                        sanitize(c.getUsername()),
                        sanitize(c.getPassword()),
                        sanitize(c.getName()),
                        sanitize(c.getEmail()),
                        sanitize(c.getPhoneNumber())
                ));
                writer.newLine();
            }

            System.out.println("Saved " + clerks.size() + " clerks.");
        } catch (IOException e) {
            System.err.println("Error saving clerks: " + e.getMessage());
        }
    }

    /** Append single clerk */
    public static void appendClerk(model.Clerk c) {
        ensureFileExists(CLERK_FILE);
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(CLERK_FILE, true), StandardCharsets.UTF_8))) {

            writer.write(String.join(",",
                    sanitize(c.getClerkId()),
                    sanitize(c.getUsername()),
                    sanitize(c.getPassword()),
                    sanitize(c.getName()),
                    sanitize(c.getEmail()),
                    sanitize(c.getPhoneNumber())
            ));
            writer.newLine();
            writer.flush();

            System.out.println("Added clerk: " + c.getUsername());
        } catch (IOException e) {
            System.err.println("Error appending clerk: " + e.getMessage());
        }
    }

    // ============================================================
    //  SHIPMENT SECTION
    // ============================================================

    public static List<Shipment> loadShipments() {
        return loadShipments(loadCustomers());
    }

    public static List<Shipment> loadShipments(List<Customer> customers) {
        ensureFileExists(SHIPMENT_FILE);
        List<Shipment> shipments = new ArrayList<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(SHIPMENT_FILE), StandardCharsets.UTF_8))) {

            String line;
            while ((line = reader.readLine()) != null) {
                if (line.isBlank()) continue;

                String[] p = line.split(",");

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

                    double distanceLegacy = parseDoubleSafe(indexExists(p,12) ? p[12] : null, 0);
                    double distanceNew    = parseDoubleSafe(indexExists(p,20) ? p[20] : null, Double.NaN);
                    double finalDistance  = distanceLegacy;

                    if (!Double.isNaN(distanceNew)) {
                        finalDistance = distanceNew;
                    }
                    s.setDistance(finalDistance);

                    s.setType(safeGet(p,13));
                    s.setZone(safeGet(p,14));
                    s.setStatus(safeGet(p,15));
                    s.setAssignedDriver(safeGet(p,16));
                    s.setTrackingNumber(safeGet(p,17));

                    if (indexExists(p,18)) {
                        s.setAmountPaid(parseDoubleSafe(p[18], 0));
                    }

                    if (indexExists(p,19)) {
                        s.setPaymentDate(parseDateSafe(p[19]));
                    }

                    if (indexExists(p,20)) {
                        String col20 = p[20].trim();
                        if (!col20.isEmpty()) {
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

    public static void saveShipments(List<Shipment> shipments) {
        ensureFileExists(SHIPMENT_FILE);
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(SHIPMENT_FILE, false), StandardCharsets.UTF_8))) {

            for (Shipment s : shipments) {
                writer.write(s.toCSV());
                writer.newLine();
            }

            System.out.println("Saved " + shipments.size() + " shipments.");
        } catch (IOException e) {
            System.err.println("Error saving shipments: " + e.getMessage());
        }
    }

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
}
