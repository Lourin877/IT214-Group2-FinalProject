package dao;

import db.DBConnection;
import java.sql.*;
import java.util.*;
import model.Borrower;

public class BorrowerDAO implements CrudDAO<Borrower> {

    @Override
    public void create(Borrower b) throws SQLException {
        String sql = "INSERT INTO borrowers (borrower_no, full_name, type, department, contact, email) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            fill(p, b);
            p.executeUpdate();
        }
    }

    @Override
    public List<Borrower> readAll() throws SQLException { return search(""); }

    public List<Borrower> search(String keyword) throws SQLException {
        String sql = "SELECT * FROM borrowers WHERE borrower_no LIKE ? OR full_name LIKE ? "
                   + "OR department LIKE ? OR type LIKE ? ORDER BY id";
        List<Borrower> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            for (int i = 1; i <= 4; i++) p.setString(i, "%" + keyword + "%");
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    Borrower b = new Borrower();
                    b.setId(rs.getInt("id"));
                    b.setBorrowerNo(rs.getString("borrower_no"));
                    b.setFullName(rs.getString("full_name"));
                    b.setType(rs.getString("type"));
                    b.setDepartment(rs.getString("department"));
                    b.setContact(rs.getString("contact"));
                    b.setEmail(rs.getString("email"));
                    list.add(b);
                }
            }
        }
        return list;
    }

    @Override
    public void update(Borrower b) throws SQLException {
        String sql = "UPDATE borrowers SET borrower_no=?, full_name=?, type=?, department=?, contact=?, email=? "
                   + "WHERE id=?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            fill(p, b);
            p.setInt(7, b.getId());
            p.executeUpdate();
        }
    }

    @Override
    public void delete(int id) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement("DELETE FROM borrowers WHERE id = ?")) {
            p.setInt(1, id);
            p.executeUpdate();
        }
    }

    public int count() throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement("SELECT COUNT(*) FROM borrowers");
             ResultSet rs = p.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }

    private void fill(PreparedStatement p, Borrower b) throws SQLException {
        p.setString(1, b.getBorrowerNo());
        p.setString(2, b.getFullName());
        p.setString(3, b.getType());
        p.setString(4, b.getDepartment());
        p.setString(5, b.getContact());
        p.setString(6, b.getEmail());
    }
}
