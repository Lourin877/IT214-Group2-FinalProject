package ui;

import dao.*;
import java.awt.*;
import java.sql.SQLException;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.*;
import util.*;

public class EquipmentPanel extends BasePanel {
    private final EquipmentDAO dao = new EquipmentDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();
    private final JTextField tfTag = new JTextField(14), tfName = new JTextField(14),
            tfBrand = new JTextField(14), tfNote = new JTextField(14), tfSearch = new JTextField(14);
    private final JComboBox<Category> cbCategory = new JComboBox<>();
    private final JComboBox<String> cbFilter = new JComboBox<>(statusOptions());
    private final DefaultTableModel model = UI.tableModel(
            "ID", "Asset Tag", "Name", "Category", "Brand", "Status", "Condition Notes", "Max Loan (days)");
    private final JTable table = UI.table(model);
    private List<Equipment> current = new ArrayList<>();
    private Equipment selected;

    public EquipmentPanel() {
        super("Equipment Management");
        JPanel form = new JPanel(new GridBagLayout());
        UI.field(form, 0, 0, "Asset Tag *", tfTag);
        UI.field(form, 1, 0, "Name *", tfName);
        UI.field(form, 0, 1, "Category *", cbCategory);
        UI.field(form, 1, 1, "Brand", tfBrand);
        UI.field(form, 0, 2, "Condition Notes", tfNote);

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
        search.add(new JLabel("Status:"));
        search.add(cbFilter);
        search.add(go);

        layoutScreen(form, buttonRow(add, upd, del, clr), search, table);
        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting())
                pick();
        });
    }

    private static String[] statusOptions() {
        String[] o = new String[EquipmentStatus.values().length + 1];
        o[0] = "ALL";
        for (int i = 0; i < EquipmentStatus.values().length; i++)
            o[i + 1] = EquipmentStatus.values()[i].name();
        return o;
    }

    @Override
    public void refresh() {
        try {
            Category sel = (Category) cbCategory.getSelectedItem();
            cbCategory.removeAllItems();
            for (Category c : categoryDAO.readAll())
                cbCategory.addItem(c);
            if (sel != null)
                for (int i = 0; i < cbCategory.getItemCount(); i++)
                    if (cbCategory.getItemAt(i).getId() == sel.getId())
                        cbCategory.setSelectedIndex(i);
        } catch (SQLException ex) {
            UI.dbError(this, ex);
        }
        load();
    }

    private void load() {
        try {
            String f = (String) cbFilter.getSelectedItem();
            current = dao.search(tfSearch.getText().trim(), "ALL".equals(f) ? null : EquipmentStatus.valueOf(f));
            model.setRowCount(0);
            for (Equipment e : current)
                model.addRow(new Object[] { e.getId(), e.getAssetTag(), e.getName(), e.getCategoryName(), e.getBrand(),
                        e.getStatus(), e.getConditionNote(), e.getMaxLoanDays() });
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
        for (Equipment e : current) {
            if (e.getId() == id) {
                selected = e;
                tfTag.setText(e.getAssetTag());
                tfName.setText(e.getName());
                tfBrand.setText(e.getBrand());
                tfNote.setText(e.getConditionNote());
                for (int i = 0; i < cbCategory.getItemCount(); i++)
                    if (cbCategory.getItemAt(i).getId() == e.getCategoryId())
                        cbCategory.setSelectedIndex(i);
            }
        }
    }

    private Equipment readForm() {
        String tag = tfTag.getText().trim(), name = tfName.getText().trim();
        Category cat = (Category) cbCategory.getSelectedItem();
        if (tag.isEmpty() || name.isEmpty() || cat == null) {
            UI.error(this, "Asset tag, name and category are required.");
            return null;
        }
        if (tag.length() > 30 || name.length() > 100) {
            UI.error(this, "Asset tag (max 30) or name (max 100) is too long.");
            return null;
        }
        Equipment e = EquipmentFactory.create(cat.getName());
        e.setAssetTag(tag);
        e.setName(name);
        e.setCategoryId(cat.getId());
        e.setBrand(tfBrand.getText().trim());
        e.setConditionNote(tfNote.getText().trim());
        return e;
    }

    private void add() {
        Equipment e = readForm();
        if (e == null)
            return;
        try {
            dao.create(e);
            UI.info(this, "Equipment added successfully.");
            clearForm();
            load();
        } catch (SQLException ex) {
            UI.dbError(this, ex);
        }
    }

    private void update() {
        if (selected == null) {
            UI.error(this, "Select an equipment record first.");
            return;
        }
        Equipment e = readForm();
        if (e == null || !UI.confirm(this, "Update this equipment record?"))
            return;
        e.setId(selected.getId());
        try {
            dao.update(e);
            UI.info(this, "Equipment updated successfully.");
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
            UI.error(this, "Select an equipment record first.");
            return;
        }
        if (!UI.confirm(this, "Delete " + selected + "? This cannot be undone."))
            return;
        try {
            dao.delete(selected.getId());
            UI.info(this, "Equipment deleted.");
            clearForm();
            load();
        } catch (SQLException ex) {
            UI.dbError(this, ex);
        }
    }

    private void clearForm() {
        tfTag.setText("");
        tfName.setText("");
        tfBrand.setText("");
        tfNote.setText("");
        table.clearSelection();
        selected = null;
    }
}
