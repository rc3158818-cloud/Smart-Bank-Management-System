import java.util.Scanner;

public class Bank {
    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);
        Account account = Account.open(sc);
        SavingsGoal goal = SavingsGoal.load(account.getId());
        int choice;

        do {
            System.out.println("\n1.Deposit 2.Withdraw 3.Balance 4.History "
                    + "5.Analytics 6.Set Goal 7.Goal Progress 8.Exit");
            System.out.print("Enter your choice: ");
            choice = sc.nextInt();

            switch (choice) {
                case 1:
                    System.out.print("Enter amount: ");
                    System.out.println(account.deposit(sc.nextDouble())
                            ? "Deposit successful" : "Invalid amount");
                    break;
                case 2:
                    System.out.print("Enter amount: ");
                    double amount = sc.nextDouble();
                    System.out.print("Enter category (Food/Travel/Bills/Shopping): ");
                    System.out.println(account.withdraw(amount, sc.next())
                            ? "Withdrawal successful" : "Invalid amount or insufficient balance");
                    break;
                case 3:
                    System.out.println(account.getName() + ", your balance is: " + account.getBalance());
                    break;
                case 4:
                    account.showHistory();
                    break;
                case 5:
                    account.showAnalytics();
                    break;
                case 6:
                    sc.nextLine();
                    System.out.print("Goal name: ");
                    String title = sc.nextLine();
                    System.out.print("Target amount: ");
                    double target = sc.nextDouble();
                    System.out.print("Months: ");
                    int months = sc.nextInt();
                    if (target > 0 && months > 0) {
                        goal = new SavingsGoal(title, target, months);
                        goal.save(account.getId());
                    } else {
                        System.out.println("Invalid target or months");
                    }
                    break;
                case 7:
                    if (goal == null) {
                        System.out.println("Set a goal first");
                    } else {
                        goal.showProgress(account.getBalance());
                    }
                    break;
                case 8:
                    System.out.println("Thank you!");
                    break;
                default:
                    System.out.println("Please choose between 1 and 8");
            }
        } while (choice != 8);

        sc.close();
    }
}