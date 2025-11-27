package controller;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

import model.Customer;
import model.Clerk;
import model.Manager;
import storage.FileManager;
import storage.CustomerDAO;
import storage.ClerkDAO;

/**
 * UserController
 *
 * Manages customer, clerk, and manager accounts and login operations.
 * Allows login using either TRN or username (and ID for staff).
 * Customers are DB-backed via CustomerDAO, with file as a backup.
 */
public class UserController {

    // === Thread-safe lists for UI usage ===
    private final List<Customer> customers;
    private final List<Clerk> clerks;
    private final List<Manager> managers;

    // DAOs (DB-backed)
    private final CustomerDAO customerDAO;
    private final ClerkDAO clerkDAO;

    /**
     * Loads all users from storage and initializes default staff.
     */
    public UserController() {
        // ---------- CUSTOMERS FROM DATABASE ----------
        this.customerDAO = new CustomerDAO();
        List<Customer> loadedCustomers;
        try {
            loadedCustomers = customerDAO.findAll();
        } catch (Exception ex) {
            loadedCustomers = new ArrayList<>();
        }
        this.customers = new CopyOnWriteArrayList<>(loadedCustomers);
        // keep file as backup copy
        FileManager.saveCustomers(loadedCustomers);

        // ---------- CLERKS FROM DATABASE ----------
        this.clerkDAO = new ClerkDAO();
        List<Clerk> loadedClerks;
        try {
            loadedClerks = clerkDAO.findAll();
        } catch (Exception ex) {
            loadedClerks = new ArrayList<>();
        }
        this.clerks = new CopyOnWriteArrayList<>(loadedClerks);

        // ---------- MANAGERS (still in-memory only) ----------
        this.managers = new CopyOnWriteArrayList<>();

        // === Ensure default Clerk (system bootstrap account) ===
        if (clerks.isEmpty()) {
            Clerk defaultClerk = new Clerk();
            defaultClerk.setClerkId("C001");
            defaultClerk.setUsername("admin");
            defaultClerk.setPassword("admin@123");
            defaultClerk.setName("System Clerk");
            defaultClerk.setStatus("Active");

            boolean okDb = clerkDAO.insert(defaultClerk);
            if (okDb) {
                clerks.add(defaultClerk);
                saveClerks(); 
                log("Created default system clerk (DB): " + defaultClerk.getUsername());
            } else {
                log("Failed to insert default clerk into DB.");
            }
        }

        // === Default Manager ===
        Manager defaultManager = new Manager("M001", "manager", "manager123", "System Manager");
        managers.add(defaultManager);

        log("Loaded " + customers.size() + " customer(s) from DB.");
        log("Loaded " + clerks.size()    + " clerk(s) from DB.");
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

        // === 0) Try CUSTOMER login directly from DATABASE ===
        Customer dbCustomer = customerDAO.findByLogin(id, pwd);
        if (dbCustomer != null) {
            log("Customer login success (DB): " + dbCustomer.getUsername());
            return dbCustomer;
        }

        // === 1) (Optional) fallback to in-memory/file customers ===
        for (Customer c : customers) {
            boolean matchesId =
                    c.getTrn().equalsIgnoreCase(id) ||
                    c.getUsername().equalsIgnoreCase(id);

            if (matchesId && c.getPassword().equals(pwd)) {
                log("Customer login success (MEMORY/FILE): " + c.getUsername());
                return c;
            }
        }

        // === 2) Try Manager login (username OR managerId) ===
        for (Manager manager : managers) {
            boolean matchesId =
                    manager.getUsername().equalsIgnoreCase(id) ||
                    manager.getManagerId().equalsIgnoreCase(id);

            if (matchesId && manager.getPassword().equals(pwd)) {
                log("Manager login success: " + manager.getUsername());
                return manager;
            }
        }

        // === 3) Try Clerk login (username OR clerkId) - from in-memory list (DB-backed) ===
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
    // CUSTOMERS (DB-BACKED)
    // =====================================================

    /**
     * Adds a new customer if TRN and username are unique.
     * Writes to DB first (via CustomerDAO), then memory + file backup.
     */
    public synchronized boolean addCustomer(Customer customer) {
        if (customer == null || isEmpty(customer.getTrn()) || isEmpty(customer.getUsername())) {
            return false;
        }

        // Check against in-memory list (which mirrors DB)
        if (trnExists(customer.getTrn())) {
            log("TRN already exists: " + customer.getTrn());
            return false;
        }

        // Default status if missing
        if (customer.getStatus() == null || customer.getStatus().trim().isEmpty()) {
            customer.setStatus("Active");
        }

        // 1) write to DB
        boolean okDb = customerDAO.insert(customer);
        if (!okDb) {
            log("Failed to insert customer into DB: " + customer.getUsername());
            return false;
        }

        // 2) memory + backup file
        customers.add(customer);
        saveCustomers();
        log("Customer added (DB): " + customer.getUsername());
        return true;
    }

    /**
     * Updates an existing customer (matched by customer_id in DB).
     * Writes to DB via CustomerDAO, then refreshes in-memory list + file backup.
     */
    public synchronized boolean updateCustomer(Customer updated) {
        if (updated == null) return false;
        if (updated.getCustomerId() == null || updated.getCustomerId().trim().isEmpty()) {
            // We need customer_id for the DB update to be reliable
            log("updateCustomer: missing customer_id for " + updated.getUsername());
            return false;
        }

        // 1) Update in DB (full row: username, email, phone, address, status, password, trn)
        boolean okDb = customerDAO.update(updated);
        if (!okDb) {
            log("updateCustomer: DB update failed for " + updated.getUsername());
            return false;
        }

        // 2) Update in-memory list
        boolean found = false;
        for (int i = 0; i < customers.size(); i++) {
            Customer c = customers.get(i);
            if (updated.getCustomerId().equalsIgnoreCase(c.getCustomerId())) {
                customers.set(i, updated);
                found = true;
                break;
            }
        }

        // If not found in memory (for some weird reason), we just reload from DB
        if (!found) {
            reloadCustomers();
        } else {
            // 3) Save backup file
            saveCustomers();
        }

        log("Customer updated (DB + memory + file): " + updated.getUsername());
        return true;
    }

    /**
     * Removes a customer by TRN – LEGACY.
     */
    public synchronized boolean removeCustomer(String identifier) {
        if (isEmpty(identifier)) return false;
        String id = identifier.trim();

        boolean removed = customers.removeIf(c ->
                c.getTrn().equalsIgnoreCase(id)
        );

        if (removed) {
            saveCustomers();
            log("Customer removed (memory/file only): " + identifier);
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

    /**
     * Reload customers from DB and refresh file backup.
     */
    public synchronized void reloadCustomers() {
        customers.clear();
        customers.addAll(customerDAO.findAll());
        saveCustomers();
        log("Reloaded " + customers.size() + " customer(s) from DB.");
    }

    // =====================================================
    // CLERKS (DB-backed via ClerkDAO + file backup)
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

        // 1) Insert into DB
        if (!clerkDAO.insert(clerk)) {
            log("DB insert failed for clerk: " + clerk.getUsername());
            return false;
        }

        // 2) Keep in-memory + file backup in sync
        clerks.add(clerk);
        saveClerks();

        log("Clerk added (DB): " + clerk.getUsername() + " (" + clerk.getClerkId() + ")");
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

                // First update DB
                if (!clerkDAO.update(updated)) {
                    log("DB update failed for clerk: " + updated.getUsername());
                    return false;
                }

                // Then in-memory
                clerks.set(i, updated);
                found = true;
                break;
            }
        }

        if (found) {
            saveClerks();
            log("Clerk updated (DB): " + updated.getUsername());
        }
        return found;
    }

    /**
     * Removes a clerk by ID or username.
     */
    public synchronized boolean removeClerk(String identifier) {
        if (isEmpty(identifier)) return false;
        String id = identifier.trim();

        // 1) Find the clerk in memory by id OR username
        Clerk target = null;
        for (Clerk c : clerks) {
            if ((c.getClerkId() != null && id.equalsIgnoreCase(c.getClerkId())) ||
                (c.getUsername() != null && id.equalsIgnoreCase(c.getUsername()))) {
                target = c;
                break;
            }
        }

        if (target == null) {
            log("Clerk not found: " + identifier);
            return false;
        }

        // 2) Delete from DB using clerkId
        if (!clerkDAO.delete(target.getClerkId())) {
            log("DB delete failed for clerk: " + target.getClerkId());
            return false;
        }

        // 3) Remove from in-memory list and update backup file
        clerks.remove(target);
        saveClerks();
        log("Clerk removed (DB): " + identifier);
        return true;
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
