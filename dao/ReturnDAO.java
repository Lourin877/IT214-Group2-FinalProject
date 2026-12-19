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

    /** Locks a return and its equipment while checking its current state. */
    private ReturnState lockReturn(Connection c, int id) throws SQLException {
        String sql = "SELECT r.transaction_id, t.equipment_id, t.status AS loan_status, "
                   + "r.condition_on_return, e.status AS equipment_status "
                   + "FROM returns r JOIN transactions t ON t.id = r.transaction_id "
                   + "JOIN equipment e ON e.id = t.equipment_id WHERE r.id = ? FOR UPDATE";
        try (PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, id);
            try (ResultSet rs = p.executeQuery()) {
                if (!rs.next()) throw new SQLException("Return record not found.");
                if (!"RETURNED".equals(rs.getString("loan_status")))
                    throw new SQLException("The original loan is not marked as returned.");
                ReturnState state = new ReturnState();
                state.transactionId = rs.getInt("transaction_id");
                state.equipmentId = rs.getInt("equipment_id");
                state.condition = ReturnCondition.valueOf(rs.getString("condition_on_return"));
                state.status = EquipmentStatus.valueOf(rs.getString("equipment_status"));
                return state;
            }
        }
    }

    private static class ReturnState {
        int transactionId;
        int equipmentId;
        ReturnCondition condition;
        EquipmentStatus status;
    }

    /** Checks both later loans and any other active loan for this equipment. */
    private boolean hasNewerOrActiveLoan(Connection c, ReturnState state) throws SQLException {
        String sql = "SELECT id FROM transactions WHERE equipment_id = ? AND id <> ? "
                   + "AND (id > ? OR status = 'BORROWED') LIMIT 1 FOR UPDATE";
        try (PreparedStatement p = c.prepareStatement(sql)) {
            p.setInt(1, state.equipmentId);
            p.setInt(2, state.transactionId);
            p.setInt(3, state.transactionId);
            try (ResultSet rs = p.executeQuery()) {
                return rs.next();
            }
        }
    }

    /** Keeps historical corrections separate from the equipment's current status. */
    @Override
    public void update(ReturnRecord r) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                ReturnState state = lockReturn(c, r.getId());
                boolean newerLoan = hasNewerOrActiveLoan(c, state);
                boolean statusMatchesReturn = state.status == state.condition.toEquipmentStatus();

                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE returns SET condition_on_return = ?, remarks = ? WHERE id = ?")) {
                    p.setString(1, r.getCondition().name());
                    p.setString(2, r.getRemarks());
                    p.setInt(3, r.getId());
                    p.executeUpdate();
                }

                // Only the latest return may change current status, and never
                // overwrite a status already changed by another operation.
                if (!newerLoan && statusMatchesReturn) {
                    try (PreparedStatement p = c.prepareStatement(
                            "UPDATE equipment SET status = ? WHERE id = ?")) {
                        p.setString(1, r.getCondition().toEquipmentStatus().name());
                        p.setInt(2, state.equipmentId);
                        p.executeUpdate();
                    }
                }
                c.commit();
            } catch (SQLException ex) {
                c.rollback();
                throw ex;
            }
        }
    }

    /** Undoes only the latest return if the equipment has not changed since then. */
    @Override
    public void delete(int id) throws SQLException {
        try (Connection c = DBConnection.getConnection()) {
            c.setAutoCommit(false);
            try {
                ReturnState state = lockReturn(c, id);
                if (hasNewerOrActiveLoan(c, state))
                    throw new SQLException("Cannot undo: this equipment has been borrowed again.");
                if (state.status != state.condition.toEquipmentStatus())
                    throw new SQLException("Cannot undo: equipment status has changed since the return.");

                try (PreparedStatement p = c.prepareStatement("DELETE FROM returns WHERE id = ?")) {
                    p.setInt(1, id);
                    p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE transactions SET status = 'BORROWED' WHERE id = ?")) {
                    p.setInt(1, state.transactionId);
                    p.executeUpdate();
                }
                try (PreparedStatement p = c.prepareStatement(
                        "UPDATE equipment SET status = 'BORROWED' WHERE id = ?")) {
                    p.setInt(1, state.equipmentId);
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
