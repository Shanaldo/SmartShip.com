package model;

/**
 * Customer
 * --------
 * A SmartShip customer. The username is the customer's full name
 * ("John Brown"); they can log in with it or with their TRN.
 *
 * The address is stored in one column as
 *   "line1 | line2 | parish/city | state | postal code | country"
 * and {@link #getAddressLines()} / {@link #getAddressDisplay()} decode it.
 */
public class Customer extends User {
    private static final long serialVersionUID = 2L;

    public static final String STATUS_ACTIVE    = "Active";
    public static final String STATUS_SUSPENDED = "Suspended";

    private String customerId;
    private String email;
    private String trn;
    private String phone;
    private String address;
    private String pickupLocation;
    private double creditBalance;
    private String status = STATUS_ACTIVE;

    public Customer() {
        super("", "", "customer");
    }

    /** New sign-up: an ID is generated from the clock. */
    public Customer(String username, String password, String email, String trn, String phone) {
        super(username, password, "customer");
        this.customerId = "C" + System.currentTimeMillis();
        this.email = safe(email);
        this.trn = safe(trn);
        this.phone = safe(phone);
        this.address = "";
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

    public String getPickupLocation() { return pickupLocation; }
    public void setPickupLocation(String pickupLocation) { this.pickupLocation = safe(pickupLocation); }

    public double getCreditBalance() { return creditBalance; }
    public void setCreditBalance(double creditBalance) { this.creditBalance = creditBalance; }

    public String getStatus() { return status; }
    public void setStatus(String status) {
        this.status = (status == null || status.isBlank()) ? STATUS_ACTIVE : status.trim();
    }

    /** Short, friendly account number shown in the app, e.g. "SSJ-50712". */
    public String getAccountNumber() {
        String digits = customerId == null ? "" : customerId.replaceAll("\\D", "");
        if (digits.isEmpty()) return "SSJ-" + Math.abs(trn == null ? 0 : trn.hashCode() % 100000);
        return "SSJ-" + digits.substring(Math.max(0, digits.length() - 5));
    }

    public boolean isActive() { return !STATUS_SUSPENDED.equalsIgnoreCase(status); }

    public boolean hasAddress() { return address != null && !address.replace("|", "").isBlank(); }

    // ---------------- Address helpers ----------------

    /** Six parts: line1, line2, city, state, postal code, country (missing parts are ""). */
    public String[] getAddressLines() {
        String[] out = new String[6];
        String[] parts = safe(address).split("\\|", -1);
        for (int i = 0; i < 6; i++) out[i] = i < parts.length ? parts[i].trim() : "";
        return out;
    }

    public static String encodeAddress(String line1, String line2, String city,
                                       String state, String postal, String country) {
        return String.join(" | ", safe(line1), safe(line2), safe(city), safe(state), safe(postal), safe(country));
    }

    /** "12 Hope Rd, Kingston, Jamaica" – blank parts are skipped. */
    public String getAddressDisplay() {
        StringBuilder sb = new StringBuilder();
        for (String p : getAddressLines()) {
            if (p.isEmpty()) continue;
            if (sb.length() > 0) sb.append(", ");
            sb.append(p);
        }
        return sb.toString();
    }

    private static String safe(String s) {
        return s == null ? "" : s.trim();
    }

    @Override
    public String toString() {
        return getUsername() + " (TRN " + trn + ")";
    }
}
