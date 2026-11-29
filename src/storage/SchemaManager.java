package storage;

import util.PasswordUtil;

import java.sql.*;

/**
 * SchemaManager
 * -------------
 * Runs once when the client or server starts and makes sure the database has
 * every table and column this version of SmartShip needs.
 *
 *  - On a brand-new database it creates all tables.
 *  - On the original group-project database it only ADDS what is missing
 *    (new tables, clerk email/phone, customer credit, longer password
 *    columns for hashes). Existing rows are never deleted or changed.
 *  - It creates the default clerk (admin) and manager accounts if none exist.
 *
 * The same statements are in sql/smartship.sql for anyone who prefers to
 * set the database up by hand in phpMyAdmin.
 */
public final class SchemaManager {

    private SchemaManager() {}

    private static final String[] CREATE_TABLES = {
        """
        CREATE TABLE IF NOT EXISTS customers (
            customer_id     VARCHAR(30)  NOT NULL PRIMARY KEY,
            username        VARCHAR(100) NOT NULL,
            password        VARCHAR(255) NOT NULL,
            email           VARCHAR(120),
            trn             VARCHAR(9)   NOT NULL UNIQUE,
            phone           VARCHAR(20),
            address         VARCHAR(400),
            status          VARCHAR(20)  NOT NULL DEFAULT 'Active',
            pickup_location VARCHAR(60),
            credit_balance  DECIMAL(12,2) NOT NULL DEFAULT 0
        ) ENGINE=InnoDB
        """,
        """
        CREATE TABLE IF NOT EXISTS clerks (
            clerk_id     VARCHAR(10)  NOT NULL PRIMARY KEY,
            username     VARCHAR(60)  NOT NULL UNIQUE,
            password     VARCHAR(255) NOT NULL,
            name         VARCHAR(100),
            email        VARCHAR(120),
            phone_number VARCHAR(20),
            status       VARCHAR(20)  NOT NULL DEFAULT 'Active'
        ) ENGINE=InnoDB
        """,
        """
        CREATE TABLE IF NOT EXISTS managers (
            manager_id VARCHAR(10)  NOT NULL PRIMARY KEY,
            username   VARCHAR(60)  NOT NULL UNIQUE,
            password   VARCHAR(255) NOT NULL,
            name       VARCHAR(100),
            email      VARCHAR(120),
            phone      VARCHAR(20)
        ) ENGINE=InnoDB
        """,
        """
        CREATE TABLE IF NOT EXISTS drivers (
            driver_id        VARCHAR(20)  NOT NULL PRIMARY KEY,
            username         VARCHAR(60)  NOT NULL,
            password         VARCHAR(255) NOT NULL,
            fname            VARCHAR(60),
            lname            VARCHAR(60),
            phone_number     VARCHAR(20),
            vehicle_type     VARCHAR(20),
            vehicle_capacity INT NOT NULL DEFAULT 0,
            status           VARCHAR(20) NOT NULL DEFAULT 'Available'
        ) ENGINE=InnoDB
        """,
        // Table and column names (incl. "distination_zone") match the original database.
        """
        CREATE TABLE IF NOT EXISTS shipment (
            shipment_id       INT AUTO_INCREMENT PRIMARY KEY,
            customer_id       VARCHAR(30),
            tracking_number   VARCHAR(20) UNIQUE,
            sender_name       VARCHAR(100),
            sender_phone      VARCHAR(20),
            sender_address    VARCHAR(255),
            recipient_name    VARCHAR(100),
            recipient_phone   VARCHAR(20),
            recipient_address VARCHAR(255),
            weight            DOUBLE,
            length            DOUBLE,
            width             DOUBLE,
            height            DOUBLE,
            distance_km       DOUBLE,
            shipment_type     VARCHAR(20),
            distination_zone  VARCHAR(20),
            status            VARCHAR(30),
            driver_id         VARCHAR(20),
            assigned_driver   VARCHAR(120),
            created_at        DATETIME
        ) ENGINE=InnoDB
        """,
        """
        CREATE TABLE IF NOT EXISTS payments (
            payment_id   INT AUTO_INCREMENT PRIMARY KEY,
            customer_trn VARCHAR(9),
            shipment_id  VARCHAR(20),
            amount       DECIMAL(12,2),
            method       VARCHAR(40),
            status       VARCHAR(20),
            paid_at      DATETIME
        ) ENGINE=InnoDB
        """,
        """
        CREATE TABLE IF NOT EXISTS support_tickets (
            ticket_id    INT AUTO_INCREMENT PRIMARY KEY,
            customer_id  VARCHAR(30) NOT NULL,
            subject      VARCHAR(150) NOT NULL,
            message      TEXT NOT NULL,
            response     TEXT,
            responded_by VARCHAR(100),
            status       VARCHAR(20) NOT NULL DEFAULT 'Open',
            created_at   DATETIME,
            updated_at   DATETIME
        ) ENGINE=InnoDB
        """,
        """
        CREATE TABLE IF NOT EXISTS authorized_pickups (
            pickup_id    INT AUTO_INCREMENT PRIMARY KEY,
            customer_id  VARCHAR(30)  NOT NULL,
            full_name    VARCHAR(100) NOT NULL,
            phone        VARCHAR(20),
            relationship VARCHAR(40)
        ) ENGINE=InnoDB
        """,
        """
        CREATE TABLE IF NOT EXISTS pre_alerts (
            alert_id         INT AUTO_INCREMENT PRIMARY KEY,
            customer_id      VARCHAR(30) NOT NULL,
            carrier          VARCHAR(40),
            carrier_tracking VARCHAR(60),
            description      VARCHAR(200),
            declared_value   DECIMAL(12,2),
            expected_date    DATE,
            status           VARCHAR(30) NOT NULL DEFAULT 'Awaiting Arrival',
            created_at       DATETIME
        ) ENGINE=InnoDB
        """,
        """
        CREATE TABLE IF NOT EXISTS password_resets (
            reset_id     INT AUTO_INCREMENT PRIMARY KEY,
            customer_id  VARCHAR(30)  NOT NULL,
            code_hash    VARCHAR(255) NOT NULL,
            channel      VARCHAR(10)  NOT NULL,
            created_at   DATETIME     NOT NULL,
            expires_at   DATETIME     NOT NULL,
            attempts     INT          NOT NULL DEFAULT 0,
            used         TINYINT      NOT NULL DEFAULT 0
        ) ENGINE=InnoDB
        """,
        """
        CREATE TABLE IF NOT EXISTS credit_transactions (
            transaction_id INT AUTO_INCREMENT PRIMARY KEY,
            customer_id    VARCHAR(30) NOT NULL,
            amount         DECIMAL(12,2) NOT NULL,
            type           VARCHAR(20),
            note           VARCHAR(200),
            created_at     DATETIME
        ) ENGINE=InnoDB
        """
    };

