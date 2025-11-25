package model;

import java.util.regex.Pattern;

/**
 * Customer
 * Represents a customer in the SmartShip system.
 */
public class Customer extends User {

    private String customerId;       
    private String email;
    private String trn;
    private String phone;
    private String address;

    // Expanded profile fields
    private String addressLine1;
    private String addressLine2;
    private String city;
    private String state;
    private String country;
    private String postalCode;
    private String pickupLocation;

    private String status = "Active"; 

    // ---------------- Constructors ----------------

    public Customer() {
        super("", "", "customer");
    }

    // Main constructor
    public Customer(String customerId, String username, String password, String email,
                    String trn, String phone, String address) {
        super(username, password, "customer");
        this.customerId = safe(customerId);
        this.email = safe(email);
        this.trn = safe(trn);
        this.phone = safe(phone);
        this.address = safe(address);
        this.status = "Active";
    }

    // Legacy constructor 
    public Customer(String username, String password, String email,
                    String trn, String phone) {

        this(
            "C" + System.currentTimeMillis(), // auto-generate ID
            username,
            password,
            email,
            trn,
            phone,
            "" // blank address for now
        );
    }

    // ---------------- Getters & Setters ----------------

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = safe(customerId); }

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

    // ---------------- Status ----------------
    public String getStatus() { return status; }
    public void setStatus(String status) { 
        this.status = (status == null || status.isBlank()) ? "Active" : status; 
    }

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

    // ---------------- File Helpers ----------------

    public String toRecordString() {
        return String.join(",",
                safe(customerId),
                safe(getUsername()),
                safe(getPassword()),
                safe(email),
                safe(trn),
                safe(phone),
                safe(address),
                safe(status)
        );
    }

    public static Customer fromRecordString(String record) {
        String[] p = record.split(",");
        if (p.length < 3) return null;

        Customer c = new Customer();
        c.setCustomerId(p[0]);
        c.setUsername(p[1]);
        c.setPassword(p[2]);

        if (p.length > 3) c.setEmail(p[3]);
        if (p.length > 4) c.setTrn(p[4]);
        if (p.length > 5) c.setPhone(p[5]);
        if (p.length > 6) c.setAddress(p[6]);
        if (p.length > 7) c.setStatus(p[7]);
        else c.setStatus("Active");

        return c;
    }

    private String safe(String s) {
        return s == null ? "" : s.trim();
    }

    @Override
    public String toString() {
        return String.format(
                "Customer(id=%s, username=%s, email=%s, trn=%s, phone=%s, status=%s)",
                customerId, getUsername(), email, trn, phone, status
        );
    }
}
