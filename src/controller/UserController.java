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
     * Loads all customers and initializes default staff accounts.
     */
    public UserController() {
        this.customers = new CopyOnWriteArrayList<>(FileManager.loadCustomers());
        this.clerks    = new CopyOnWriteArrayList<>();
        this.managers  = new CopyOnWriteArrayList<>();

        // === Default Clerk ===
        Clerk defaultClerk = new Clerk("C001", "admin", "admin123", "System Clerk");
        clerks.add(defaultClerk);

        // === Default Manager ===
        Manager defaultManager = new Manager("M001", "manager", "manager123", "System Manager");
        managers.add(defaultManager);

        log("Loaded " + customers.size() + " customer(s) from file.");
        log("Loaded " + clerks.size()    + " clerk(s) (default: " + defaultClerk.getUsername() + ")");
        log("Loaded " + managers.size()  + " manager(s) (default: " + defaultManager.getUsername() + ")");
    }

    /**
     * Handles login for Customer, Manager, and Clerk accounts.
     *
     * @param identifier Username / TRN / Staff ID
     * @param password   Plain-text password
     * @return Object (Customer, Manager, or Clerk) if valid, null if invalid
     */
    public synchronized Object login(String identifier, String password) {
        if (isEmpty(identifier) || isEmpty(password)) return null;
        String id = identifier.trim();
        String pwd = password.trim();

        // === Try Customer login ===
        for (Customer c : customers) {
            boolean matchesId =
                    c.getTrn().equalsIgnoreCase(id) ||
                    c.getUsername().equalsIgnoreCase(id);

            if (matchesId && c.getPassword().equals(pwd)) {
                log("Customer login success: " + c.getUsername());
                return c;
            }
        }

        // === Try Manager login ===
        for (Manager manager : managers) {
            boolean matchesId =
                    manager.getUsername().equalsIgnoreCase(id) ||
                    manager.getManagerId().equalsIgnoreCase(id);

            if (matchesId && manager.getPassword().equals(pwd)) {
                log("Manager login success: " + manager.getUsername());
                return manager;
            }
        }

        // === Try Clerk login ===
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

    /**
     * Adds a new customer if TRN is unique.
     */
    public synchronized boolean addCustomer(Customer customer) {
        if (customer == null || isEmpty(customer.getTrn())) return false;

        if (trnExists(customer.getTrn())) {
            log("TRN already exists: " + customer.getTrn());
            return false;
        }

        customers.add(customer);
        FileManager.appendCustomer(customer);
        log("Customer added: " + customer.getUsername());
        return true;
    }

    // === Utility Methods ===

    public boolean trnExists(String trn) {
        if (isEmpty(trn)) return false;
        return customers.stream()
                .anyMatch(c -> c.getTrn().equalsIgnoreCase(trn.trim()));
    }

    public List<Customer> getAllCustomers() {
        return new ArrayList<>(customers);
    }

    public List<Clerk> getAllClerks() {
        return new ArrayList<>(clerks);
    }

    public List<Manager> getAllManagers() {
        return new ArrayList<>(managers);
    }

    public synchronized void reloadCustomers() {
        customers.clear();
        customers.addAll(FileManager.loadCustomers());
        log("Reloaded " + customers.size() + " customer(s) from file.");
    }

    // === Helpers ===
    private boolean isEmpty(String str) {
        return str == null || str.trim().isEmpty();
    }

    private void log(String message) {
        System.out.println("[UserController] " + message);
    }
}
