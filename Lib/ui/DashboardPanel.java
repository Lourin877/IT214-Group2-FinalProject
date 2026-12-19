package ui;

import dao.*;
import java.awt.*;
import java.sql.SQLException;
import java.util.Map;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import model.*;
import util.UI;

public class DashboardPanel extends BasePanel {
    private final JPanel cardsPanel = new JPanel(new GridLayout(1, 6, 10, 0));
    private final DefaultTableModel model = UI.tableModel("ID", "Equipment", "Borrower", "Due Date", "Status");
    private final EquipmentDAO equipmentDAO = new EquipmentDAO();
    private final TransactionDAO txnDAO = new TransactionDAO();
    private final BorrowerDAO borrowerDAO = new BorrowerDAO();

    public DashboardPanel() {
        super("Dashboard");
        cardsPanel.setOpaque(false);
        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(cardsPanel, BorderLayout.NORTH);
        JPanel lower = new JPanel(new BorderLayout(0, 5));
        lower.setOpaque(false);
        JLabel l = new JLabel("Overdue loans");
        l.setFont(l.getFont().deriveFont(Font.BOLD, 15f));
        lower.add(l, BorderLayout.NORTH);
        lower.add(new JScrollPane(UI.table(model)), BorderLayout.CENTER);
        center.add(lower, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        try {
            Map<EquipmentStatus, Integer> c = equipmentDAO.countByStatus();
            int total = c.values().stream().mapToInt(Integer::intValue).sum();
            cardsPanel.removeAll();
            cardsPanel.add(card("Total Equipment", total));
            cardsPanel.add(card("Available", c.get(EquipmentStatus.AVAILABLE)));
            cardsPanel.add(card("Borrowed", c.get(EquipmentStatus.BORROWED)));
            cardsPanel.add(card("Overdue", txnDAO.countOverdue()));
            cardsPanel.add(card("Maintenance / Damaged / Lost",
                    c.get(EquipmentStatus.MAINTENANCE) + c.get(EquipmentStatus.DAMAGED) + c.get(EquipmentStatus.LOST)));
            cardsPanel.add(card("Borrowers", borrowerDAO.count()));
            cardsPanel.revalidate();
            cardsPanel.repaint();
            model.setRowCount(0);
            for (BorrowTransaction t : txnDAO.search("", "OVERDUE"))
                model.addRow(new Object[] { t.getId(), t.getEquipmentLabel(), t.getBorrowerLabel(), t.getDueDate(),
                        t.getStatus() });
        } catch (SQLException ex) {
            UI.dbError(this, ex);
        }
    }

    private JPanel card(String label, int value) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(Color.WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 215, 225)),
                BorderFactory.createEmptyBorder(12, 12, 12, 12)));
        JLabel v = new JLabel(String.valueOf(value), SwingConstants.CENTER);
        v.setFont(v.getFont().deriveFont(Font.BOLD, 30f));
        v.setForeground(UI.PRIMARY);
        JLabel t = new JLabel("<html><center>" + label + "</center></html>", SwingConstants.CENTER);
        p.add(v, BorderLayout.CENTER);
        p.add(t, BorderLayout.SOUTH);
        return p;
    }
}
