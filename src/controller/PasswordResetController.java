package controller;

import model.Customer;
import storage.CustomerDAO;
import storage.PasswordResetDAO;
import storage.PasswordResetDAO.Reset;
import util.Messenger;
import util.PasswordUtil;
import util.Validators;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * PasswordResetController
 * -----------------------
 * "Forgot password?" for customers:
 *
 *   1. find the account by TRN or e-mail
 *   2. send a 6-digit code by e-mail or text message
 *   3. the code works once, for 5 minutes, with at most 5 wrong tries
 *   4. a correct code signs the customer in, and they must choose a new password
 *
 * Only a hash of the code is saved. A new code can be requested every 60 seconds.
 * (Staff and drivers reset passwords through a manager instead.)
 */
public class PasswordResetController {

    public static final Duration CODE_LIFETIME = Duration.ofMinutes(5);
    public static final Duration RESEND_WAIT   = Duration.ofSeconds(60);
    public static final int MAX_ATTEMPTS = 5;

    public enum Channel { EMAIL, SMS }

    /** Result of sending: error (null if fine), where it went, and the code itself in demo mode. */
    public record SendResult(String error, String destination, String demoCode, LocalDateTime expiresAt) {
        public boolean ok() { return error == null; }
        public boolean demo() { return demoCode != null; }
    }

    private final CustomerDAO customerDAO = new CustomerDAO();
    private final PasswordResetDAO resetDAO = new PasswordResetDAO();
    private final SecureRandom random = new SecureRandom();

    /** Customers who just entered a correct code, allowed to set a new password until the time shown. */
    private final Map<String, LocalDateTime> verified = new ConcurrentHashMap<>();

    /** Finds the account by TRN (always unique) or by e-mail (only if exactly one account uses it). */
    public Customer findAccount(String trnOrEmail) {
        if (Validators.isBlank(trnOrEmail)) return null;
        String s = trnOrEmail.trim();
        if (s.contains("@")) {
            List<Customer> matches = customerDAO.findAll().stream()
                    .filter(c -> s.equalsIgnoreCase(c.getEmail())).toList();
            return matches.size() == 1 ? matches.get(0) : null;
        }
        return customerDAO.findByTrn(s.replaceAll("\\D", ""));
    }

    /** Creates a new code and sends it. */
    public SendResult sendCode(Customer c, Channel channel) {
        if (!c.isActive()) return fail("This account is suspended. Please contact a SmartShip branch.");

        LocalDateTime now = LocalDateTime.now();
        Reset last = resetDAO.latest(c.getCustomerId());
        if (last != null && last.createdAt() != null) {
            long wait = RESEND_WAIT.getSeconds() - Duration.between(last.createdAt(), now).getSeconds();
            if (wait > 0) return fail("Please wait " + wait + " seconds before asking for another code.");
        }

        String destination = channel == Channel.EMAIL ? c.getEmail() : c.getPhone();
        if (Validators.isBlank(destination)) {
            return fail(channel == Channel.EMAIL ? "There is no e-mail address on this account."
                                                 : "There is no phone number on this account.");
        }

        String code = String.format("%06d", random.nextInt(1_000_000));
        LocalDateTime expires = now.plus(CODE_LIFETIME);
        if (!resetDAO.create(c.getCustomerId(), PasswordUtil.hash(code), channel.name(), now, expires)) {
            return fail("Could not create a reset code. Please try again.");
        }

        String masked = channel == Channel.EMAIL ? Messenger.maskEmail(destination) : Messenger.maskPhone(destination);
        boolean configured = channel == Channel.EMAIL ? Messenger.emailConfigured() : Messenger.smsConfigured();
        if (!configured) {
            // Demo mode: nothing is sent, the screen shows the code instead.
            return new SendResult(null, masked, code, expires);
        }

        String error = channel == Channel.EMAIL
                ? Messenger.sendEmail(destination, "Your SmartShip password reset code",
                        "Hello " + c.getUsername() + ",\n\n"
                        + "Your SmartShip password reset code is: " + code + "\n\n"
                        + "It expires in 5 minutes and can be used once. If you didn't ask for this, "
                        + "you can ignore this e-mail – your password has not changed.\n\n"
                        + "SmartShip Jamaica")
                : Messenger.sendSms(destination,
                        "SmartShip: your password reset code is " + code + ". It expires in 5 minutes.");
        if (error != null) {
            resetDAO.cancel(resetDAO.latest(c.getCustomerId()).id());
            return fail(error);
        }
        return new SendResult(null, masked, null, expires);
    }

    private static SendResult fail(String msg) { return new SendResult(msg, null, null, null); }

    /** Checks a code. Returns null if correct (the customer may now set a new password), or an error. */
    public String verifyCode(Customer c, String code) {
        String entered = code == null ? "" : code.replaceAll("\\s", "");
        if (!entered.matches("\\d{6}")) return "Enter the 6-digit code.";

        Reset r = resetDAO.latest(c.getCustomerId());
        if (r == null || r.used()) return "This code is no longer valid. Please request a new one.";
        if (LocalDateTime.now().isAfter(r.expiresAt())) return "This code has expired. Please request a new one.";
        if (r.attempts() >= MAX_ATTEMPTS) return "Too many wrong attempts. Please request a new code.";

        if (!PasswordUtil.matches(entered, r.codeHash())) {
            resetDAO.addAttempt(r.id());
            int left = MAX_ATTEMPTS - r.attempts() - 1;
            return left > 0 ? "That code is incorrect. " + left + (left == 1 ? " try" : " tries") + " left."
                            : "Too many wrong attempts. Please request a new code.";
        }
        if (!resetDAO.markUsed(r.id())) return "This code has already been used.";
        verified.put(c.getCustomerId(), LocalDateTime.now().plusMinutes(15));
        return null;
    }

    /** Sets the new password. Only allowed straight after a correct code. Returns null or an error. */
    public String setNewPassword(Customer c, String newPassword) {
        LocalDateTime until = verified.get(c.getCustomerId());
        if (until == null || LocalDateTime.now().isAfter(until)) {
            return "Your reset session has expired. Please use \"Forgot password?\" again.";
        }
        if (!Validators.isStrongPassword(newPassword)) return Validators.PASSWORD_RULES;
        if (PasswordUtil.matches(newPassword, customerDAO.findById(c.getCustomerId()).getPassword())) {
            return "Please choose a password you haven't used for this account.";
        }
        String h = PasswordUtil.hash(newPassword);
        if (!customerDAO.updatePassword(c.getCustomerId(), h)) return "Could not save the new password.";
        c.setPassword(h);
        verified.remove(c.getCustomerId());
        return null;
    }
}
