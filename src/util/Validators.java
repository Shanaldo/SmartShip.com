package util;

/**
 * Validators
 * ----------
 * Every input rule in one place, so signup, profile, staff forms and the
 * shipment form all agree on what "valid" means.
 */
public final class Validators {

    private Validators() {}

    /** "John Brown" – two or more words, each starting with a capital. */
    public static boolean isFullName(String s) {
        return s != null && s.trim().matches("[A-Z][a-zA-Z'-]+(\\s+[A-Z][a-zA-Z'-]+)+");
    }

    /** A single name part such as "John" or "O'Neil". */
    public static boolean isNamePart(String s) {
        return s != null && s.trim().matches("[A-Z][a-zA-Z'-]*");
    }

    public static boolean isTrn(String s) {
        return s != null && s.trim().matches("\\d{9}");
    }

    /** 10 digits, or 876-555-1234. */
    public static boolean isPhone(String s) {
        return s != null && s.trim().matches("\\d{10}|\\d{3}-\\d{3}-\\d{4}");
    }

    /** Turns 8765551234 into 876-555-1234 so phones are stored one way. */
    public static String normalizePhone(String s) {
        if (s == null) return "";
        String digits = s.replaceAll("\\D", "");
        if (digits.length() != 10) return s.trim();
        return digits.substring(0, 3) + "-" + digits.substring(3, 6) + "-" + digits.substring(6);
    }

    /** Customers: the supported providers from the original brief. */
    public static boolean isCustomerEmail(String s) {
        return s != null && s.trim().matches(
                "^[A-Za-z0-9._%+-]+@(gmail|yahoo|outlook|hotmail|icloud)\\.[A-Za-z]{2,6}$");
    }

    /** Staff: any well-formed address. */
    public static boolean isEmail(String s) {
        return s != null && s.trim().matches("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,6}$");
    }

    /** Driver licence: 4 digits + 2 capital letters, e.g. 1234AB. */
    public static boolean isLicence(String s) {
        return s != null && s.trim().matches("\\d{4}[A-Z]{2}");
    }

    public static final String PASSWORD_RULES =
            "At least 8 characters, with an uppercase letter, a lowercase letter, "
          + "a number and a special character (!@#$%^&*()).";

    public static boolean isStrongPassword(String s) {
        return s != null && s.matches("^(?=.*[A-Z])(?=.*[a-z])(?=.*\\d)(?=.*[!@#$%^&*()]).{8,}$");
    }

    /** 0–100 score used by the live strength meter. */
    public static int passwordScore(String s) {
        if (s == null || s.isEmpty()) return 0;
        int score = 0;
        if (s.length() >= 8) score += 30;
        if (s.matches(".*[A-Z].*")) score += 20;
        if (s.matches(".*[a-z].*")) score += 20;
        if (s.matches(".*\\d.*")) score += 15;
        if (s.matches(".*[!@#$%^&*()].*")) score += 15;
        return Math.min(score, 100);
    }

    /** Luhn check for the simulated card terminal. */
    public static boolean isCardNumber(String s) {
        if (s == null) return false;
        String digits = s.replaceAll("[\\s-]", "");
        if (!digits.matches("\\d{13,19}")) return false;
        int sum = 0;
        boolean dbl = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int d = digits.charAt(i) - '0';
            if (dbl) { d *= 2; if (d > 9) d -= 9; }
            sum += d;
            dbl = !dbl;
        }
        return sum % 10 == 0;
    }

    /** MM/YY, not in the past. */
    public static boolean isCardExpiry(String s) {
        if (s == null || !s.trim().matches("(0[1-9]|1[0-2])/\\d{2}")) return false;
        int month = Integer.parseInt(s.substring(0, 2));
        int year = 2000 + Integer.parseInt(s.substring(3, 5));
        java.time.YearMonth exp = java.time.YearMonth.of(year, month);
        return !exp.isBefore(java.time.YearMonth.now());
    }

    public static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
