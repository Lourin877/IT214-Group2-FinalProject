package ui;

import dao.UserDAO;
import java.awt.*;
import java.sql.SQLException;
import javax.swing.*;
import model.User;
import util.Session;
import util.UI;

public class LoginFrame extends JFrame {
    private final JTextField tfUser = new JTextField(16);
    private final JPasswordField pfPass = new JPasswordField(16);

    public LoginFrame() {
        super("School Equipment Borrowing System - Login");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        JPanel root = new JPanel(new GridBagLayout());
        root.setBackground(UI.BG);
        JPanel card = new JPanel(new GridBagLayout());
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(210, 215, 225)),
                BorderFactory.createEmptyBorder(25, 30, 25, 30)));
        JLabel title = new JLabel("Equipment Borrowing System");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 20f));
        title.setForeground(UI.PRIMARY);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(6, 4, 6, 4);
        g.gridx = 0;
        g.gridy = 0;
        g.gridwidth = 2;
        card.add(title, g);
        g.gridwidth = 1;
        g.gridy = 1;
        card.add(new JLabel("Username"), g);
        g.gridx = 1;
        card.add(tfUser, g);
        g.gridx = 0;
        g.gridy = 2;
        card.add(new JLabel("Password"), g);
        g.gridx = 1;
        card.add(pfPass, g);
        JButton btn = UI.button("Login");
        g.gridx = 0;
        g.gridy = 3;
        g.gridwidth = 2;
        g.fill = GridBagConstraints.HORIZONTAL;
        card.add(btn, g);
        root.add(card);
        setContentPane(root);
        getRootPane().setDefaultButton(btn);
        btn.addActionListener(e -> login());
        pack();
        setSize(430, 320);
        setLocationRelativeTo(null);
    }

    private void login() {
        String u = tfUser.getText().trim();
        String p = new String(pfPass.getPassword());
        if (u.isEmpty() || p.isEmpty()) {
            UI.error(this, "Username and password are required.");
            return;
        }
        try {
            User user = new UserDAO().authenticate(u, p);
            if (user == null) {
                UI.error(this, "Invalid username or password.");
                return;
            }
            Session.login(user);
            dispose();
            new MainFrame().setVisible(true);
        } catch (SQLException ex) {
            UI.error(this, "Cannot connect to the database. Make sure MySQL is running and equipment_db is imported.\n"
                    + ex.getMessage());
        }
    }
}
