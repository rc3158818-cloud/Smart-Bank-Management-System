import java.sql.*;

public class TransactionMonitor {

    public static void check(Connection con, int accountId, double amount) {
        if (amount > 50000) {
            System.out.println("ALERT: Large transaction");
        }

        String sql = "SELECT COUNT(*) FROM transactions WHERE account_id = ? "
                + "AND created_at >= NOW() - INTERVAL 5 MINUTE";

        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, accountId);
            ResultSet rs = ps.executeQuery();
            rs.next();
            if (rs.getInt(1) > 3) {
                System.out.println("ALERT: Too many transactions in 5 minutes");
            }
        } catch (SQLException e) {
            System.out.println("Monitor error: " + e.getMessage());
        }
    }
}