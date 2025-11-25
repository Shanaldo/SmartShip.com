package controller;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

import model.Customer;
import model.Clerk;
import model.Manager;
import storage.FileManager;

/**
 * UserController
 *
 * Manages customer, clerk, and manager accounts and login operations.
 * Allows login using either TRN or username (and ID for staff).
 * Works entirely with plain-text passwords (for simplicity).
 */
public class UserController {

    // === Thread-safe lists for UI usage ===
    private final List<Customer> customers;
    private final List<Clerk> clerks;
    private final List<Manager> managers;

    /**
     * Loads all users from file (where applicable) and initializes default staff.
     */
    public UserController() {
        // Customers are persisted via FileManager
        this.customers = new CopyOnWriteArrayList<>(FileManager.loadCustomers());

        // Clerks are also persisted; if none found, we add a default admin clerk
        List<Clerk> loadedClerks;
        try {
            loadedClerks = FileManager.loadClerks();
        } catch (Exception ex) {
            loadedClerks = new ArrayList<>();
        }
        this.clerks = new CopyOnWriteArrayList<>(loadedClerks);

        // Managers – for now just default in-memory manager
        this.managers  = new CopyOnWriteArrayList<>();

        // === Ensure default Clerk (system bootstrap account) ===
        if (clerks.isEmpty()) {
            Clerk defaultClerk = new Clerk();
            defaultClerk.setClerkId("C001");
            defaultClerk.setUsername("admin");
            defaultClerk.setPassword("admin@123");
            defaultClerk.setName("System Clerk");
            defaultClerk.setStatus("Active");

            clerks.add(defaultClerk);
            saveClerks();

            log("Created default system clerk: " + defaultClerk.getUsername());
        }


        // === Default Manager ===
        Manager defaultManager = new Manager("M001", "manager", "manager123", "System Manager");
        managers.add(defaultManager);

        log("Loaded " + customers.size() + " customer(s) from file.");
        log("Loaded " + clerks.size()    + " clerk(s).");
        log("Loaded " + managers.size()  + " manager(s).");
    }

    // =====================================================
    // LOGIN
    // =====================================================

    /**
     * Handles login for Customer, Manager, and Clerk accounts.
     *
     * @param identifier Username / TRN / Staff ID
     * @param password   Plain-text password
     * @return Object (Customer, Manager, or Clerk) if valid, null if invalid
     */
    public synchronized Object login(String identifier, String password) {
        if (isEmpty(identifier) || isEmpty(password)) return null;
        String id  = identifier.trim();
        String pwd = password.trim();

        // === Try Customer login (username OR TRN) ===
        for (Customer c : customers) {
            boolean matchesId =
                    c.getTrn().equalsIgnoreCase(id) ||
                    c.getUsername().equalsIgnoreCase(id);

            if (matchesId && c.getPassword().equals(pwd)) {
                log("Customer login success: " + c.getUsername());
                return c;
            }
        }

        // === Try Manager login (username OR managerId) ===
        for (Manager manager : managers) {
            boolean matchesId =
                    manager.getUsername().equalsIgnoreCase(id) ||
                    manager.getManagerId().equalsIgnoreCase(id);

            if (matchesId && manager.getPassword().equals(pwd)) {
                log("Manager login success: " + manager.getUsername());
                return manager;
            }
        }

        // === Try Clerk login (username OR clerkId) ===
        for (Clerk clerk : clerks) {
            boolean matchesId =
                    clerk.getUsername().equalsIgnoreCase(id) ||
                    clerk.getClerkId().equalsIgnoreCase(id);

            if (matchesId && clerk.getPassword().equals(pwd)) {
                log("Clerk login success: " + clerk.getUsername());
                return clerk;
            }
        }

        log("Invalid login attempt for: " + identifier);
        return null;
    }

    // =====================================================
    // CUSTOMERS
    // =====================================================

    /**
     * Adds a new customer if TRN and username are unique.
     */
    public synchronized boolean addCustomer(Customer customer) {
        if (customer == null || isEmpty(customer.getTrn()) || isEmpty(customer.getUsername())) {
            return false;
        }

        if (trnExists(customer.getTrn())) {
            log("TRN already exists: " + customer.getTrn());
            return false;
        }

        if (customerUsernameExists(customer.getUsername())) {
            log("Customer username already exists: " + customer.getUsername());
            return false;
        }

        customers.add(customer);
       
        saveCustomers();
        log("Customer added: " + customer.getUsername());
        return true;
    }

    /**
     * Updates an existing customer (matched by username).
     */
    public synchronized boolean updateCustomer(Customer updated) {
        if (updated == null || isEmpty(updated.getUsername())) return false;

        boolean found = false;
        for (int i = 0; i < customers.size(); i++) {
            Customer c = customers.get(i);
            if (c.getUsername().equalsIgnoreCase(updated.getUsername())) {
                customers.set(i, updated);
                found = true;
                break;
            }
        }

        if (found) {
            saveCustomers();
            log("Customer updated: " + updated.getUsername());
        }
        return found;
    }

