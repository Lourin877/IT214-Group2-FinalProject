package dao;

import db.DBConnection;
import java.sql.*;
import java.util.*;
import model.*;

public class EquipmentDAO implements CrudDAO<Equipment> {
    private static final String SELECT =
        "SELECT e.*, c.name AS category_name FROM equipment e JOIN categories c ON c.id = e.category_id ";

    @Override
    public void create(Equipment e) throws SQLException {
        String sql = "INSERT INTO equipment (asset_tag, name, category_id, brand, condition_note, status) "
                   + "VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, e.getAssetTag());
            p.setString(2, e.getName());
            p.setInt(3, e.getCategoryId());
            p.setString(4, e.getBrand());
            p.setString(5, e.getConditionNote());
            p.setString(6, e.getStatus().name());
            p.executeUpdate();
        }
    }

    @Override
    public List<Equipment> readAll() throws SQLException { return search("", null); }

    public List<Equipment> findAvailable() throws SQLException { return search("", EquipmentStatus.AVAILABLE); }

    public List<Equipment> search(String keyword, EquipmentStatus status) throws SQLException {
        String sql = SELECT + "WHERE (e.asset_tag LIKE ? OR e.name LIKE ? OR e.brand LIKE ? OR c.name LIKE ?)"
                   + (status != null ? " AND e.status = ?" : "") + " ORDER BY e.id";
        List<Equipment> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            String k = "%" + keyword + "%";
            for (int i = 1; i <= 4; i++) p.setString(i, k);
            if (status != null) p.setString(5, status.name());
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    @Override
    public void update(Equipment e) throws SQLException {
        String sql = "UPDATE equipment SET asset_tag=?, name=?, category_id=?, brand=?, condition_note=? WHERE id=?";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, e.getAssetTag());
            p.setString(2, e.getName());
            p.setInt(3, e.getCategoryId());
            p.setString(4, e.getBrand());
            p.setString(5, e.getConditionNote());
            p.setInt(6, e.getId());
            p.executeUpdate();
        }
    }

    @Override
    public void delete(int id) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement("DELETE FROM equipment WHERE id = ?")) {
            p.setInt(1, id);
            p.executeUpdate();
        }
    }

    /** Changes status unless the item is currently borrowed. Returns true if updated. */
    public boolean updateStatus(int id, EquipmentStatus status) throws SQLException {
        String sql = "UPDATE equipment SET status = ? WHERE id = ? AND status <> 'BORROWED'";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setString(1, status.name());
            p.setInt(2, id);
            return p.executeUpdate() == 1;
        }
    }

    public Map<EquipmentStatus, Integer> countByStatus() throws SQLException {
        Map<EquipmentStatus, Integer> map = new EnumMap<>(EquipmentStatus.class);
        for (EquipmentStatus s : EquipmentStatus.values()) map.put(s, 0);
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement("SELECT status, COUNT(*) n FROM equipment GROUP BY status");
             ResultSet rs = p.executeQuery()) {
            while (rs.next()) map.put(EquipmentStatus.valueOf(rs.getString("status")), rs.getInt("n"));
        }
        return map;
    }

    private Equipment map(ResultSet rs) throws SQLException {
        Equipment e = EquipmentFactory.create(rs.getString("category_name"));   // POLYMORPHISM
        e.setId(rs.getInt("id"));
        e.setAssetTag(rs.getString("asset_tag"));
        e.setName(rs.getString("name"));
        e.setCategoryId(rs.getInt("category_id"));
        e.setCategoryName(rs.getString("category_name"));
        e.setBrand(rs.getString("brand"));
        e.setConditionNote(rs.getString("condition_note"));
        e.setStatus(EquipmentStatus.valueOf(rs.getString("status")));
        return e;
    }
}
