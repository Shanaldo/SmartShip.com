package controller;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;
import model.Customer;
import model.Clerk;
import storage.FileManager;

/**
 * UserController
 *
 * Manages customer and clerk accounts and login operations.
 * Allows login using either TRN or username.
 * Works entirely with plain-text passwords (for simplicity).
 */
public class UserController {

    // === Thread-safe lists for UI usage ===
    private final List<Customer> customers;
    private final List<Clerk> clerks;

    /**
     * Loads all customers and initializes at least one default clerk.
     */
    public UserController() {
        this.customers = new CopyOnWriteArrayList<>(FileManager.loadCustomers());
        this.clerks = new CopyOnWriteArrayList<>();

        // Add a default Clerk (you can add more later if needed)
        Clerk defaultClerk = new Clerk("C001", "admin", "admin123", "System Clerk");
        clerks.add(defaultClerk);

        log("Loaded " + customers.size() + " customer(s) from file.");
        log("Loaded " + clerks.size() + " clerk(s) (default: " + defaultClerk.getUsername() + ")");
    }

    /**
     * Handles login for both Customer and Clerk accounts.
     *
     * @param identifier Username or TRN
     * @param password   Plain-text password
     * @return Object (Customer or Clerk) if valid, null if invalid
     */
    public synchronized Object login(String identifier, String password) {
        if (isEmpty(identifier) || isEmpty(password)) return null;

        // === Try Customer login ===
        for (Customer c : customers) {
            boolean matchesId =
                    c.getTrn().equalsIgnoreCase(identifier.trim()) ||
                    c.getUsername().equalsIgnoreCase(identifier.trim());

            if (matchesId && c.getPassword().equals(password.trim())) {
                log("Customer login success: " + c.getUsername());
                return c;
            }
        }

        // === Try Clerk login ===
        for (Clerk clerk : clerks) {
            boolean matchesId =
                    clerk.getUsername().equalsIgnoreCase(identifier.trim()) ||
                    clerk.getClerkId().equalsIgnoreCase(identifier.trim());

            if (matchesId && clerk.getPassword().equals(password.trim())) {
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