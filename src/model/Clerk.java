package model;

import java.io.Serializable;

/**
 * Clerk
 * Represents a SmartShip clerk responsible for managing shipments and payments.
 */
public class Clerk implements Serializable {

    private static final long serialVersionUID = 1L;

    private String clerkId;
    private String username;
    private String password;
    private String name;
    private String email;
    private String phoneNumber;
    private String status;

    // === Constructors ===

    public Clerk(String clerkId, String username, String password, String name) {
        this.clerkId = clerkId;
        this.username = username;
        this.password = password;
        this.name = name;
        this.status = "Active";
    }

    public Clerk(String clerkId, String username, String password,
                 String name, String email, String phoneNumber) {
        this.clerkId = clerkId;
        this.username = username;
        this.password = password;
        this.name = name;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.status = "Active";
    }

    public Clerk(String clerkId, String username, String password,
                 String name, String email, String phoneNumber, String status) {
        this.clerkId = clerkId;
        this.username = username;
        this.password = password;
        this.name = name;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.status = status;
    }

    public Clerk() {}

    // === Getters and Setters ===

    public String getClerkId() {
        return clerkId;
    }

    public void setClerkId(String clerkId) {
        this.clerkId = clerkId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    // Extra helpers for UI consistency
    public String getFullName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public void setPhoneNumber(String phoneNumber) {
        this.phoneNumber = phoneNumber;
    }

    
    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    // === File I/O Helper Methods ===

    public String toRecordString() {
        return String.join(",",
                safe(clerkId),
                safe(username),
                safe(password),
                safe(name),
                safe(email),
                safe(phoneNumber),
                safe(status)
        );
    }

    public static Clerk fromRecordString(String record) {
        String[] parts = record.split(",");
        if (parts.length < 3) return null;

        Clerk clerk = new Clerk();
        clerk.setClerkId(parts[0]);
        clerk.setUsername(parts[1]);
        clerk.setPassword(parts[2]);

        if (parts.length > 3) clerk.setName(parts[3]);
        if (parts.length > 4) clerk.setEmail(parts[4]);
        if (parts.length > 5) clerk.setPhoneNumber(parts[5]);
        if (parts.length > 6) clerk.setStatus(parts[6]);
        else clerk.setStatus("Active");

        return clerk;
    }

    // === Utility ===
    private static String safe(String s) {
        return (s == null) ? "" : s;
    }

    @Override
    public String toString() {
        return "Clerk{" +
                "clerkId='" + clerkId + '\'' +
                ", username='" + username + '\'' +
                ", name='" + name + '\'' +
                ", email='" + email + '\'' +
                ", phoneNumber='" + phoneNumber + '\'' +
                ", status='" + status + '\'' +
                '}';
    }
}
