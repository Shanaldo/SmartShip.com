package model;

/**
 * AuthorizedPickup
 * ----------------
 * A person the customer allows to collect packages on their behalf.
 * The clerk checks this list at the counter.
 */
public class AuthorizedPickup {

    private int pickupId;
    private String customerId;
    private String fullName;
    private String phone;
    private String relationship;

    public AuthorizedPickup() {}

    public AuthorizedPickup(String customerId, String fullName, String phone, String relationship) {
        this.customerId = customerId;
        this.fullName = fullName;
        this.phone = phone;
        this.relationship = relationship;
    }

    public int getPickupId() { return pickupId; }
    public void setPickupId(int pickupId) { this.pickupId = pickupId; }

    public String getCustomerId() { return customerId; }
    public void setCustomerId(String customerId) { this.customerId = customerId; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getRelationship() { return relationship; }
    public void setRelationship(String relationship) { this.relationship = relationship; }
}
