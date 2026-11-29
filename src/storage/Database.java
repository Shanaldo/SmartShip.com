package storage;

import java.io.FileInputStream;
import java.io.InputStream;
import java.sql.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

/**
 * Database
 * --------
 * Opens MySQL connections and provides three small helpers (query, update,
 * insert) that every DAO uses, so the DAOs don't repeat the same
 * try/PreparedStatement/ResultSet code.
 *
 * Connection settings default to the USBWebserver setup used in class
 * (localhost:3307, root / usbw). To use a different server, create a file
 * called smartship.properties next to the program:
 *
 *   db.host=localhost
 *   db.port=3307
 *   db.name=smartship
 *   db.user=root
 *   db.password=usbw
 */
public final class Database {

    private static final String HOST, PORT, NAME, USER, PASSWORD, URL;

    /** Message of the last database error, shown to the user by some screens. */
    private static volatile String lastError = "";

    static {
        Properties p = new Properties();
        try (InputStream in = new FileInputStream("smartship.properties")) {
            p.load(in);
        } catch (Exception ignored) {
            // no file – use the defaults below
        }
        HOST = p.getProperty("db.host", "localhost");
        PORT = p.getProperty("db.port", "3307");
        NAME = p.getProperty("db.name", "smartship");
        USER = p.getProperty("db.user", "root");
        PASSWORD = p.getProperty("db.password", "usbw");
        URL = "jdbc:mysql://" + HOST + ":" + PORT + "/" + NAME
                + "?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true"
                + "&characterEncoding=UTF-8";
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("[Database] MySQL JDBC driver not found – add lib/mysql-connector-j-8.0.33.jar to the build path.");
        }
    }

    private Database() {}

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }

    public static String getName() { return NAME; }

    public static String describe() { return USER + "@" + HOST + ":" + PORT + "/" + NAME; }

    public static String getLastError() { return lastError; }

    /** Returns null if MySQL is reachable, otherwise a readable error message. */
    public static String testConnection() {
        try {
            getConnection().close();
            return null;
        } catch (SQLException e) {
            return e.getMessage();
        }
    }

    // =====================================================================
    // Helpers used by every DAO
    // =====================================================================

    /** Turns one ResultSet row into an object. */
    @FunctionalInterface
    public interface RowMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    /** Runs a SELECT and maps every row. Returns an empty list on error. */
    public static <T> List<T> query(String sql, RowMapper<T> mapper, Object... params) {
        List<T> list = new ArrayList<>();
        try (Connection con = getConnection();
             PreparedStatement ps = prepare(con, sql, false, params);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(mapper.map(rs));
        } catch (SQLException e) {
            fail(sql, e);
        }
        return list;
    }

    /** Runs a SELECT and returns the first row, or null. */
    public static <T> T queryOne(String sql, RowMapper<T> mapper, Object... params) {
        List<T> list = query(sql, mapper, params);
        return list.isEmpty() ? null : list.get(0);
    }

    /** INSERT / UPDATE / DELETE. Returns rows changed, or -1 on error. */
    public static int update(String sql, Object... params) {
        try (Connection con = getConnection();
             PreparedStatement ps = prepare(con, sql, false, params)) {
            return ps.executeUpdate();
        } catch (SQLException e) {
            fail(sql, e);
            return -1;
        }
    }

    /** INSERT into a table with an AUTO_INCREMENT key. Returns the new key, or -1. */
    public static int insert(String sql, Object... params) {
        try (Connection con = getConnection();
             PreparedStatement ps = prepare(con, sql, true, params)) {
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                return keys.next() ? keys.getInt(1) : -1;
            }
        } catch (SQLException e) {
            fail(sql, e);
            return -1;
        }
    }

    private static PreparedStatement prepare(Connection con, String sql, boolean keys, Object... params)
            throws SQLException {
        PreparedStatement ps = keys
                ? con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)
                : con.prepareStatement(sql);
        for (int i = 0; i < params.length; i++) {
            Object v = params[i];
            if (v instanceof LocalDateTime dt)  ps.setTimestamp(i + 1, Timestamp.valueOf(dt));
            else if (v instanceof LocalDate d)  ps.setDate(i + 1, java.sql.Date.valueOf(d));
            else                                ps.setObject(i + 1, v);
        }
        return ps;
    }

    private static void fail(String sql, SQLException e) {
        lastError = e.getMessage();
        System.err.println("[Database] " + e.getMessage() + "\n    SQL: " + sql);
    }

    // ---- small readers for nullable columns ----

    public static LocalDateTime dateTime(ResultSet rs, String col) throws SQLException {
        Timestamp t = rs.getTimestamp(col);
        return t == null ? null : t.toLocalDateTime();
    }

    public static LocalDate date(ResultSet rs, String col) throws SQLException {
        java.sql.Date d = rs.getDate(col);
        return d == null ? null : d.toLocalDate();
    }
}
