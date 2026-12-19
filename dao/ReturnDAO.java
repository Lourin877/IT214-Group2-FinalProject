package dao;

import db.DBConnection;
import java.sql.*;
import java.util.*;
import model.*;

/** Returns. CREATE closes the loan and sets the equipment status from the return condition. */
public class ReturnDAO implements CrudDAO<ReturnRecord> {

    @Override
    public void create(ReturnRecord r) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE transactions SET status='RETURNED' WHERE id = ? AND status = 'BORROWED'")) {
                    p.setInt(1, r.getTransactionId());
                    if (p.executeUpdate() != 1) throw new SQLException("This loan has already been returned.");
                }
                try (PreparedStatement p = c.prepareStatement(
                        "INSERT INTO returns (transaction_id, return_date, condition_on_return, remarks, received_by) "
                      + "VALUES (?, ?, ?, ?, ?)")) {
                    p.setInt(1, r.getTransactionId());
                    p.setDate(2, java.sql.Date.valueOf(r.getReturnDate()));
                    p.setString(3, r.getCondition().name());
                    p.setString(4, r.getRemarks());
                    p.setInt(5, r.getReceivedBy());
                    p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE equipment SET status = ? WHERE id = "
                      + "(SELECT equipment_id FROM transactions WHERE id = ?)")) {
                    p.setString(1, r.getCondition().toEquipmentStatus().name());
                    p.setInt(2, r.getTransactionId());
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
    public List<ReturnRecord> readAll() throws SQLException { return search(""); }

    public List<ReturnRecord> search(String keyword) throws SQLException {
        String sql = "SELECT r.id, r.transaction_id, r.return_date, r.condition_on_return, r.remarks, r.received_by, "
                   + "t.due_date, u.full_name AS receiver, "
                   + "CONCAT(e.asset_tag, ' - ', e.name) AS equipment_label, "
                   + "CONCAT(b.borrower_no, ' - ', b.full_name) AS borrower_label "
                   + "FROM returns r JOIN transactions t ON t.id = r.transaction_id "
                   + "JOIN equipment e ON e.id = t.equipment_id JOIN borrowers b ON b.id = t.borrower_id "
                   + "JOIN users u ON u.id = r.received_by "
                   + "WHERE (e.asset_tag LIKE ? OR e.name LIKE ? OR b.full_name LIKE ? OR b.borrower_no LIKE ?) "
                   + "ORDER BY r.id DESC";
        List<ReturnRecord> list = new ArrayList<>();
        try (Connection c = DBConnection.getConnection(); PreparedStatement p = c.prepareStatement(sql)) {
            for (int i = 1; i <= 4; i++) p.setString(i, "%" + keyword + "%");
            try (ResultSet rs = p.executeQuery()) {
                while (rs.next()) {
                    ReturnRecord r = new ReturnRecord();
                    r.setId(rs.getInt("id"));
                    r.setTransactionId(rs.getInt("transaction_id"));
                    r.setReturnDate(rs.getDate("return_date").toLocalDate());
                    r.setDueDate(rs.getDate("due_date").toLocalDate());
                    r.setCondition(ReturnCondition.valueOf(rs.getString("condition_on_return")));
                    r.setRemarks(rs.getString("remarks"));
                    r.setReceivedBy(rs.getInt("received_by"));
                    r.setReceivedByName(rs.getString("receiver"));
                    r.setEquipmentLabel(rs.getString("equipment_label"));
                    r.setBorrowerLabel(rs.getString("borrower_label"));
                    list.add(r);
                }
            }
        }
        return list;
    }

    /** Corrects the recorded condition/remarks and re-syncs the equipment status. */
    @Override
    public void update(ReturnRecord r) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE returns SET condition_on_return = ?, remarks = ? WHERE id = ?")) {
                    p.setString(1, r.getCondition().name());
                    p.setString(2, r.getRemarks());
                    p.setInt(3, r.getId());
                    p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE equipment e JOIN transactions t ON t.equipment_id = e.id "
                      + "JOIN returns r ON r.transaction_id = t.id SET e.status = ? "
                      + "WHERE r.id = ? AND e.status IN ('AVAILABLE','DAMAGED','LOST')")) {
                    p.setString(1, r.getCondition().toEquipmentStatus().name());
                    p.setInt(2, r.getId());
                    p.executeUpdate();
                }
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    /** Undoes a return (data-entry mistake): the loan becomes active again. */
    @Override
    public void delete(int id) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                int txnId, equipmentId;
                try (PreparedStatement p = c.prepareStatement(
                        "SELECT r.transaction_id, t.equipment_id FROM returns r "
                      + "JOIN transactions t ON t.id = r.transaction_id WHERE r.id = ?")) {
                    p.setInt(1, id);
                    try (ResultSet rs = p.executeQuery()) {
                        if (!rs.next()) throw new SQLException("Return record not found.");
                        txnId = rs.getInt(1);
                        equipmentId = rs.getInt(2);
                    }
                }
                try (PreparedStatement p = c.prepareStatement(
                        "SELECT COUNT(*) FROM transactions WHERE equipment_id = ? AND status = 'BORROWED'")) {
                    p.setInt(1, equipmentId);
                    try (ResultSet rs = p.executeQuery()) {
                        rs.next();
                        if (rs.getInt(1) > 0)
                            throw new SQLException("Cannot undo: this equipment has been borrowed again.");
                    }
                }
                try (PreparedStatement p = c.prepareStatement("DELETE FROM returns WHERE id = ?")) {
                    p.setInt(1, id);
                    p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE transactions SET status = 'BORROWED' WHERE id = ?")) {
                    p.setInt(1, txnId);
                    p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE equipment SET status = 'BORROWED' WHERE id = ?")) {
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
}
