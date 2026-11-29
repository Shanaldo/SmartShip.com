package controller;

import model.*;
import storage.*;
import util.PasswordUtil;
import util.Validators;

import java.util.List;

/**
 * UserController
 * --------------
 * Login for every role, plus managing clerk and manager accounts.
 * (Customer accounts live in CustomerController; drivers in DriverController.)
 *
 * Methods that change data return null on success, or an error message the
 * screen can show to the user.
 */
public class UserController {

    /** Outcome of a login attempt: the user object, or a message explaining why it failed. */
    public record LoginResult(Object user, String message) {
        public boolean ok() { return user != null; }
    }

    private final CustomerDAO customerDAO = new CustomerDAO();
    private final ClerkDAO clerkDAO = new ClerkDAO();
    private final ManagerDAO managerDAO = new ManagerDAO();
    private final DriverDAO driverDAO = new DriverDAO();

    // =====================================================================
    // LOGIN
    // =====================================================================

    /**
     * Checks the identifier against customers (TRN or name), clerks (username or ID),
     * managers (username or ID) and drivers (licence number), in that order.
     *
     * If the account still has an old plain-text password, it is replaced with
     * a hash right after a successful login.
     */
    public synchronized LoginResult login(String identifier, String password) {
        if (Validators.isBlank(identifier) || password == null || password.isEmpty()) {
            return new LoginResult(null, "Please enter your username / TRN and password.");
        }
        String id = identifier.trim();

        Customer c = customerDAO.findByLoginIdentifier(id).stream()
                .filter(x -> PasswordUtil.matches(password, x.getPassword()))
                .findFirst().orElse(null);
        if (c != null) {
            if (!c.isActive()) {
                return new LoginResult(null, "This account is suspended. Please contact a SmartShip branch.");
            }
            if (!PasswordUtil.isHashed(c.getPassword())) {
                String h = PasswordUtil.hash(password);
                if (customerDAO.updatePassword(c.getCustomerId(), h)) c.setPassword(h);
            }
            return new LoginResult(c, null);
        }

        Clerk cl = clerkDAO.findByLoginIdentifier(id);
        if (cl != null && PasswordUtil.matches(password, cl.getPassword())) {
            if (!cl.isActive()) return new LoginResult(null, "This clerk account is inactive.");
            if (!PasswordUtil.isHashed(cl.getPassword())) {
                String h = PasswordUtil.hash(password);
                if (clerkDAO.updatePassword(cl.getClerkId(), h)) cl.setPassword(h);
            }
            return new LoginResult(cl, null);
        }

        Manager m = managerDAO.findByLoginIdentifier(id);
        if (m != null && PasswordUtil.matches(password, m.getPassword())) {
            if (!PasswordUtil.isHashed(m.getPassword())) {
                String h = PasswordUtil.hash(password);
                if (managerDAO.updatePassword(m.getManagerId(), h)) m.setPassword(h);
            }
            return new LoginResult(m, null);
        }

        Driver d = driverDAO.findByLoginIdentifier(id.toUpperCase());
        if (d != null && PasswordUtil.matches(password, d.getPassword())) {
            if (!PasswordUtil.isHashed(d.getPassword())) {
                String h = PasswordUtil.hash(password);
                if (driverDAO.updatePassword(d.getLicenseNumber(), h)) d.setPassword(h);
            }
            return new LoginResult(d, null);
        }

        String dbError = Database.testConnection();
        if (dbError != null) {
            return new LoginResult(null, "Cannot reach the database. Is MySQL running?");
        }
        return new LoginResult(null, "Incorrect username / TRN or password.");
    }

    /** True if the user still has the default password the system gave them. */
    public boolean usesDefaultPassword(Object user) {
        if (user instanceof Clerk c)   return PasswordUtil.matches(Clerk.DEFAULT_PASSWORD, c.getPassword());
        if (user instanceof Driver d)  return PasswordUtil.matches(Driver.DEFAULT_PASSWORD, d.getPassword());
        if (user instanceof Manager m) return PasswordUtil.matches(Manager.DEFAULT_PASSWORD, m.getPassword());
        return false;
    }

