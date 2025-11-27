package controller;

import model.Customer;
import storage.CustomerDAO;
import storage.FileManager;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * CustomerController
 *
 * Uses MySQL (CustomerDAO) as the main source to store information.
 * customers.txt is kept as a backup copy only.
 */
public class CustomerController {

    private final List<Customer> customers;
    private final CustomerDAO customerDAO;

    public CustomerController() {
        this.customers   = new ArrayList<>();
        this.customerDAO = new CustomerDAO();
        reloadCustomers();   // load from DB on startup + write backup file
    }

    // -------------------------------------------------
    // BASIC QUERIES
    // -------------------------------------------------

    public List<Customer> getAllCustomers() {
        // list is kept in sync via reloadCustomers()
        return new ArrayList<>(customers);
    }

    public Customer findByTrn(String trn) {
        if (trn == null || trn.isBlank()) return null;
        String t = trn.trim();
        for (Customer c : customers) {
            if (t.equalsIgnoreCase(c.getTrn())) {
                return c;
            }
        }
        return null;
    }

    public List<Customer> findByUsername(String username) {
        if (username == null || username.isBlank()) return Collections.emptyList();
        String u = username.trim();
        List<Customer> result = new ArrayList<>();
        for (Customer c : customers) {
            if (u.equalsIgnoreCase(c.getUsername())) {
                result.add(c);
            }
        }
        return result;
    }

    public boolean trnExists(String trn) {
        if (trn == null || trn.isBlank()) return false;
        String t = trn.trim();
        // check in-memory first, then DB in case we’re out of sync
        return customers.stream().anyMatch(c -> t.equalsIgnoreCase(c.getTrn()))
                || customerDAO.trnExists(t);
    }

    // -------------------------------------------------
    // CREATE
    // -------------------------------------------------

    public boolean addCustomer(Customer newCustomer) {
        if (newCustomer == null) return false;

        if (trnExists(newCustomer.getTrn())) {
            System.err.println("[CustomerController] TRN already exists: " + newCustomer.getTrn());
            return false;
        }

        if (!isValidCustomer(newCustomer)) {
            System.err.println("[CustomerController] Invalid customer data: " + newCustomer);
            return false;
        }

        // 1) write to DB
        boolean okDb = customerDAO.insert(newCustomer);
        if (!okDb) {
            System.err.println("[CustomerController] Failed to insert customer into DB.");
            return false;
        }

        // 2) keep cache + file in sync
        reloadCustomers();  // pulls from DB and rewrites customers.txt
        System.out.println("[CustomerController] Added new customer: " + newCustomer.getUsername());
        return true;
    }

    // -------------------------------------------------
    // UPDATE (name, email, phone, status, etc.)
    // -------------------------------------------------

    public boolean updateCustomer(Customer updated) {
        if (updated == null) return false;

        // defensive trim
        if (updated.getEmail()  != null) updated.setEmail(updated.getEmail().trim());
        if (updated.getPhone()  != null) updated.setPhone(updated.getPhone().trim());
        if (updated.getAddress()!= null) updated.setAddress(updated.getAddress().trim());

        // 1) write full record to DB
        boolean okDb = customerDAO.update(updated);
        if (!okDb) {
            System.err.println("[CustomerController] DB update failed for customer: "
                    + updated.getCustomerId());
            return false;
        }

        // 2) refresh in-memory list + backup file from DB
        reloadCustomers();
        System.out.println("[CustomerController] Customer updated in DB: " + updated.getUsername());
        return true;
    }

    // -------------------------------------------------
    // ADDRESS + PASSWORD HELPERS 
    // -------------------------------------------------

    // Address tab
    public boolean updateAddress(Customer customer, String newAddress) {
        if (customer == null) return false;
        customer.setAddress(newAddress == null ? "" : newAddress.trim());

        boolean okDb = customerDAO.updateAddress(customer);
        if (!okDb) return false;

        reloadCustomers();   // reload + rewrite customers.txt
        return true;
    }

    /** Security tab – change password. */
    public boolean changePassword(Customer customer, String currentPw, String newPw) {
        if (customer == null) return false;
        if (currentPw == null || !currentPw.equals(customer.getPassword())) return false;
        if (newPw == null || newPw.length() < 6) return false;

        customer.setPassword(newPw);

        boolean okDb = customerDAO.updatePassword(customer);
        if (!okDb) return false;

        reloadCustomers();
        return true;
    }

    // -------------------------------------------------
    // REMOVE
    // -------------------------------------------------

    public boolean removeCustomerById(String customerId) {
        if (customerId == null || customerId.isBlank()) return false;

        boolean okDb = customerDAO.deleteById(customerId.trim());
        if (!okDb) return false;

        reloadCustomers();
        return true;
    }

    public boolean removeCustomerByIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) return false;

        boolean okDb = customerDAO.deleteByUsernameOrTrn(identifier.trim());
        if (!okDb) return false;

        reloadCustomers();
        return true;
    }

    // -------------------------------------------------
    // RELOAD (DB -> memory -> file)
    // -------------------------------------------------

    /** Pulls everything from DB and rewrites customers.txt as backup. */
    public final void reloadCustomers() {
        customers.clear();
        customers.addAll(customerDAO.findAll());
        FileManager.saveCustomers(customers);
        System.out.println("[CustomerController] Reloaded " + customers.size()
                + " customer(s) from database.");
    }

    // -------------------------------------------------
    // Helpers
    // -------------------------------------------------

    private boolean isValidCustomer(Customer c) {
        return c.isValidEmail() && c.isValidTrn() && c.isValidPhone();
    }
}
