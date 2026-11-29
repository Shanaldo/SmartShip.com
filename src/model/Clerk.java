package model;

import java.io.Serializable;

/**
 * Clerk
 * -----
 * A SmartShip clerk: processes shipments, takes payments at the counter,
 * answers support tickets and looks after customer accounts.
 */
public class Clerk implements Serializable {

    private static final long serialVersionUID = 2L;

    public static final String DEFAULT_PASSWORD = "clerk123";

    private String clerkId;
    private String username;
    private String password;
    private String name;
    private String email;
    private String phoneNumber;
    private String status = "Active";

    public Clerk() {}

    public Clerk(String clerkId, String username, String password, String name) {
        this.clerkId = clerkId;
        this.username = username;
        this.password = password;
        this.name = name;
    }

    public String getClerkId() { return clerkId; }
    public void setClerkId(String clerkId) { this.clerkId = clerkId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhoneNumber() { return phoneNumber; }
    public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }

    public String getStatus() { return status; }
    public void setStatus(String status) {
        this.status = (status == null || status.isBlank()) ? "Active" : status;
    }

    public boolean isActive() { return "Active".equalsIgnoreCase(status); }

    @Override
    public String toString() {
        return name + " (" + clerkId + ")";
    }
}