    // =====================================================================
    // CLERKS
    // =====================================================================

    public List<Clerk> getAllClerks() {
        return clerkDAO.findAll();
    }

    /** Creates a clerk with the default password "clerk123" (they must change it at first login). */
    public synchronized String addClerk(Clerk clerk) {
        String err = validateClerk(clerk);
        if (err != null) return err;
        if (Validators.isBlank(clerk.getUsername())) return "Username is required.";
        if (clerkDAO.usernameExists(clerk.getUsername())) return "A clerk with that username already exists.";

        clerk.setClerkId(clerkDAO.nextId());
        clerk.setPassword(PasswordUtil.hash(Clerk.DEFAULT_PASSWORD));
        clerk.setStatus("Active");
        if (!clerkDAO.insert(clerk)) return "Could not save the clerk: " + Database.getLastError();
        backupClerks();
        return null;
    }

    /** Saves name / email / phone / status. The password is not touched. */
    public synchronized String updateClerk(Clerk clerk) {
        String err = validateClerk(clerk);
        if (err != null) return err;
        if (!clerkDAO.updateDetails(clerk)) return "Could not update the clerk: " + Database.getLastError();
        backupClerks();
        return null;
    }

    public synchronized String removeClerk(Clerk clerk, Clerk currentUser) {
        if (currentUser != null && currentUser.getClerkId().equals(clerk.getClerkId())) {
            return "You cannot remove your own account.";
        }
        if (getAllClerks().size() <= 1) return "There must be at least one clerk account.";
        if (!clerkDAO.delete(clerk.getClerkId())) return "Could not remove the clerk.";
        backupClerks();
        return null;
    }

    /** Sets the clerk's password back to the default (they will be asked to change it). */
    public String resetClerkPassword(Clerk clerk) {
        return clerkDAO.updatePassword(clerk.getClerkId(), PasswordUtil.hash(Clerk.DEFAULT_PASSWORD))
                ? null : "Could not reset the password.";
    }

    public String changeClerkPassword(Clerk clerk, String current, String newPassword) {
        if (!PasswordUtil.matches(current, clerk.getPassword())) return "Your current password is incorrect.";
        if (!Validators.isStrongPassword(newPassword)) return Validators.PASSWORD_RULES;
        String h = PasswordUtil.hash(newPassword);
        if (!clerkDAO.updatePassword(clerk.getClerkId(), h)) return "Could not save the new password.";
        clerk.setPassword(h);
        return null;
    }

    private String validateClerk(Clerk c) {
        if (!Validators.isFullName(c.getName()))
            return "Name must have a first and last name, each starting with a capital letter (e.g. Mary Brown).";
        if (!Validators.isPhone(c.getPhoneNumber()))
            return "Phone must be 10 digits or in the format 876-555-1234.";
        if (!Validators.isBlank(c.getEmail()) && !Validators.isEmail(c.getEmail()))
            return "Please enter a valid email address.";
        c.setPhoneNumber(Validators.normalizePhone(c.getPhoneNumber()));
        return null;
    }

    private void backupClerks() {
        FileManager.saveClerks(clerkDAO.findAll());
    }

    // =====================================================================
    // MANAGERS
    // =====================================================================

    public String changeManagerPassword(Manager manager, String current, String newPassword) {
        if (!PasswordUtil.matches(current, manager.getPassword())) return "Your current password is incorrect.";
        if (!Validators.isStrongPassword(newPassword)) return Validators.PASSWORD_RULES;
        String h = PasswordUtil.hash(newPassword);
        if (!managerDAO.updatePassword(manager.getManagerId(), h)) return "Could not save the new password.";
        manager.setPassword(h);
        return null;
    }
}
