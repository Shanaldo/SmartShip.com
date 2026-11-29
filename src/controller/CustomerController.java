package controller;

import model.*;
import storage.*;
import util.Format;
import util.PasswordUtil;
import util.Validators;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.util.List;

/**
 * CustomerController
 * ------------------
 * Everything about customer accounts: sign-up, profile, address, password,
 * account status, store credit, authorized pickup people and pre-alerts.
 *
 * MySQL is the only source of data; customers.csv is rewritten as a backup
 * after each change. Methods that change data return null on success or an
 * error message.
 */
public class CustomerController {

    public static final String[] PICKUP_LOCATIONS = {
            "Kingston", "Portmore", "Spanish Town", "May Pen", "Mandeville", "Montego Bay",
            "Negril", "Ocho Rios", "Savanna-la-Mar", "Falmouth", "St. Ann's Bay", "Port Antonio"
    };

    private final CustomerDAO customerDAO = new CustomerDAO();
    private final CreditDAO creditDAO = new CreditDAO();
    private final AuthorizedPickupDAO pickupDAO = new AuthorizedPickupDAO();
    private final PreAlertDAO preAlertDAO = new PreAlertDAO();

    // =====================================================================
    // Accounts
    // =====================================================================

    public List<Customer> getAllCustomers() {
        return customerDAO.findAll();
    }

    /** Fresh copy from the database (e.g. to show the latest credit balance). */
    public Customer refresh(Customer c) {
        Customer fresh = customerDAO.findById(c.getCustomerId());
        return fresh == null ? c : fresh;
    }

    /** Sign-up. Validates everything, hashes the password and saves the new customer. */
    public synchronized String register(String fullName, String trn, String phone, String email,
                                        String password, String confirmPassword) {
        if (Validators.isBlank(fullName) || Validators.isBlank(trn) || Validators.isBlank(phone)
                || Validators.isBlank(email) || Validators.isBlank(password)) {
            return "All fields are required.";
        }
        if (!Validators.isFullName(fullName)) return "Enter your first and last name, both capitalised (e.g. John Brown).";
        if (!Validators.isTrn(trn)) return "TRN must be exactly 9 digits.";
        if (!Validators.isPhone(phone)) return "Phone must be 10 digits or in the format 876-555-1234.";
        if (!Validators.isCustomerEmail(email)) return "Use a Gmail, Yahoo, Outlook, Hotmail or iCloud email address.";
        if (!password.equals(confirmPassword)) return "Passwords do not match.";
        if (!Validators.isStrongPassword(password)) return Validators.PASSWORD_RULES;
        if (customerDAO.trnExists(trn.trim())) return "An account already exists with this TRN.";

        Customer c = new Customer(fullName.trim(), PasswordUtil.hash(password), email.trim(), trn.trim(),
                Validators.normalizePhone(phone));
        if (!customerDAO.insert(c)) return "Sign-up failed: " + Database.getLastError();
        backup();
        return null;
    }

    /** Saves name, phone, email and pickup location after validating them. */
    public String updateProfile(Customer c, String fullName, String phone, String email, String pickupLocation) {
        if (!Validators.isFullName(fullName)) return "Enter a first and last name, both capitalised (e.g. John Brown).";
        if (!Validators.isPhone(phone)) return "Phone must be 10 digits or in the format 876-555-1234.";
        if (!Validators.isCustomerEmail(email)) return "Use a Gmail, Yahoo, Outlook, Hotmail or iCloud email address.";

        Customer copy = refresh(c);
        copy.setUsername(fullName.trim());
        copy.setPhone(Validators.normalizePhone(phone));
        copy.setEmail(email.trim());
        copy.setPickupLocation(pickupLocation);
        if (!customerDAO.updateProfile(copy)) return "Could not save your profile: " + Database.getLastError();

        c.setUsername(copy.getUsername());
        c.setPhone(copy.getPhone());
        c.setEmail(copy.getEmail());
        c.setPickupLocation(copy.getPickupLocation());
        backup();
        return null;
    }

    public String updateAddress(Customer c, String line1, String line2, String city,
                                String state, String postal, String country) {
        if (Validators.isBlank(line1) || Validators.isBlank(city) || Validators.isBlank(country)) {
            return "Address line 1, parish/city and country are required.";
        }
        if (!country.trim().equalsIgnoreCase("Jamaica") && Validators.isBlank(state)) {
            return "State / province is required for addresses outside Jamaica.";
        }
        Customer copy = refresh(c);
        copy.setAddress(Customer.encodeAddress(line1, line2, city, state, postal, country));
        if (!customerDAO.updateProfile(copy)) return "Could not save your address: " + Database.getLastError();
        c.setAddress(copy.getAddress());
        backup();
        return null;
    }

    public String changePassword(Customer c, String current, String newPassword) {
        Customer fresh = refresh(c);
        if (!PasswordUtil.matches(current, fresh.getPassword())) return "Your current password is incorrect.";
        if (!Validators.isStrongPassword(newPassword)) return Validators.PASSWORD_RULES;
        String h = PasswordUtil.hash(newPassword);
        if (!customerDAO.updatePassword(c.getCustomerId(), h)) return "Could not save the new password.";
        c.setPassword(h);
        return null;
    }

