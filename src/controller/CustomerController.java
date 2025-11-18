package controller;

import java.util.*;
import model.Customer;
import storage.FileManager;

/**
 * CustomerController
 *
 * Manages customer records in the SmartShip system.
 * Handles adding, finding, and reloading customers from storage.
 * TRN is used as the unique identifier for each account.
 */
public class CustomerController {

    private final List<Customer> customers;

    /**
     * Loads all customers immediately when the controller is created.
     */
    public CustomerController() {
        this.customers = new ArrayList<>();
        reloadCustomers();
    }

    /**
     * Returns a snapshot of all customers currently in storage.
     * Reloads the file before returning to ensure the data is up to date.
     */
    public List<Customer> getAllCustomers() {
        reloadCustomers();
        return new ArrayList<>(customers);
    }

    /**
     * Adds a new customer if their TRN is not already in use.
     *
     * @param newCustomer The customer to add
     * @return true if successfully added, false if invalid or duplicate
     */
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

    /**
     * Searches for a single customer by TRN.
     *
     * @param trn The TRN to look up
     * @return Customer if found, null otherwise
     */
    public Customer findByTrn(String trn) {
        if (trn == null || trn.isEmpty()) return null;
        return customers.stream()
                .filter(c -> c.getTrn().equals(trn.trim()))
                .findFirst()
                .orElse(null);
    }

    /**
     * Searches for all customers with a given username.
     * (Usernames are not unique, so this can return multiple matches.)
     */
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

    /**
     * Checks if a TRN already exists in the system.
     */
    public boolean trnExists(String trn) {
        return customers.stream()
                .anyMatch(c -> c.getTrn().equals(trn.trim()));
    }

    /**
     * Verifies that a customer has valid email, TRN, and phone format.
     */
    private boolean isValidCustomer(Customer c) {
        return c.isValidEmail() && c.isValidTrn() && c.isValidPhone();
    }

    /**
     * Reloads the in-memory list of customers from the storage file.
     * Useful when a new user signs up or external changes are made.
     */
    public void reloadCustomers() {
        customers.clear();
        customers.addAll(FileManager.loadCustomers());
        System.out.println("Reloaded " + customers.size() + " customer(s) from file.");
    }
}