    /** Returns null on success, or an error message if the database could not be prepared. */
    public static String ensureSchema() {
        try (Connection con = Database.getConnection(); Statement st = con.createStatement()) {
            // New tables copy the character set of the existing customers table, so
            // joins between old and new tables never fail with "Illegal mix of collations".
            String charset = matchingCharset(st);
            for (String sql : CREATE_TABLES) st.executeUpdate(sql.strip() + charset);

            DatabaseMetaData meta = con.getMetaData();
            String db = con.getCatalog();

            // Columns added after the original project
            addColumn(meta, st, db, "clerks", "email", "VARCHAR(120)");
            addColumn(meta, st, db, "clerks", "phone_number", "VARCHAR(20)");
            addColumn(meta, st, db, "customers", "pickup_location", "VARCHAR(60)");
            addColumn(meta, st, db, "customers", "credit_balance", "DECIMAL(12,2) NOT NULL DEFAULT 0");
            addColumn(meta, st, db, "customers", "status", "VARCHAR(20) NOT NULL DEFAULT 'Active'");
            addColumn(meta, st, db, "shipment", "assigned_driver", "VARCHAR(120)");
            addColumn(meta, st, db, "shipment", "created_at", "DATETIME");

            // Hashed passwords are ~90 characters long
            for (String t : new String[]{"customers", "clerks", "managers", "drivers"}) {
                widen(meta, st, db, t, "password", 255, "VARCHAR(255)");
            }
            widen(meta, st, db, "shipment", "status", 30, "VARCHAR(30)");
            widen(meta, st, db, "payments", "method", 40, "VARCHAR(40)");
            widen(meta, st, db, "customers", "address", 400, "VARCHAR(400)");

            seedDefaults(st);
            return null;
        } catch (SQLException e) {
            System.err.println("[SchemaManager] " + e.getMessage());
            return e.getMessage();
        }
    }

    /** " DEFAULT CHARSET=x COLLATE=y" taken from the customers table, or "" if it doesn't exist yet. */
    private static String matchingCharset(Statement st) throws SQLException {
        try (ResultSet rs = st.executeQuery("SELECT TABLE_COLLATION FROM information_schema.TABLES "
                + "WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'customers'")) {
            if (rs.next() && rs.getString(1) != null) {
                String collation = rs.getString(1);
                String charset = collation.substring(0, collation.indexOf('_'));
                return " DEFAULT CHARSET=" + charset + " COLLATE=" + collation;
            }
        }
        return " DEFAULT CHARSET=utf8mb4";
    }

    private static boolean columnExists(DatabaseMetaData meta, String db, String table, String column) throws SQLException {
        try (ResultSet rs = meta.getColumns(db, null, table, column)) {
            return rs.next();
        }
    }

    private static void addColumn(DatabaseMetaData meta, Statement st, String db,
                                  String table, String column, String definition) throws SQLException {
        if (!columnExists(meta, db, table, column)) {
            st.executeUpdate("ALTER TABLE " + table + " ADD COLUMN " + column + " " + definition);
            System.out.println("[SchemaManager] Added " + table + "." + column);
        }
    }

    private static void widen(DatabaseMetaData meta, Statement st, String db,
                              String table, String column, int minSize, String definition) throws SQLException {
        try (ResultSet rs = meta.getColumns(db, null, table, column)) {
            if (rs.next() && rs.getInt("COLUMN_SIZE") < minSize) {
                st.executeUpdate("ALTER TABLE " + table + " MODIFY " + column + " " + definition);
                System.out.println("[SchemaManager] Widened " + table + "." + column);
            }
        }
    }

    /** First run: create the system clerk and manager so someone can log in. */
    private static void seedDefaults(Statement st) throws SQLException {
        try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM clerks")) {
            rs.next();
            if (rs.getInt(1) == 0) {
                Database.update("INSERT INTO clerks (clerk_id, username, password, name, status) VALUES (?,?,?,?,?)",
                        "C001", "admin", PasswordUtil.hash("admin@123"), "System Clerk", "Active");
                System.out.println("[SchemaManager] Created default clerk: admin / admin@123");
            }
        }
        try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM managers")) {
            rs.next();
            if (rs.getInt(1) == 0) {
                Database.update("INSERT INTO managers (manager_id, username, password, name) VALUES (?,?,?,?)",
                        "M001", "manager", PasswordUtil.hash(model.Manager.DEFAULT_PASSWORD), "System Manager");
                System.out.println("[SchemaManager] Created default manager: manager / manager123");
            }
        }
    }
}
