import java.awt.*;
import java.sql.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class Dashboard {
    public static void main(String[] args) {
        JTextField idField = new JTextField();
        JPasswordField pinField = new JPasswordField();
        Object[] form = {"Account ID:", idField, "PIN:", pinField};
        if (JOptionPane.showConfirmDialog(null, form, "Smart Bank Login",
                JOptionPane.OK_CANCEL_OPTION) != JOptionPane.OK_OPTION) return;

        try (Connection con = Account.connect();
             PreparedStatement ps = con.prepareStatement(
                     "SELECT name, balance FROM accounts WHERE id = ? AND pin_hash = SHA2(?, 256)")) {
            ps.setString(1, idField.getText().trim());
            ps.setString(2, new String(pinField.getPassword()));
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                show(con, idField.getText().trim(), rs.getString(1), rs.getDouble(2));
            } else {
                JOptionPane.showMessageDialog(null, "Wrong ID or PIN");
            }
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null, "Database error: " + e.getMessage());
        }
    }

    private static void show(Connection con, String id, String name, double balance)
            throws SQLException {
        JPanel cards = new JPanel(new GridLayout(1, 3, 10, 10));
        cards.add(card("Balance", String.format("%.2f", balance), new Color(30, 100, 200)));
        cards.add(card("Total Spent", value(con,
                "SELECT IFNULL(SUM(amount), 0) FROM transactions "
                + "WHERE account_id = ? AND type = 'WITHDRAW'", id), new Color(30, 140, 80)));
        cards.add(card("Large Transactions", value(con,
                "SELECT COUNT(*) FROM transactions WHERE account_id = ? AND amount > 50000", id),
                new Color(190, 60, 60)));

        JPanel tables = new JPanel(new GridLayout(1, 2, 10, 10));
        tables.add(table(con, "Expense by Category",
                "SELECT category, SUM(amount) FROM transactions WHERE account_id = ? "
                + "AND type = 'WITHDRAW' GROUP BY category ORDER BY SUM(amount) DESC",
                id, "Category", "Amount"));
        tables.add(table(con, "Recent Transactions",
                "SELECT type, amount FROM transactions WHERE account_id = ? "
                + "ORDER BY id DESC LIMIT 10", id, "Type", "Amount"));

        JProgressBar bar = new JProgressBar(0, 100);
        bar.setStringPainted(true);
        bar.setString("No savings goal set");
        try (PreparedStatement ps = con.prepareStatement(
                "SELECT title, target FROM savings_goals WHERE account_id = ?")) {
            ps.setString(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                int percent = (int) Math.min(100, balance / rs.getDouble(2) * 100);
                bar.setValue(percent);
                bar.setString("Goal " + rs.getString(1) + ": " + percent + "%");
            }
        }

        JPanel main = new JPanel(new BorderLayout(10, 10));
        main.setBorder(BorderFactory.createEmptyBorder(15, 15, 15, 15));
        main.add(cards, BorderLayout.NORTH);
        main.add(tables, BorderLayout.CENTER);
        main.add(bar, BorderLayout.SOUTH);

        JFrame frame = new JFrame("Smart Bank Dashboard - " + name);
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.add(main);
        frame.setSize(750, 450);
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private static String value(Connection con, String sql, String id) throws SQLException {
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, id);
            ResultSet rs = ps.executeQuery();
            rs.next();
            return rs.getString(1);
        }
    }

    private static JLabel card(String title, String value, Color color) {
        JLabel label = new JLabel("<html><center>" + title + "<br><h1>" + value
                + "</h1></center></html>", SwingConstants.CENTER);
        label.setOpaque(true);
        label.setBackground(color);
        label.setForeground(Color.WHITE);
        return label;
    }

    private static JScrollPane table(Connection con, String title, String sql, String id,
            String first, String second) throws SQLException {
        DefaultTableModel model = new DefaultTableModel(new String[]{first, second}, 0);
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setString(1, id);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) model.addRow(new Object[]{rs.getString(1), rs.getString(2)});
        }
        JTable table = new JTable(model);
        table.setEnabled(false);
        JScrollPane pane = new JScrollPane(table);
        pane.setBorder(BorderFactory.createTitledBorder(title));
        return pane;
    }
}
    