    /**
     * Removes a customer by username (or TRN).
     */
    public synchronized boolean removeCustomer(String identifier) {
        if (isEmpty(identifier)) return false;
        String id = identifier.trim();

        boolean removed = customers.removeIf(c ->
                c.getUsername().equalsIgnoreCase(id) ||
                c.getTrn().equalsIgnoreCase(id)
        );

        if (removed) {
            saveCustomers();
            log("Customer removed: " + identifier);
        }
        return removed;
    }

    public boolean trnExists(String trn) {
        if (isEmpty(trn)) return false;
        return customers.stream()
                .anyMatch(c -> c.getTrn().equalsIgnoreCase(trn.trim()));
    }

    public boolean customerUsernameExists(String username) {
        if (isEmpty(username)) return false;
        return customers.stream()
                .anyMatch(c -> c.getUsername().equalsIgnoreCase(username.trim()));
    }

    public List<Customer> getAllCustomers() {
        return new ArrayList<>(customers);
    }

    public synchronized void reloadCustomers() {
        customers.clear();
        customers.addAll(FileManager.loadCustomers());
        log("Reloaded " + customers.size() + " customer(s) from file.");
    }

    /// =====================================================
    // CLERKS
    // =====================================================

    /**
     * Adds a new clerk if username is unique.
     * If clerkId is missing, generates one (C001, C002, ...).
     */
    public synchronized boolean addClerk(Clerk clerk) {
        if (clerk == null || isEmpty(clerk.getUsername())) {
            return false;
        }

        if (clerkUsernameExists(clerk.getUsername())) {
            log("Clerk username already exists: " + clerk.getUsername());
            return false;
        }

        // Auto-generate id if needed
        if (isEmpty(clerk.getClerkId())) {
            clerk.setClerkId(generateNextClerkId());
        }

        clerks.add(clerk);
        saveClerks();
        log("Clerk added: " + clerk.getUsername() + " (" + clerk.getClerkId() + ")");
        return true;
    }

    /**
     * Updates an existing clerk (matched by username).
     */
    public synchronized boolean updateClerk(Clerk updated) {
        if (updated == null || isEmpty(updated.getUsername())) return false;

        boolean found = false;
        for (int i = 0; i < clerks.size(); i++) {
            Clerk c = clerks.get(i);
            if (c.getUsername().equalsIgnoreCase(updated.getUsername())) {

                // keep existing clerkId if updated doesn't have one
                if (isEmpty(updated.getClerkId())) {
                    updated.setClerkId(c.getClerkId());
                }
                clerks.set(i, updated);
                found = true;
                break;
            }
        }

        if (found) {
            saveClerks();
            log("Clerk updated: " + updated.getUsername());
        }
        return found;
    }

    /**
     * Removes a clerk by ID or username.
     */
    public synchronized boolean removeClerk(String identifier) {
        if (isEmpty(identifier)) return false;
        String id = identifier.trim();

        boolean removed = clerks.removeIf(c ->
                id.equalsIgnoreCase(c.getClerkId()) ||
                id.equalsIgnoreCase(c.getUsername())
        );

        if (removed) {
            saveClerks();
            log("Clerk removed: " + identifier);
        }
        return removed;
    }

    public List<Clerk> getAllClerks() {
        return new ArrayList<>(clerks);
    }

    public boolean clerkUsernameExists(String username) {
        if (isEmpty(username)) return false;
        return clerks.stream()
                .anyMatch(c -> c.getUsername().equalsIgnoreCase(username.trim()));
    }

    public boolean clerkIdExists(String clerkId) {
        if (isEmpty(clerkId)) return false;
        return clerks.stream()
                .anyMatch(c -> clerkId.trim().equalsIgnoreCase(c.getClerkId()));
    }

    /** Simple ID generator: C001, C002, ... based on current list. */
    private String generateNextClerkId() {
        int max = 0;
        for (Clerk c : clerks) {
            String id = c.getClerkId();
            if (id != null && id.toUpperCase().startsWith("C")) {
                try {
                    int num = Integer.parseInt(id.substring(1));
                    if (num > max) max = num;
                } catch (NumberFormatException ignored) {}
            }
        }
        int next = max + 1;
        return String.format("C%03d", next);
    }

    // =====================================================
    // MANAGERS (still just default ones for now)
    // =====================================================

    public List<Manager> getAllManagers() {
        return new ArrayList<>(managers);
    }

    // =====================================================
    // INTERNAL SAVE HELPERS
    // =====================================================

    private void saveCustomers() {
        try {
            FileManager.saveCustomers(new ArrayList<>(customers));
        } catch (Exception ex) {
            log("Error saving customers: " + ex.getMessage());
        }
    }

    private void saveClerks() {
        try {
            FileManager.saveClerks(new ArrayList<>(clerks));
        } catch (Exception ex) {
            log("Error saving clerks: " + ex.getMessage());
        }
    }

    // =====================================================
    // Helpers
    // =====================================================

    private boolean isEmpty(String str) {
        return str == null || str.trim().isEmpty();
    }

    private void log(String message) {
        System.out.println("[UserController] " + message);
    }
}
