package model;

import java.util.regex.Pattern;

/**
 * Customer
 *
 * Represents a customer in the SmartShip system.
 * Extends the base User class and adds contact and identity info.
 * Uses plain-text passwords for simplicity.
 *
 * Fields saved to file (in this order):
 *  username, password, email, trn, phone, address
 */
public class Customer extends User {

    private String email;
    private String trn;
    private String phone;

    // --- Basic address field for compatibility with FileManager ---
    private String address;

    // --- Expanded address structure for Profile screen ---
    private String addressLine1;
    private String addressLine2;
    private String city;
    private String state;
    private String country;
    private String postalCode;
    private String pickupLocation;

    /**
     * Legacy constructor (no address).
     */
    public Customer(String username, String password, String email, String trn, String phone) {
        this(username, password, email, trn, phone, "");
    }

    /**
     * New constructor including address.
     */
    public Customer(String username, String password, String email, String trn, String phone, String address) {
        super(username, password, "customer");
        this.email = safe(email);
        this.trn = safe(trn);
        this.phone = safe(phone);
        this.address = safe(address);
    }

    // ---------------- Getters & Setters ----------------

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = safe(email); }

    public String getTrn() { return trn; }
    public void setTrn(String trn) { this.trn = safe(trn); }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = safe(phone); }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = safe(address); }

    public String getAddressLine1() { return addressLine1; }
    public void setAddressLine1(String addressLine1) { this.addressLine1 = safe(addressLine1); }

    public String getAddressLine2() { return addressLine2; }
    public void setAddressLine2(String addressLine2) { this.addressLine2 = safe(addressLine2); }

    public String getCity() { return city; }
    public void setCity(String city) { this.city = safe(city); }

    public String getState() { return state; }
    public void setState(String state) { this.state = safe(state); }

    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = safe(country); }

    public String getPostalCode() { return postalCode; }
    public void setPostalCode(String postalCode) { this.postalCode = safe(postalCode); }

    public String getPickupLocation() { return pickupLocation; }
    public void setPickupLocation(String pickupLocation) { this.pickupLocation = safe(pickupLocation); }

    // ---------------- Validation ----------------

    public boolean isValidEmail() {
        String regex = "^[A-Za-z0-9._%+-]+@(gmail|yahoo|outlook|hotmail|icloud)\\.[A-Za-z]{2,6}$";
        return email != null && Pattern.matches(regex, email);
    }

    public boolean isValidTrn() {
        return trn != null && trn.matches("\\d{9}");
    }

    public boolean isValidPhone() {
        return phone != null && phone.matches("^(\\d{10}|\\d{3}-\\d{3}-\\d{4})$");
    }

    private String safe(String s) { return s == null ? "" : s.trim(); }

    @Override
    public String toString() {
        return String.format(
                "Customer(username=%s, email=%s, trn=%s, phone=%s, address=%s)",
                getUsername(), email, trn, phone, address
        );
    }
}
