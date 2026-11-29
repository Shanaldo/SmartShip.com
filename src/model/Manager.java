package model;

/**
 * Manager
 * -------
 * A SmartShip manager. Managers are now stored in the database (table
 * "managers"), so a manager's password change is kept between runs.
 */
public class Manager extends User {
    private static final long serialVersionUID = 2L;

    public static final String DEFAULT_PASSWORD = "manager123";

    private String managerId;
    private String name;
    private String email;
    private String phone;

    public Manager() {
        super("", "", "manager");
    }

    public Manager(String managerId, String username, String password, String name) {
        super(username, password, "manager");
        this.managerId = managerId;
        this.name = name;
    }

    public String getManagerId() { return managerId; }
    public void setManagerId(String managerId) { this.managerId = managerId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    @Override
    public String toString() {
        return name + " (" + managerId + ")";
    }
}
