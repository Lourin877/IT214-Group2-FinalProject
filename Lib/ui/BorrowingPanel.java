package ui;

import dao.*;
import java.awt.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.*;
import util.*;

public class BorrowingPanel extends BasePanel {
    private final TransactionDAO dao = new TransactionDAO();
    private final EquipmentDAO equipmentDAO = new EquipmentDAO();
    private final BorrowerDAO borrowerDAO = new BorrowerDAO();
    private final JComboBox<Equipment> cbEquipment = new JComboBox<>();
    private final JComboBox<Borrower> cbBorrower = new JComboBox<>();
    private final JTextField tfDue = new JTextField(14), tfPurpose = new JTextField(14), tfSearch = new JTextField(14);
    private final JLabel lblBorrowDate = new JLabel(LocalDate.now().toString());
    private final JComboBox<String> cbFilter = new JComboBox<>(new String[] { "ALL", "ACTIVE", "OVERDUE", "RETURNED" });
    private final DefaultTableModel model = UI.tableModel(
            "ID", "Equipment", "Borrower", "Borrow Date", "Due Date", "Status", "Purpose");
    private final JTable table = UI.table(model);
    private List<BorrowTransaction> current = new ArrayList<>();
    private BorrowTransaction selected;
    private boolean loading;

    public BorrowingPanel() {
        super("Borrowing Transactions");
        JPanel form = new JPanel(new GridBagLayout());
        UI.field(form, 0, 0, "Equipment (available) *", cbEquipment);
        UI.field(form, 1, 0, "Borrower *", cbBorrower);
        UI.field(form, 0, 1, "Borrow Date", lblBorrowDate);
        UI.field(form, 1, 1, "Due Date (yyyy-MM-dd) *", tfDue);
        UI.field(form, 0, 2, "Purpose *", tfPurpose);

        JButton borrow = UI.button("Borrow"), upd = UI.button("Update Schedule"),
                cancel = UI.button("Cancel Entry"), clr = UI.button("Clear");
        borrow.addActionListener(e -> borrow());
        upd.addActionListener(e -> update());
        cancel.addActionListener(e -> cancelEntry());
        clr.addActionListener(e -> clearForm());

        cbEquipment.addActionListener(e -> {
            Equipment eq = (Equipment) cbEquipment.getSelectedItem();
            if (!loading && eq != null && selected == null)
                tfDue.setText(LocalDate.now().plusDays(eq.getMaxLoanDays()).toString());
        });

        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton go = UI.button("Search");
        go.addActionListener(e -> loadTable());
        tfSearch.addActionListener(e -> loadTable());
        search.add(new JLabel("Search:"));
        search.add(tfSearch);
        search.add(new JLabel("Show:"));
        search.add(cbFilter);
        search.add(go);

        layoutScreen(form, buttonRow(borrow, upd, cancel, clr), search, table);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting())
                pick();
        });
    }

    @Override
    public void refresh() {
        loading = true;
        try {
            cbEquipment.removeAllItems();
            for (Equipment e : equipmentDAO.findAvailable())
                cbEquipment.addItem(e);
            cbBorrower.removeAllItems();
            for (Borrower b : borrowerDAO.readAll())
                cbBorrower.addItem(b);
        } catch (SQLException ex) {
            UI.dbError(this, ex);
        }
        loading = false;
        lblBorrowDate.setText(LocalDate.now().toString());
        Equipment eq = (Equipment) cbEquipment.getSelectedItem();
        if (eq != null && tfDue.getText().isEmpty())
            tfDue.setText(LocalDate.now().plusDays(eq.getMaxLoanDays()).toString());
        loadTable();
    }

    private void loadTable() {
        try {
            current = dao.search(tfSearch.getText().trim(), (String) cbFilter.getSelectedItem());
            model.setRowCount(0);
            for (BorrowTransaction t : current)
                model.addRow(new Object[] { t.getId(), t.getEquipmentLabel(), t.getBorrowerLabel(),
                        t.getBorrowDate(), t.getDueDate(), t.getStatus(), t.getPurpose() });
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
        for (BorrowTransaction t : current)
            if (t.getId() == id) {
                selected = t;
                tfDue.setText(t.getDueDate().toString());
                tfPurpose.setText(t.getPurpose());
                lblBorrowDate.setText(t.getBorrowDate().toString());
            }
    }

    private LocalDate parseDue() {
        try {
            return LocalDate.parse(tfDue.getText().trim());
        } catch (DateTimeParseException ex) {
            UI.error(this, "Due date must use the format yyyy-MM-dd (e.g. 2026-12-15).");
            return null;
        }
    }

    private void borrow() {
        Equipment eq = (Equipment) cbEquipment.getSelectedItem();
        Borrower b = (Borrower) cbBorrower.getSelectedItem();
        String purpose = tfPurpose.getText().trim();
        if (eq == null || b == null) {
            UI.error(this, "Select an available equipment and a borrower.");
            return;
        }
        if (purpose.isEmpty()) {
            UI.error(this, "Purpose is required.");
            return;
        }
        LocalDate due = parseDue();
        if (due == null)
            return;
        LocalDate today = LocalDate.now();
        if (due.isBefore(today)) {
            UI.error(this, "Due date cannot be in the past.");
            return;
        }
        if (due.isAfter(today.plusDays(eq.getMaxLoanDays()))) {
            UI.error(this, "The maximum loan period for this equipment is " + eq.getMaxLoanDays() + " day(s).");
            return;
        }
        if (!UI.confirm(this, "Lend " + eq + " to " + b + " until " + due + "?"))
            return;
        BorrowTransaction t = new BorrowTransaction();
        t.setEquipmentId(eq.getId());
        t.setBorrowerId(b.getId());
        t.setProcessedBy(Session.get().getId());
        t.setBorrowDate(today);
        t.setDueDate(due);
        t.setPurpose(purpose);
        try {
            dao.create(t);
            UI.info(this, "Borrowing recorded successfully.");
            clearForm();
            refresh();
        } catch (SQLException ex) {
            UI.dbError(this, ex);
            refresh();
        }
    }

    private void update() {
        if (selected == null) {
            UI.error(this, "Select a loan in the table first.");
            return;
        }
        String purpose = tfPurpose.getText().trim();
        LocalDate due = parseDue();
        if (due == null)
            return;
        if (purpose.isEmpty()) {
            UI.error(this, "Purpose is required.");
            return;
        }
        if (due.isBefore(selected.getBorrowDate())) {
            UI.error(this, "Due date cannot be before the borrow date.");
            return;
        }
        if (!UI.confirm(this, "Update the schedule of loan #" + selected.getId() + "?"))
            return;
        selected.setDueDate(due);
        selected.setPurpose(purpose);
        try {
            dao.update(selected);
            UI.info(this, "Loan updated successfully.");
            clearForm();
            refresh();
        } catch (SQLException ex) {
            UI.dbError(this, ex);
        }
    }

    private void cancelEntry() {
        if (selected == null) {
            UI.error(this, "Select a loan in the table first.");
            return;
        }
        if (!UI.confirm(this, "Cancel loan #" + selected.getId() + "? The equipment becomes available again."))
            return;
        try {
            dao.delete(selected.getId());
            UI.info(this, "Loan entry cancelled.");
            clearForm();
            refresh();
        } catch (SQLException ex) {
            UI.dbError(this, ex);
        }
    }

    private void clearForm() {
        tfPurpose.setText("");
        tfDue.setText("");
        table.clearSelection();
        selected = null;
    }
}
