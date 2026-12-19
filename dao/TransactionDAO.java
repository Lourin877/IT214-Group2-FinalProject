package dao;

import db.DBConnection;
import java.sql.*;
import java.util.*;
import model.BorrowTransaction;

/** Borrowing transactions. CREATE also marks the equipment as BORROWED (single DB transaction). */
public class TransactionDAO implements CrudDAO<BorrowTransaction> {

    private static final String SELECT =
        "SELECT t.id, t.equipment_id, t.borrower_id, t.borrow_date, t.due_date, t.purpose, "
      + "CASE WHEN t.status='BORROWED' AND t.due_date < CURDATE() THEN 'OVERDUE' ELSE t.status END AS display_status, "
      + "CONCAT(e.asset_tag, ' - ', e.name) AS equipment_label, "
      + "CONCAT(b.borrower_no, ' - ', b.full_name) AS borrower_label "
      + "FROM transactions t JOIN equipment e ON e.id = t.equipment_id JOIN borrowers b ON b.id = t.borrower_id "
      + "WHERE (e.asset_tag LIKE ? OR e.name LIKE ? OR b.full_name LIKE ? OR b.borrower_no LIKE ?) ";

    @Override
    public void create(BorrowTransaction t) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE equipment SET status='BORROWED' WHERE id = ? AND status = 'AVAILABLE'")) {
                    p.setInt(1, t.getEquipmentId());
                    if (p.executeUpdate() != 1) throw new SQLException("Equipment is no longer available.");
                }
                String sql = "INSERT INTO transactions (equipment_id, borrower_id, processed_by, borrow_date, "
                           + "due_date, purpose, status) VALUES (?, ?, ?, ?, ?, ?, 'BORROWED')";
                try (PreparedStatement p = c.prepareStatement(sql)) {
                    p.setInt(1, t.getEquipmentId());
                    p.setInt(2, t.getBorrowerId());
                    p.setInt(3, t.getProcessedBy());
                    p.setDate(4, java.sql.Date.valueOf(t.getBorrowDate()));
                    p.setDate(5, java.sql.Date.valueOf(t.getDueDate()));
                    p.setString(6, t.getPurpose());
                    p.executeUpdate();
                }
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    @Override
    public List<BorrowTransaction> readAll() throws SQLException { return search("", "ALL"); }

    public List<BorrowTransaction> findActive() throws SQLException { return search("", "ACTIVE"); }

    /** filter: ALL, ACTIVE (not yet returned), OVERDUE, RETURNED */
    public List<BorrowTransaction> search(String keyword, String filter) throws SQLException {
        String extra = "";
        switch (filter) {
            case "ACTIVE":   extra = "AND t.status = 'BORROWED' "; break;
            case "OVERDUE":  extra = "AND t.status = 'BORROWED' AND t.due_date < CURDATE() "; break;
            case "RETURNED": extra = "AND t.status = 'RETURNED' "; break;
            default: break;
        }
        List<BorrowTransaction> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(SELECT + extra + "ORDER BY t.id DESC")) {
            for (int i = 1; i <= 4; i++) p.setString(i, "%" + keyword + "%");
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    BorrowTransaction t = new BorrowTransaction();
                    t.setId(rs.getInt("id"));
                    t.setEquipmentId(rs.getInt("equipment_id"));
                    t.setBorrowerId(rs.getInt("borrower_id"));
                    t.setBorrowDate(rs.getDate("borrow_date").toLocalDate());
                    t.setDueDate(rs.getDate("due_date").toLocalDate());
                    t.setPurpose(rs.getString("purpose"));
                    t.setStatus(rs.getString("display_status"));
                    t.setEquipmentLabel(rs.getString("equipment_label"));
                    t.setBorrowerLabel(rs.getString("borrower_label"));
                    list.add(t);
                }
            }
        }
        return list;
    }

    /** Only loans that have not been returned can be edited. */
    @Override
    public void update(BorrowTransaction t) throws SQLException {
        String sql = "UPDATE transactions SET due_date = ?, purpose = ? WHERE id = ? AND status = 'BORROWED'";
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            p.setDate(1, java.sql.Date.valueOf(t.getDueDate()));
            p.setString(2, t.getPurpose());
            p.setInt(3, t.getId());
            if (p.executeUpdate() != 1) throw new SQLException("Only active (not yet returned) loans can be edited.");
        }
    }

    /** Cancels an active loan entry and frees the equipment. */
    @Override
    public void delete(int id) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                int equipmentId;
                try (PreparedStatement p = c.prepareStatement(
                        "SELECT equipment_id FROM transactions WHERE id = ? AND status = 'BORROWED'")) {
                    p.setInt(1, id);
                    try (ResultSet rs = p.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Only active (not yet returned) loans can be cancelled.");
                        equipmentId = rs.getInt(1);
                    }
                }
                try (PreparedStatement p = c.prepareStatement("DELETE FROM transactions WHERE id = ?")) {
                    p.setInt(1, id);
                    p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE equipment SET status = 'AVAILABLE' WHERE id = ? AND status = 'BORROWED'")) {
                    p.setInt(1, equipmentId);
                    p.executeUpdate();
                }
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    public int countOverdue() throws SQLException {
        return scalar("SELECT COUNT(*) FROM transactions WHERE status='BORROWED' AND due_date < CURDATE()");
    }

    public int countActive() throws SQLException {
        return scalar("SELECT COUNT(*) FROM transactions WHERE status='BORROWED'");
    }

    private int scalar(String sql) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement p = c.prepareStatement(sql);
             ResultSet rs = p.executeQuery()) {
            rs.next();
            return rs.getInt(1);
        }
    }
}
