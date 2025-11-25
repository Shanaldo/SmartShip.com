package model;

/**
 * Basic user model shared by all system users (e.g. Customer, Clerk).
 * Uses plain-text passwords for simplicity.
 */
public class User {

    private String username;
    private String password;  // plain text
    private String role;

    // --- Constructor ---
    public User(String username, String password, String role) {
        this.username = username.trim();
        this.password = password.trim();
        this.role = role;
    }

    // --- Getters ---
    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getRole() { return role; }

    // --- Setters ---
    public void setUsername(String username) { this.username = username.trim(); }
    public void setPassword(String password) { this.password = password.trim(); }
    public void setRole(String role) { this.role = role; }

    /** Compares entered password with stored one (plain text). */
    public boolean checkPassword(String inputPassword) {
        return password.equals(inputPassword.trim());
    }

    @Override
    public String toString() {
        return String.format("User(username=%s, role=%s)", username, role);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User)) return false;
        User user = (User) o;
        return username.equalsIgnoreCase(user.username)
                && role.equalsIgnoreCase(user.role);
    }

    @Override
    public int hashCode() {
        return (username + role).toLowerCase().hashCode();
    }
}
