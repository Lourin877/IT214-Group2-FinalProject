package util;

import java.awt.*;  

import java.sql.SQLException;

import java.sql.SQLIntegrityConstraintViolationException;

import javax.swing.*;

import javax.swing.table.*;

public final class UI {
    public static final Color PRIMARY = new Color(30, 64, 120);
    public static final Color BG = new Color(245, 247, 250);

    private UI() { }

    public static JButton button(String text) {
        JButton b = new JButton(text);
        b.setBackground(PRIMARY);
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBorderPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    public static DefaultTableModel tableModel(String... cols) {
        return new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    public static JTable table(DefaultTableModel m) {
        JTable t = new JTable(m);
        t.setRowHeight(24);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setAutoCreateRowSorter(true);
        t.getTableHeader().setReorderingAllowed(false);
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel,
                                                                     boolean foc, int row, int col) {
                Component c = super.getTableCellRendererComponent(tb, v, sel, foc, row, col);
                c.setForeground(sel ? tb.getSelectionForeground() : tb.getForeground());
                int sc = -1;
                for (int i = 0; i < tb.getColumnCount(); i++)
                    if ("Status".equals(tb.getColumnName(i))) sc = i;
                if (sc >= 0 && !sel) {
                    String s = String.valueOf(tb.getValueAt(row, sc));
                    if (s.equals("OVERDUE") || s.equals("LOST") || s.equals("DAMAGED"))
                        c.setForeground(new Color(180, 30, 30));
                }
                return c;
            }
        });
        return t;
    }

    public static void field(JPanel form, int col, int row, String label, JComponent comp) {
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 6, 4, 6);
        g.anchor = GridBagConstraints.WEST;
        g.gridx = col * 2; g.gridy = row;
        form.add(new JLabel(label), g);
        g.gridx = col * 2 + 1; g.weightx = 1; g.fill = GridBagConstraints.HORIZONTAL;
        form.add(comp, g);
    }

    public static void info(Component p, String msg) {
        JOptionPane.showMessageDialog(p, msg, "Success", JOptionPane.INFORMATION_MESSAGE);
    }

    public static void error(Component p, String msg) {
        JOptionPane.showMessageDialog(p, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }

    public static boolean confirm(Component p, String msg) {
        return JOptionPane.showConfirmDialog(p, msg, "Confirm", JOptionPane.YES_NO_OPTION,
                JOptionPane.QUESTION_MESSAGE) == JOptionPane.YES_OPTION;
    }

    public static void dbError(Component p, SQLException e) {
        String m = e.getMessage() == null ? "" : e.getMessage();
        if (e instanceof SQLIntegrityConstraintViolationException) {
            if (m.contains("Duplicate")) error(p, "Duplicate record: that value already exists.");
            else error(p, "Operation not allowed: this record is linked to other records.");
        } else {
            error(p, "Database error: " + m);
        }
    }
}