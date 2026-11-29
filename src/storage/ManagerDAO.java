package storage;

import model.Manager;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

/**
 * ManagerDAO
 * ----------
 * All SQL for the managers table. (Managers used to exist only in memory,
 * so a changed password was lost when the program closed.)
 */
public class ManagerDAO {

    private static final String COLUMNS = "manager_id, username, password, name, email, phone";

    private static Manager map(ResultSet rs) throws SQLException {
        Manager m = new Manager();
        m.setManagerId(rs.getString("manager_id"));
        m.setUsername(rs.getString("username"));
        m.setPassword(rs.getString("password"));
        m.setName(rs.getString("name"));
        m.setEmail(rs.getString("email"));
        m.setPhone(rs.getString("phone"));
        return m;
    }

    public List<Manager> findAll() {
        return Database.query("SELECT " + COLUMNS + " FROM managers ORDER BY manager_id", ManagerDAO::map);
    }

    public Manager findByLoginIdentifier(String identifier) {
        return Database.queryOne("SELECT " + COLUMNS + " FROM managers WHERE username = ? OR manager_id = ? LIMIT 1",
                ManagerDAO::map, identifier, identifier);
    }

    public boolean updatePassword(String managerId, String hashedPassword) {
        return Database.update("UPDATE managers SET password=? WHERE manager_id=?", hashedPassword, managerId) == 1;
    }
}
