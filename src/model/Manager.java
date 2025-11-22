package model;

/**
 * Manager
 * -------
 * Simple role class for SmartShip managers.
 *
 * - Extends User
 * - Has its own managerId and display name
 * - Optional email and phone for later use
 */
public class Manager extends User {

    private String managerId;
    private String name;
    private String email;
    private String phone;

    /**
     * Main constructor used in your UserController:
     * new Manager("M001", "manager", "manager123", "System Manager")
     */
    public Manager(String managerId, String username, String password, String name) {
        this(managerId, username, password, name, "", "");
    }

    /**
     * Extended constructor with email + phone (if you need later).
     */
    public Manager(String managerId,
                   String username,
                   String password,
                   String name,
                   String email,
                   String phone) {
        super(username, password, "manager");
        this.managerId = managerId != null ? managerId.trim() : "";
        this.name      = name != null ? name.trim() : "";
        this.email     = email != null ? email.trim() : "";
        this.phone     = phone != null ? phone.trim() : "";
    }

    // --- Getters & setters ---

    public String getManagerId() {
        return managerId;
    }

    public void setManagerId(String managerId) {
        this.managerId = managerId != null ? managerId.trim() : "";
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name != null ? name.trim() : "";
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email != null ? email.trim() : "";
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone != null ? phone.trim() : "";
    }

    @Override
    public String toString() {
        return "Manager{" +
                "managerId='" + managerId + '\'' +
                ", username='" + getUsername() + '\'' +
                ", name='" + name + '\'' +
                '}';
    }
}
