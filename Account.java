import java.sql.*;
import java.util.ArrayList;
import java.util.Scanner;

public class Account {
    private static final String URL = "jdbc:mysql://localhost:3306/smart_bank";
    private static final String PASSWORD = "YOUR_PASSWORD";

    private String name;
    private double balance;
    private int id;

    private Account(int id, String name, double balance) {
        this.id = id;
        this.name = name;
        this.balance = balance;
    }

    public static Account open(Scanner sc) {
        try (Connection con = connect()) {
            addColumn(con, "ALTER TABLE transactions ADD COLUMN category VARCHAR(20)");
            addColumn(con, "ALTER TABLE accounts ADD COLUMN pin_hash CHAR(64)");

            while (true) {
                System.out.print("\n1.New Account  2.Login : ");
                String option = sc.nextLine().trim();

                if (option.equals("1")) {
                    System.out.print("Enter your name: ");
                    String name = sc.nextLine();
                    System.out.print("Create PIN: ");
                    PreparedStatement ps = con.prepareStatement(
                            "INSERT INTO accounts(name, pin_hash) VALUES(?, SHA2(?, 256))",
                            Statement.RETURN_GENERATED_KEYS);
                    ps.setString(1, name);
                    ps.setString(2, sc.nextLine());
                    ps.executeUpdate();
                    ResultSet keys = ps.getGeneratedKeys();
                    keys.next();
                    System.out.println("Account created. Your ID: " + keys.getInt(1));
                    return new Account(keys.getInt(1), name, 0);
                }

                if (option.equals("2")) {
                    System.out.print("Account ID: ");
                    String accountId = sc.nextLine().trim();
                    System.out.print("PIN: ");
                    PreparedStatement ps = con.prepareStatement(
                            "SELECT id, name, balance FROM accounts "
                            + "WHERE id = ? AND pin_hash = SHA2(?, 256)");
                    ps.setString(1, accountId);
                    ps.setString(2, sc.nextLine());
                    ResultSet rs = ps.executeQuery();
                    if (rs.next()) {
                        System.out.println("Welcome " + rs.getString("name"));
                        return new Account(rs.getInt("id"), rs.getString("name"),
                                rs.getDouble("balance"));
                    }
                    System.out.println("Wrong ID or PIN");
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("Database error: " + e.getMessage());
        }
    }

    static Connection connect() throws SQLException {
        return DriverManager.getConnection(URL, "root", PASSWORD);
    }

    private static void addColumn(Connection con, String sql) throws SQLException {
        try (Statement st = con.createStatement()) {
            st.execute(sql);
        } catch (SQLException e) {
            if (e.getErrorCode() != 1060) throw e; // column already exists
        }
    }

    public boolean deposit(double amount) {
        return amount > 0 && save(amount, "DEPOSIT", "Income");
    }

    public boolean withdraw(double amount, String category) {
        return amount > 0 && amount <= balance && save(-amount, "WITHDRAW", category);
    }

    private boolean save(double change, String type, String category) {
        try (Connection con = connect()) {
            con.setAutoCommit(false);
            PreparedStatement update = con.prepareStatement(
                    "UPDATE accounts SET balance = balance + ? WHERE id = ?");
            update.setDouble(1, change);
            update.setInt(2, id);
            update.executeUpdate();

            PreparedStatement insert = con.prepareStatement(
                    "INSERT INTO transactions(account_id, type, amount, category) VALUES(?,?,?,?)");
            insert.setInt(1, id);
            insert.setString(2, type);
            insert.setDouble(3, Math.abs(change));
            insert.setString(4, category);
            insert.executeUpdate();

            con.commit();
            balance += change;
            TransactionMonitor.check(con, id, Math.abs(change));
            return true;
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return false;
        }
    }

    public void showHistory() {
        printRows("SELECT CONCAT(type, ' (', IFNULL(category, '-'), '): ', amount) "
                + "FROM transactions WHERE account_id = ? ORDER BY id");
    }

    public void showAnalytics() {
        System.out.println("--- Expense by category (highest first) ---");
        printRows("SELECT CONCAT(category, ': ', SUM(amount)) FROM transactions "
                + "WHERE account_id = ? AND type = 'WITHDRAW' "
                + "GROUP BY category ORDER BY SUM(amount) DESC");
    }

    private void printRows(String sql) {
        ArrayList<String> rows = new ArrayList<>();
        try (Connection con = connect();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) rows.add(rs.getString(1));
        } catch (SQLException e) {
            System.out.println("Database error: " + e.getMessage());
            return;
        }
        if (rows.isEmpty()) System.out.println("No records yet");
        for (String row : rows) System.out.println(row);
    }

    public String getName() { return name; }
    public double getBalance() { return balance; }
    public int getId() { return id; }
}