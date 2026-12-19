package ui;

import dao.*;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.*;
import util.*;

public class ReturnPanel extends BasePanel {
    private final ReturnDAO dao = new ReturnDAO();
    private final TransactionDAO txnDAO = new TransactionDAO();
    private final JComboBox<BorrowTransaction> cbLoan = new JComboBox<>();
    private final JComboBox<ReturnCondition> cbCondition = new JComboBox<>(ReturnCondition.values());
    private final JTextField tfRemarks = new JTextField(20), tfSearch = new JTextField(14);
    private final JLabel lblDate = new JLabel(LocalDate.now().toString());
    private final DefaultTableModel model = UI.tableModel(
            "ID", "Equipment", "Borrower", "Due Date", "Return Date", "Days Late", "Condition", "Remarks",
            "Received By");
    private final JTable table = UI.table(model);
    private List<ReturnRecord> current = new ArrayList<>();
    private ReturnRecord selected;

    public ReturnPanel() {
        super("Equipment Returns");
        JPanel form = new JPanel(new GridBagLayout());
        UI.field(form, 0, 0, "Active Loan *", cbLoan);
        UI.field(form, 1, 0, "Return Date", lblDate);
        UI.field(form, 0, 1, "Condition on Return *", cbCondition);
        UI.field(form, 1, 1, "Remarks", tfRemarks);

        JButton ret = UI.button("Process Return"), upd = UI.button("Update Selected Return"),
                undo = UI.button("Undo Return"), clr = UI.button("Clear");
        ret.addActionListener(e -> processReturn());
        upd.addActionListener(e -> update());
        undo.addActionListener(e -> undo());
        clr.addActionListener(e -> clearForm());

        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton go = UI.button("Search");
        go.addActionListener(e -> loadTable());
        tfSearch.addActionListener(e -> loadTable());
        search.add(new JLabel("Search:"));
        search.add(tfSearch);
        search.add(go);

        layoutScreen(form, buttonRow(ret, upd, undo, clr), search, table);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting())
                pick();
        });
    }

    @Override
    public void refresh() {
        try {
            cbLoan.removeAllItems();
            for (BorrowTransaction t : txnDAO.findActive())
                cbLoan.addItem(t);
        } catch (SQLException ex) {
            UI.dbError(this, ex);
        }
        lblDate.setText(LocalDate.now().toString());
        loadTable();
    }

    private void loadTable() {
        try {
            current = dao.search(tfSearch.getText().trim());
            model.setRowCount(0);
            for (ReturnRecord r : current)
                model.addRow(new Object[] { r.getId(), r.getEquipmentLabel(), r.getBorrowerLabel(), r.getDueDate(),
                        r.getReturnDate(), r.getDaysLate(), r.getCondition(), r.getRemarks(), r.getReceivedByName() });
            selected = null;
        } catch (SQLException ex) {
            UI.dbError(this, ex);
        }
    }

    private void pick() {
        int r = table.getSelectedRow();
        if (r < 0)
            return;
        int id = (int) model.getValueAt(table.convertRowIndexToModel(r), 0);
        for (ReturnRecord rec : current)
            if (rec.getId() == id) {
                selected = rec;
                cbCondition.setSelectedItem(rec.getCondition());
                tfRemarks.setText(rec.getRemarks());
            }
    }

    private boolean validRemarks(ReturnCondition c, String remarks) {
        if ((c == ReturnCondition.DAMAGED || c == ReturnCondition.LOST) && remarks.isEmpty()) {
            UI.error(this, "Please describe the damage or loss in the remarks.");
            return false;
        }
        return true;
    }

    private void processReturn() {
        BorrowTransaction t = (BorrowTransaction) cbLoan.getSelectedItem();
        if (t == null) {
            UI.error(this, "There is no active loan to return.");
            return;
        }
        ReturnCondition cond = (ReturnCondition) cbCondition.getSelectedItem();
        String remarks = tfRemarks.getText().trim();
        if (!validRemarks(cond, remarks))
            return;
        if (!UI.confirm(this, "Record return of " + t.getEquipmentLabel() + " as " + cond + "?"))
            return;
        ReturnRecord r = new ReturnRecord();
        r.setTransactionId(t.getId());
        r.setReturnDate(LocalDate.now());
        r.setCondition(cond);
        r.setRemarks(remarks);
        r.setReceivedBy(Session.get().getId());
        try {
            dao.create(r);
            UI.info(this, "Return recorded successfully. Equipment status updated.");
            clearForm();
            refresh();
        } catch (SQLException ex) {
            UI.dbError(this, ex);
            refresh();
        }
    }

    private void update() {
        if (selected == null) {
            UI.error(this, "Select a return record in the table first.");
            return;
        }
        ReturnCondition cond = (ReturnCondition) cbCondition.getSelectedItem();
        String remarks = tfRemarks.getText().trim();
        if (!validRemarks(cond, remarks) || !UI.confirm(this, "Update this return record?"))
            return;
        selected.setCondition(cond);
        selected.setRemarks(remarks);
        try {
            dao.update(selected);
            UI.info(this, "Return record updated.");
            clearForm();
            refresh();
        } catch (SQLException ex) {
            UI.dbError(this, ex);
        }
    }

    private void undo() {
        if (selected == null) {
            UI.error(this, "Select a return record in the table first.");
            return;
        }
        if (!UI.confirm(this, "Undo this return? The loan will become active again."))
            return;
        try {
            dao.delete(selected.getId());
            UI.info(this, "Return undone. The loan is active again.");
            clearForm();
            refresh();
        } catch (SQLException ex) {
            UI.dbError(this, ex);
        }
    }

    private void clearForm() {
        tfRemarks.setText("");
        cbCondition.setSelectedIndex(0);
        table.clearSelection();
        selected = null;
    }
}
