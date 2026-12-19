package ui;

import dao.BorrowerDAO;
import java.awt.*;
import java.sql.SQLException;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.Borrower;
import util.*;

public class BorrowerPanel extends BasePanel {
    private final BorrowerDAO dao = new BorrowerDAO();
    private final JTextField tfNo = new JTextField(14), tfName = new JTextField(14), tfDept = new JTextField(14),
            tfContact = new JTextField(14), tfEmail = new JTextField(14), tfSearch = new JTextField(14);
    private final JComboBox<String> cbType = new JComboBox<>(new String[] { "STUDENT", "TEACHER", "STAFF" });
    private final DefaultTableModel model = UI.tableModel(
            "ID", "Borrower No.", "Full Name", "Type", "Department", "Contact", "Email");
    private final JTable table = UI.table(model);
    private List<Borrower> current = new ArrayList<>();
    private Borrower selected;

    public BorrowerPanel() {
        super("Borrower Management");
        JPanel form = new JPanel(new GridBagLayout());
        UI.field(form, 0, 0, "Borrower No. *", tfNo);
        UI.field(form, 1, 0, "Full Name *", tfName);
        UI.field(form, 0, 1, "Type *", cbType);
        UI.field(form, 1, 1, "Department", tfDept);
        UI.field(form, 0, 2, "Contact No.", tfContact);
        UI.field(form, 1, 2, "Email", tfEmail);

        JButton add = UI.button("Add"), upd = UI.button("Update"), del = UI.button("Delete"), clr = UI.button("Clear");
        add.addActionListener(e -> add());
        upd.addActionListener(e -> update());
        del.addActionListener(e -> delete());
        clr.addActionListener(e -> clearForm());

        JPanel search = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        JButton go = UI.button("Search");
        go.addActionListener(e -> load());
        tfSearch.addActionListener(e -> load());
        search.add(new JLabel("Search:"));
        search.add(tfSearch);
        search.add(go);

        layoutScreen(form, buttonRow(add, upd, del, clr), search, table);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting())
                pick();
        });
    }

    @Override
    public void refresh() {
        load();
    }

    private void load() {
        try {
            current = dao.search(tfSearch.getText().trim());
            model.setRowCount(0);
            for (Borrower b : current)
                model.addRow(new Object[] { b.getId(), b.getBorrowerNo(), b.getFullName(), b.getTypeLabel(),
                        b.getDepartment(), b.getContact(), b.getEmail() });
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
        for (Borrower b : current) {
            if (b.getId() == id) {
                selected = b;
                tfNo.setText(b.getBorrowerNo());
                tfName.setText(b.getFullName());
                cbType.setSelectedItem(b.getType());
                tfDept.setText(b.getDepartment());
                tfContact.setText(b.getContact());
                tfEmail.setText(b.getEmail());
            }
        }
    }

    private Borrower readForm() {
        String no = tfNo.getText().trim(), name = tfName.getText().trim();
        String contact = tfContact.getText().trim(), email = tfEmail.getText().trim();
        if (no.isEmpty() || name.isEmpty()) {
            UI.error(this, "Borrower number and full name are required.");
            return null;
        }
        if (!contact.isEmpty() && !contact.matches("[0-9+\\-]{7,20}")) {
            UI.error(this, "Contact number must contain 7-20 digits (numbers, + or - only).");
            return null;
        }
        if (!email.isEmpty() && !email.matches("^[\\w.+-]+@[\\w-]+(\\.[\\w-]+)+$")) {
            UI.error(this, "Please enter a valid email address.");
            return null;
        }
        Borrower b = new Borrower();
        b.setBorrowerNo(no);
        b.setFullName(name);
        b.setType((String) cbType.getSelectedItem());
        b.setDepartment(tfDept.getText().trim());
        b.setContact(contact);
        b.setEmail(email);
        return b;
    }

    private void add() {
        Borrower b = readForm();
        if (b == null)
            return;
        try {
            dao.create(b);
            UI.info(this, "Borrower added successfully.");
            clearForm();
            load();
        } catch (SQLException ex) {
            UI.dbError(this, ex);
        }
    }

    private void update() {
        if (selected == null) {
            UI.error(this, "Select a borrower first.");
            return;
        }
        Borrower b = readForm();
        if (b == null || !UI.confirm(this, "Update this borrower record?"))
            return;
        b.setId(selected.getId());
        try {
            dao.update(b);
            UI.info(this, "Borrower updated successfully.");
            clearForm();
            load();
        } catch (SQLException ex) {
            UI.dbError(this, ex);
        }
    }

    private void delete() {
        if (!Session.isAdmin()) {
            UI.error(this, "Only administrators can delete records.");
            return;
        }
        if (selected == null) {
            UI.error(this, "Select a borrower first.");
            return;
        }
        if (!UI.confirm(this, "Delete " + selected + "? This cannot be undone."))
            return;
        try {
            dao.delete(selected.getId());
            UI.info(this, "Borrower deleted.");
            clearForm();
            load();
        } catch (SQLException ex) {
            UI.dbError(this, ex);
        }
    }

    private void clearForm() {
        tfNo.setText("");
        tfName.setText("");
        tfDept.setText("");
        tfContact.setText("");
        tfEmail.setText("");
        table.clearSelection();
        selected = null;
    }
}
