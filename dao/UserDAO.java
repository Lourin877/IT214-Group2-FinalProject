package dao;

import db.DBConnection;
import java.sql.*;
import model.User;
import util.Security;

public class UserDAO {
    /** Returns the user if credentials match, otherwise null. */
    public User authenticate(String username, String password) throws SQLException {
        String sql = "SELECT id, username, full_name, role FROM users WHERE username = ? AND password_hash = ?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, username);
            p.setString(2, Security.sha256(password));
            try (ResultSet rs = p.executeQuery()) {
                if (rs.next())
                    return new User(rs.getInt("id"), rs.getString("username"),
                            rs.getString("full_name"), rs.getString("role"));
            }
        }
        return null;
    }
}
