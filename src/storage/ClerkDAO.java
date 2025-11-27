package storage;

import model.Clerk;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ClerkDAO {

    // --------- READ ALL ---------
    public List<Clerk> findAll() {
        List<Clerk> list = new ArrayList<>();

        String sql = "SELECT clerk_id, username, password, name, status FROM clerks";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                Clerk c = new Clerk();
                c.setClerkId(rs.getString("clerk_id"));
                c.setUsername(rs.getString("username"));
                c.setPassword(rs.getString("password"));
                c.setName(rs.getString("name"));
                c.setStatus(rs.getString("status"));

                list.add(c);
            }

        } catch (SQLException e) {
            System.out.println("[ClerkDAO.findAll] DB error");
            e.printStackTrace();
        }

        return list;
    }

    // --------- FIND BY ID ---------
    public Clerk findById(String clerkId) {
        String sql = "SELECT clerk_id, username, password, name, status " +
                     "FROM clerks WHERE clerk_id = ?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, clerkId);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Clerk c = new Clerk();
                    c.setClerkId(rs.getString("clerk_id"));
                    c.setUsername(rs.getString("username"));
                    c.setPassword(rs.getString("password"));
                    c.setName(rs.getString("name"));
                    c.setStatus(rs.getString("status"));
                    return c;
                }
            }

        } catch (SQLException e) {
            System.out.println("[ClerkDAO.findById] DB error");
            e.printStackTrace();
        }
        return null;
    }

    // --------- FIND BY USERNAME ---------
    public Clerk findByUsername(String username) {
        String sql = "SELECT clerk_id, username, password, name, status " +
                     "FROM clerks WHERE username = ?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, username);

            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Clerk c = new Clerk();
                    c.setClerkId(rs.getString("clerk_id"));
                    c.setUsername(rs.getString("username"));
                    c.setPassword(rs.getString("password"));
                    c.setName(rs.getString("name"));
                    c.setStatus(rs.getString("status"));
                    return c;
                }
            }

        } catch (SQLException e) {
            System.out.println("[ClerkDAO.findByUsername] DB error");
            e.printStackTrace();
        }
        return null;
    }

    // --------- INSERT ---------
    public boolean insert(Clerk c) {
        String sql = "INSERT INTO clerks " +
                "(clerk_id, username, password, name, status) " +
                "VALUES (?,?,?,?,?)";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, c.getClerkId());
            ps.setString(2, c.getUsername());
            ps.setString(3, c.getPassword());
            ps.setString(4, c.getName());
            ps.setString(5, c.getStatus());

            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("[ClerkDAO.insert] DB error");
            e.printStackTrace();
            return false;
        }
    }

    // --------- UPDATE ---------
    public boolean update(Clerk c) {
        String sql = "UPDATE clerks SET " +
                     "username = ?, password = ?, name = ?, status = ? " +
                     "WHERE clerk_id = ?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, c.getUsername());
            ps.setString(2, c.getPassword());
            ps.setString(3, c.getName());
            ps.setString(4, c.getStatus());
            ps.setString(5, c.getClerkId());

            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("[ClerkDAO.update] DB error");
            e.printStackTrace();
            return false;
        }
    }

    // --------- DELETE ---------
    public boolean delete(String clerkId) {
        String sql = "DELETE FROM clerks WHERE clerk_id = ?";

        try (Connection con = Database.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, clerkId);
            return ps.executeUpdate() == 1;

        } catch (SQLException e) {
            System.out.println("[ClerkDAO.delete] DB error");
            e.printStackTrace();
            return false;
        }
    }
}
