package util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Format – one way to show money and dates everywhere in the app. */
public final class Format {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private Format() {}

    /** 12345.6 -> "J$12,345.60" */
    public static String money(double amount) {
        return String.format("J$%,.2f", amount);
    }

    public static String dateTime(LocalDateTime dt) {
        return dt == null ? "—" : dt.format(DATE_TIME);
    }

    public static String date(LocalDateTime dt) {
        return dt == null ? "—" : dt.format(DATE);
    }

    public static String orDash(String s) {
        return (s == null || s.isBlank()) ? "—" : s;
    }

    public static String safe(String s) {
        return s == null ? "" : s;
    }
}
