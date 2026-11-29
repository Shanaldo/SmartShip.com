package model;

import java.io.Serializable;

/**
 * User
 * ----
 * Base class for every account type (Customer, Clerk, Manager, Driver).
 *
 * The password field holds the stored value from the database: a PBKDF2
 * hash for new accounts (see util.PasswordUtil), or plain text for accounts
 * created before hashing was added. Use util.PasswordUtil.matches(...) to check it.
 */
public class User implements Serializable {
    private static final long serialVersionUID = 2L;

    private String username;
    private String password;
    private String role;

    public User(String username, String password, String role) {
        this.username = trim(username);
        this.password = trim(password);
        this.role = role;
    }

    public String getUsername() { return username; }
    public String getPassword() { return password; }
    public String getRole()     { return role; }

    public void setUsername(String username) { this.username = trim(username); }
    public void setPassword(String password) { this.password = trim(password); }
    public void setRole(String role)         { this.role = role; }

    private static String trim(String s) { return s == null ? "" : s.trim(); }

    @Override
    public String toString() {
        return String.format("User(username=%s, role=%s)", username, role);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof User user)) return false;
        return username.equalsIgnoreCase(user.username) && role.equalsIgnoreCase(user.role);
    }

    @Override
    public int hashCode() {
        return (username + role).toLowerCase().hashCode();
    }
}
