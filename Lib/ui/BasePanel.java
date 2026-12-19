package ui;

import java.awt.*;
import javax.swing.*;
import util.UI;

public abstract class BasePanel extends JPanel {
    protected BasePanel(String title) {
        setLayout(new BorderLayout(10, 10));
        setBackground(UI.BG);
        setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        JLabel l = new JLabel(title);
        l.setFont(l.getFont().deriveFont(Font.BOLD, 22f));
        l.setForeground(UI.PRIMARY);
        add(l, BorderLayout.NORTH);
    }

    public abstract void refresh();

    protected void layoutScreen(JPanel form, JPanel buttons, JPanel searchBar, JTable table) {
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        form.setOpaque(false);
        buttons.setOpaque(false);
        top.add(form, BorderLayout.CENTER);
        top.add(buttons, BorderLayout.SOUTH);
        JPanel center = new JPanel(new BorderLayout(0, 6));
        center.setOpaque(false);
        searchBar.setOpaque(false);
        center.add(top, BorderLayout.NORTH);
        JPanel lower = new JPanel(new BorderLayout(0, 6));
        lower.setOpaque(false);
        lower.add(searchBar, BorderLayout.NORTH);
        lower.add(new JScrollPane(table), BorderLayout.CENTER);
        center.add(lower, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
    }

    protected JPanel buttonRow(JButton... buttons) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 6));
        for (JButton b : buttons)
            p.add(b);
        return p;
    }
}
