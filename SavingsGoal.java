import java.sql.*;

public class SavingsGoal {
    private String title;
    private double target;
    private int months;

    public SavingsGoal(String title, double target, int months) {
        this.title = title;
        this.target = target;
        this.months = months;
    }

    private static void createTable(Connection con) throws SQLException {
        try (Statement st = con.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS savings_goals (account_id INT PRIMARY KEY, "
                    + "title VARCHAR(50), target DECIMAL(12,2), months INT)");
        }
    }

    public void save(int accountId) {
        try (Connection con = Account.connect()) {
            createTable(con);
            PreparedStatement ps = con.prepareStatement("REPLACE INTO savings_goals VALUES(?,?,?,?)");
            ps.setInt(1, accountId);
            ps.setString(2, title);
            ps.setDouble(3, target);
            ps.setInt(4, months);
            ps.executeUpdate();
            System.out.println("Goal saved");
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
    }

    public static SavingsGoal load(int accountId) {
        try (Connection con = Account.connect()) {
            createTable(con);
            PreparedStatement ps = con.prepareStatement(
                    "SELECT title, target, months FROM savings_goals WHERE account_id = ?");
            ps.setInt(1, accountId);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return new SavingsGoal(rs.getString(1), rs.getDouble(2), rs.getInt(3));
            }
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
        }
        return null;
    }

    public void showProgress(double balance) {
        double remaining = Math.max(0, target - balance);
        System.out.println("Goal: " + title);
        System.out.printf("Progress: %.1f%%%n", Math.min(100, balance / target * 100));
        System.out.printf("Remaining: %.2f%n", remaining);
        System.out.printf("Save per month: %.2f%n", remaining / months);
    }
}