package dao;

import db.DBConnection;
import java.sql.*;
import java.util.*;
import model.Category;

public class CategoryDAO {
    public List<Category> readAll() throws SQLException {
        List<Category> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement("SELECT id, name FROM categories ORDER BY name");
             ResultSet rs = p.executeQuery()) {
            while (rs.next()) list.add(new Category(rs.getInt("id"), rs.getString("name")));
        }
        return list;
    }
}
