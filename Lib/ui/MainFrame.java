package ui;

import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.swing.*;
import util.Session;
import util.UI;

public class MainFrame extends JFrame {
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, BasePanel> panels = new LinkedHashMap<>();

    public MainFrame() {
        super("School Equipment Borrowing System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1150, 720);
        setLocationRelativeTo(null);

        panels.put("Dashboard", new DashboardPanel());
        panels.put("Equipment", new EquipmentPanel());
        panels.put("Borrowers", new BorrowerPanel());
        panels.put("Borrowing", new BorrowingPanel());
        panels.put("Returns", new ReturnPanel());
        panels.put("Equipment Status", new StatusPanel());

        JPanel side = new JPanel();
        side.setLayout(new BoxLayout(side, BoxLayout.Y_AXIS));
        side.setBackground(UI.PRIMARY);
        side.setBorder(BorderFactory.createEmptyBorder(15, 10, 15, 10));
        JLabel who = new JLabel(
                "<html><b>" + Session.get().getFullName() + "</b><br>" + Session.get().getRole() + "</html>");
        who.setForeground(Color.WHITE);
        side.add(who);
        side.add(Box.createVerticalStrut(20));

        for (Map.Entry<String, BasePanel> e : panels.entrySet()) {
            content.add(e.getValue(), e.getKey());
            JButton b = navButton(e.getKey());
            b.addActionListener(a -> show(e.getKey()));
            side.add(b);
            side.add(Box.createVerticalStrut(6));
        }
        side.add(Box.createVerticalGlue());
        JButton out = navButton("Logout");
        out.addActionListener(a -> logout());
        side.add(out);

        add(side, BorderLayout.WEST);
        add(content, BorderLayout.CENTER);
        show("Dashboard");
    }

    private JButton navButton(String text) {
        JButton b = new JButton(text);
        b.setMaximumSize(new Dimension(170, 38));
        b.setPreferredSize(new Dimension(170, 38));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setBackground(new Color(50, 90, 150));
        b.setForeground(Color.WHITE);
        b.setFocusPainted(false);
        b.setOpaque(true);
        b.setBorderPainted(false);
        return b;
    }

    private void show(String name) {
        panels.get(name).refresh();
        cards.show(content, name);
    }

    private void logout() {
        if (UI.confirm(this, "Log out now?")) {
            Session.logout();
            dispose();
            new LoginFrame().setVisible(true);
        }
    }
}
