package controller;

import java.util.*;
import model.Customer;
import storage.FileManager;

/**
 * CustomerController
 *
 * Manages customer records in the SmartShip system.
 * Handles adding, finding, updating, and reloading customers from storage.
 * TRN is used as the unique identifier for each account.
 */
public class CustomerController {

    private final List<Customer> customers;

    /** Loads all customers immediately when the controller is created. */
    public CustomerController() {
        this.customers = new ArrayList<>();
        reloadCustomers();
    }

    /** Returns a snapshot of all customers currently in storage. */
    public List<Customer> getAllCustomers() {
        reloadCustomers();
        return new ArrayList<>(customers);
    }

    /** Adds a new customer if their TRN is not already in use. */
    public boolean addCustomer(Customer newCustomer) {
        if (newCustomer == null) return false;

        if (trnExists(newCustomer.getTrn())) {
            System.err.println("Customer already exists with TRN: " + newCustomer.getTrn());
            return false;
        }

        if (!isValidCustomer(newCustomer)) {
            System.err.println("Invalid customer data: " + newCustomer);
            return false;
        }

        customers.add(newCustomer);
        FileManager.appendCustomer(newCustomer);
        System.out.println("Added new customer: " + newCustomer.getUsername() + " (" + newCustomer.getTrn() + ")");
        return true;
    }

    /** Finds a customer by TRN. */
    public Customer findByTrn(String trn) {
        if (trn == null || trn.isEmpty()) return null;
        return customers.stream()
                .filter(c -> c.getTrn().equalsIgnoreCase(trn.trim()))
                .findFirst()
                .orElse(null);
    }

    /** Finds all customers with a given username (usernames not unique). */
    public List<Customer> findByUsername(String username) {
        if (username == null || username.isEmpty()) return Collections.emptyList();
        List<Customer> result = new ArrayList<>();
        for (Customer c : customers) {
            if (c.getUsername().equalsIgnoreCase(username.trim())) {
                result.add(c);
            }
        }
        return result;
    }

    /** Checks if a TRN already exists in the system. */
    public boolean trnExists(String trn) {
        if (trn == null) return false;
        return customers.stream()
                .anyMatch(c -> c.getTrn().equalsIgnoreCase(trn.trim()));
    }

    /** Validates email, TRN, and phone format. */
    private boolean isValidCustomer(Customer c) {
        return c.isValidEmail() && c.isValidTrn() && c.isValidPhone();
    }

    /** Reloads the in-memory list of customers from the storage file. */
    public void reloadCustomers() {
        customers.clear();
        customers.addAll(FileManager.loadCustomers());
        System.out.println("Reloaded " + customers.size() + " customer(s) from file.");
    }

    // ---------------------------------------------------------------------
    //   Profile updates (address + password)
    // ---------------------------------------------------------------------

    /** Updates a customer's address and saves changes to file. */
    public boolean updateAddress(Customer customer, String newAddress) {
        if (customer == null) return false;
        customer.setAddress(newAddress == null ? "" : newAddress.trim());

        // persist changes
        List<Customer> all = FileManager.loadCustomers();
        for (Customer c : all) {
            if (c.getUsername().equalsIgnoreCase(customer.getUsername())) {
                c.setAddress(customer.getAddress());
                break;
            }
        }
        FileManager.saveCustomers(all);
        return true;
    }

    /**
     * Changes the customer's password after verifying the current one.
     *
     * @return true if updated successfully, false otherwise.
     */
    public boolean changePassword(Customer customer, String currentPw, String newPw) {
        if (customer == null) return false;
        if (currentPw == null || !currentPw.equals(customer.getPassword())) return false;
        if (newPw == null || newPw.length() < 6) return false;

        customer.setPassword(newPw);

        // persist changes
        List<Customer> all = FileManager.loadCustomers();
        for (Customer c : all) {
            if (c.getUsername().equalsIgnoreCase(customer.getUsername())) {
                c.setPassword(newPw);
                break;
            }
        }
        FileManager.saveCustomers(all);
        return true;
    }
}
