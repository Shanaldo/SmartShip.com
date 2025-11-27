// storage/Database.java
package storage;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class Database {

    private static final String DB_NAME = "smartship";  // Name of our database
    private static final String URL =
            "jdbc:mysql://localhost:3307/" + DB_NAME ;
    private static final String USER = "root";   
    private static final String PASSWORD = "usbw";   // password

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            System.err.println("MySQL JDBC driver not found.");
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
