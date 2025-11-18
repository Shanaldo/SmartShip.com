package model;

import java.util.regex.Pattern;

/**
 * Customer
 *
 * Represents a customer in the SmartShip system.
 * Extends the base User class and adds contact and identity info.
 * Uses plain-text passwords for simplicity.
 */
public class Customer extends User {

    private String email;
    private String trn;
    private String phone;

    /**
     * Creates a new customer (used for both signup and file loading).
     * Passwords are stored as plain text — no hashing or encryption.
     */
    public Customer(String username, String password, String email, String trn, String phone) {
        super(username, password, "customer");
        this.email = email.trim();
        this.trn = trn.trim();
        this.phone = phone.trim();
    }

    // --- Getters & Setters ---
    public String getEmail() { return email; }
    public void setEmail(String email) {
        this.email = (email != null) ? email.trim() : "";
    }

    public String getTrn() { return trn; }
    public void setTrn(String trn) {
        this.trn = (trn != null) ? trn.trim() : "";
    }

    public String getPhone() { return phone; }
    public void setPhone(String phone) {
        this.phone = (phone != null) ? phone.trim() : "";
    }

    // --- Validation Methods ---

    /** Validates email structure and checks for supported domains. */
    public boolean isValidEmail() {
        String regex = "^[A-Za-z0-9._%+-]+@(gmail|yahoo|outlook|hotmail|icloud)\\.[A-Za-z]{2,6}$";
        return email != null && Pattern.matches(regex, email);
    }

    /** Ensures TRN contains exactly 9 numeric digits. */
    public boolean isValidTrn() {
        return trn != null && trn.matches("\\d{9}");
    }

    /** Validates Jamaican phone format (10 digits or 876-555-1234). */
    public boolean isValidPhone() {
        return phone != null && phone.matches("^(\\d{10}|\\d{3}-\\d{3}-\\d{4})$");
    }

    @Override
    public String toString() {
        return String.format(
                "Customer(username=%s, email=%s, trn=%s, phone=%s)",
                getUsername(), email, trn, phone
        );
    }
}