    /** Clerk action: suspend or re-activate an account. */
    public String setStatus(Customer c, String status) {
        if (!customerDAO.updateStatus(c.getCustomerId(), status)) return "Could not update the account.";
        c.setStatus(status);
        backup();
        return null;
    }

    /**
     * Clerk action for a customer who forgot their password. Returns the new
     * temporary password to read out to the customer (or null on failure).
     */
    public String resetPassword(Customer c) {
        String temp = generateTempPassword();
        return customerDAO.updatePassword(c.getCustomerId(), PasswordUtil.hash(temp)) ? temp : null;
    }

    private static String generateTempPassword() {
        SecureRandom r = new SecureRandom();
        String lower = "abcdefghjkmnpqrstuvwxyz";
        return "Ss" + (1000 + r.nextInt(9000)) + "!"
                + lower.charAt(r.nextInt(lower.length())) + lower.charAt(r.nextInt(lower.length()));
    }

    // =====================================================================
    // Store credit
    // =====================================================================

    public double getCreditBalance(Customer c) {
        return customerDAO.getCreditBalance(c.getCustomerId());
    }

    public List<CreditTransaction> getCreditHistory(Customer c) {
        return creditDAO.findByCustomer(c.getCustomerId());
    }

    /** Adds credit paid for by card (the card itself is simulated and never stored). */
    public String topUpCredit(Customer c, double amount, String cardLast4) {
        if (amount < 500) return "The minimum top-up is J$500.00.";
        if (amount > 200_000) return "The maximum single top-up is J$200,000.00.";
        if (!customerDAO.addCredit(c.getCustomerId(), amount)) return "Could not add credit: " + Database.getLastError();
        creditDAO.insert(c.getCustomerId(), amount, CreditTransaction.TOP_UP, "Card ending " + cardLast4);
        c.setCreditBalance(getCreditBalance(c));
        backup();
        return null;
    }

    // =====================================================================
    // Authorized pickup
    // =====================================================================

    public List<AuthorizedPickup> getAuthorizedPickups(Customer c) {
        return pickupDAO.findByCustomer(c.getCustomerId());
    }

    public String addAuthorizedPickup(Customer c, String fullName, String phone, String relationship) {
        if (!Validators.isFullName(fullName)) return "Enter the person's first and last name, both capitalised.";
        if (!Validators.isPhone(phone)) return "Phone must be 10 digits or in the format 876-555-1234.";
        if (Validators.isBlank(relationship)) return "Please choose how this person is related to you.";
        if (getAuthorizedPickups(c).size() >= 5) return "You can have up to 5 authorized people.";
        AuthorizedPickup p = new AuthorizedPickup(c.getCustomerId(), fullName.trim(),
                Validators.normalizePhone(phone), relationship);
        return pickupDAO.insert(p) > 0 ? null : "Could not save: " + Database.getLastError();
    }

    public String removeAuthorizedPickup(Customer c, AuthorizedPickup p) {
        return pickupDAO.delete(p.getPickupId(), c.getCustomerId()) ? null : "Could not remove that person.";
    }

    // =====================================================================
    // Pre-alerts
    // =====================================================================

    public static final String[] CARRIERS = {"Amazon Logistics", "UPS", "FedEx", "USPS", "DHL", "Other"};

    public List<PreAlert> getPreAlerts(Customer c) {
        return preAlertDAO.findByCustomer(c.getCustomerId());
    }

    public List<PreAlert> getAllPreAlerts() {
        return preAlertDAO.findAll();
    }

    public String addPreAlert(Customer c, String carrier, String carrierTracking, String description,
                              String declaredValue, LocalDate expected) {
        if (Validators.isBlank(carrierTracking) || carrierTracking.trim().length() < 6)
            return "Enter the carrier's tracking number (at least 6 characters).";
        if (Validators.isBlank(description)) return "Describe what is in the package.";
        double value;
        try {
            value = Double.parseDouble(declaredValue.trim());
            if (value < 0) throw new NumberFormatException();
        } catch (Exception e) {
            return "Declared value must be a number (US$).";
        }
        if (expected != null && expected.isBefore(LocalDate.now().minusDays(1)))
            return "The expected date cannot be in the past.";

        PreAlert a = new PreAlert();
        a.setCustomerId(c.getCustomerId());
        a.setCarrier(carrier);
        a.setCarrierTracking(carrierTracking.trim().toUpperCase());
        a.setDescription(description.trim());
        a.setDeclaredValue(value);
        a.setExpectedDate(expected);
        a.setStatus(PreAlert.AWAITING);
        return preAlertDAO.insert(a) > 0 ? null : "Could not save: " + Database.getLastError();
    }

    public String deletePreAlert(Customer c, PreAlert a) {
        return preAlertDAO.deleteIfAwaiting(a.getAlertId(), c.getCustomerId())
                ? null : "Only alerts still awaiting arrival can be deleted.";
    }

    /** Clerk action: Arrived / Collected. */
    public String setPreAlertStatus(PreAlert a, String status) {
        return preAlertDAO.updateStatus(a.getAlertId(), status) ? null : "Could not update the pre-alert.";
    }

    // =====================================================================

    private void backup() {
        FileManager.saveCustomers(customerDAO.findAll());
    }

    /** Small summary used on the clerk's customer screen. */
    public static String describe(Customer c) {
        return c.getUsername() + "  •  TRN " + c.getTrn() + "  •  " + Format.orDash(c.getPhone());
    }
}
