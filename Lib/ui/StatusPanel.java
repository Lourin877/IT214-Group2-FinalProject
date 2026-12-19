package ui;

import dao.EquipmentDAO;
import java.awt.*;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.*;
import java.util.List;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.*;
import util.UI;

public class StatusPanel extends BasePanel {
    private final EquipmentDAO dao = new EquipmentDAO();
    private final JLabel summary = new JLabel();
    private final JComboBox<String> cbFilter = new JComboBox<>();
    private final DefaultTableModel model = UI.tableModel(
            "ID", "Asset Tag", "Name", "Category", "Status", "Condition Notes");
    private final JTable table = UI.table(model);
    private List<Equipment> current = new ArrayList<>();

    public StatusPanel() {
        super("Equipment Status Monitoring");
        summary.setFont(summary.getFont().deriveFont(Font.BOLD, 14f));
        cbFilter.addItem("ALL");
        for (EquipmentStatus s : EquipmentStatus.values())
            cbFilter.addItem(s.name());
        cbFilter.addActionListener(e -> load());

        JButton avail = UI.button("Mark Available"), maint = UI.button("Send to Maintenance"),
                export = UI.button("Export Report (CSV)");
        avail.addActionListener(e -> setStatus(EquipmentStatus.AVAILABLE));
        maint.addActionListener(e -> setStatus(EquipmentStatus.MAINTENANCE));
        export.addActionListener(e -> exportCsv());

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(summary, BorderLayout.NORTH);
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        bar.setOpaque(false);
        bar.add(new JLabel("Filter:"));
        bar.add(cbFilter);
        bar.add(avail);
        bar.add(maint);
        bar.add(export);
        top.add(bar, BorderLayout.SOUTH);

        JPanel center = new JPanel(new BorderLayout(0, 8));
        center.setOpaque(false);
        center.add(top, BorderLayout.NORTH);
        center.add(new JScrollPane(table), BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            Map<EquipmentStatus, Integer> c = dao.countByStatus();
            StringBuilder sb = new StringBuilder();
            for (EquipmentStatus s : EquipmentStatus.values())
                sb.append(s).append(": ").append(c.get(s)).append("    ");
            summary.setText(sb.toString());
        } catch (SQLException ex) {
            UI.dbError(this, ex);
        }
        load();
    }

    private void load() {
        try {
            String f = (String) cbFilter.getSelectedItem();
            if (f == null)
                return;
            current = dao.search("", "ALL".equals(f) ? null : EquipmentStatus.valueOf(f));
            model.setRowCount(0);
            for (Equipment e : current)
                model.addRow(new Object[] { e.getId(), e.getAssetTag(), e.getName(), e.getCategoryName(),
                        e.getStatus(), e.getConditionNote() });
        } catch (SQLException ex) {
            UI.dbError(this, ex);
        }
    }

    private void setStatus(EquipmentStatus status) {
        int r = table.getSelectedRow();
        if (r < 0) {
            UI.error(this, "Select an equipment row first.");
            return;
        }
        int id = (int) model.getValueAt(table.convertRowIndexToModel(r), 0);
        String tag = String.valueOf(model.getValueAt(table.convertRowIndexToModel(r), 1));
        if (!UI.confirm(this, "Set " + tag + " to " + status + "?"))
            return;
        try {
            if (dao.updateStatus(id, status)) {
                UI.info(this, "Status updated.");
                refresh();
            } else {
                UI.error(this, "This equipment is currently borrowed. Process its return first.");
            }
        } catch (SQLException ex) {
            UI.dbError(this, ex);
        }
    }

    private void exportCsv() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("equipment_status_report.csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION)
            return;
        try (PrintWriter w = new PrintWriter(fc.getSelectedFile(), StandardCharsets.UTF_8)) {
            w.println("Asset Tag,Name,Category,Brand,Status,Condition Notes,Max Loan Days");
            for (Equipment e : current)
                w.println(String.join(",", q(e.getAssetTag()), q(e.getName()), q(e.getCategoryName()), q(e.getBrand()),
                        q(e.getStatus().name()), q(e.getConditionNote()), String.valueOf(e.getMaxLoanDays())));
            UI.info(this, "Report saved to " + fc.getSelectedFile().getName());
        } catch (IOException ex) {
            UI.error(this, "Could not save the report: " + ex.getMessage());
        }
    }

    private String q(String s) {
        return "\"" + (s == null ? "" : s.replace("\"", "\"\"")) + "\"";
    }
}
