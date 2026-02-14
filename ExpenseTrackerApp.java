import java.io.*;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

// -------------------- Expense Class --------------------
class Expense implements Serializable {
    private static final long serialVersionUID = 1L;
    // Package-private so ExpenseManager can update it after loading
    static int idCounter = 1;

    private int id;
    private LocalDate date;
    private String description;
    private double amount;
    private String category;

    public Expense(LocalDate date, String description, double amount, String category) {
        this.id = idCounter++;
        this.date = date;
        this.description = description;
        this.amount = amount;
        this.category = category;
    }

    // Getters and Setters
    public int getId() { return id; }
    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public double getAmount() { return amount; }
    public void setAmount(double amount) { this.amount = amount; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    @Override
    public String toString() {
        return String.format("ID: %d | Date: %s | Desc: %s | Amount: %.2f | Cat: %s",
                id, date, description, amount, category);
    }
}

// -------------------- ExpenseManager Class --------------------
class ExpenseManager {
    private List<Expense> expenses;
    private static final String FILE_NAME = "expenses.dat";
    private final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public ExpenseManager() {
        expenses = new ArrayList<>();
        loadFromFile();  // Load existing data on startup
    }

    // ---------- Core Operations ----------
    public void addExpense(Expense expense) {
        expenses.add(expense);
        saveToFile();
        System.out.println("Expense added successfully.");
    }

    public void viewAllExpenses() {
        if (expenses.isEmpty()) {
            System.out.println("No expenses recorded.");
            return;
        }
        expenses.sort(Comparator.comparing(Expense::getDate));
        for (Expense e : expenses) {
            System.out.println(e);
        }
    }

    public void editExpense(int id, Scanner scanner) {
        Expense expense = findExpenseById(id);
        if (expense == null) {
            System.out.println("Expense with ID " + id + " not found.");
            return;
        }

        System.out.println("Editing Expense: " + expense);
        System.out.print("New date (yyyy-MM-dd) or press Enter to keep [" + expense.getDate() + "]: ");
        String dateStr = scanner.nextLine().trim();
        if (!dateStr.isEmpty()) {
            try {
                LocalDate newDate = LocalDate.parse(dateStr, formatter);
                expense.setDate(newDate);
            } catch (DateTimeParseException e) {
                System.out.println("Invalid date format. Keeping old date.");
            }
        }

        System.out.print("New description or press Enter to keep [" + expense.getDescription() + "]: ");
        String desc = scanner.nextLine().trim();
        if (!desc.isEmpty()) {
            expense.setDescription(desc);
        }

        System.out.print("New amount or press Enter to keep [" + expense.getAmount() + "]: ");
        String amtStr = scanner.nextLine().trim();
        if (!amtStr.isEmpty()) {
            try {
                double newAmt = Double.parseDouble(amtStr);
                if (newAmt <= 0) {
                    System.out.println("Amount must be positive. Keeping old amount.");
                } else {
                    expense.setAmount(newAmt);
                }
            } catch (NumberFormatException e) {
                System.out.println("Invalid amount. Keeping old amount.");
            }
        }

        System.out.print("New category or press Enter to keep [" + expense.getCategory() + "]: ");
        String cat = scanner.nextLine().trim();
        if (!cat.isEmpty()) {
            expense.setCategory(cat);
        }

        saveToFile();
        System.out.println("Expense updated.");
    }

    public void deleteExpense(int id) {
        Expense expense = findExpenseById(id);
        if (expense == null) {
            System.out.println("Expense with ID " + id + " not found.");
            return;
        }
        expenses.remove(expense);
        saveToFile();
        System.out.println("Expense deleted.");
    }

    // ---------- Summary Operations ----------
    public void showTotalExpenses() {
        double total = expenses.stream().mapToDouble(Expense::getAmount).sum();
        System.out.printf("Total expenses: %.2f\n", total);
    }

    public void showCategorySummary() {
        Map<String, Double> categoryTotals = new HashMap<>();
        for (Expense e : expenses) {
            categoryTotals.merge(e.getCategory(), e.getAmount(), Double::sum);
        }
        if (categoryTotals.isEmpty()) {
            System.out.println("No expenses to summarize.");
            return;
        }
        System.out.println("Expenses by category:");
        categoryTotals.forEach((cat, amt) -> System.out.printf("  %s: %.2f\n", cat, amt));
    }

    public void showDateRangeSummary(Scanner scanner) {
        System.out.print("Enter start date (yyyy-MM-dd): ");
        String startStr = scanner.nextLine().trim();
        System.out.print("Enter end date (yyyy-MM-dd): ");
        String endStr = scanner.nextLine().trim();
        try {
            LocalDate start = LocalDate.parse(startStr, formatter);
            LocalDate end = LocalDate.parse(endStr, formatter);
            if (start.isAfter(end)) {
                System.out.println("Start date must be before or equal to end date.");
                return;
            }
            List<Expense> rangeExpenses = new ArrayList<>();
            for (Expense e : expenses) {
                if (!e.getDate().isBefore(start) && !e.getDate().isAfter(end)) {
                    rangeExpenses.add(e);
                }
            }
            if (rangeExpenses.isEmpty()) {
                System.out.println("No expenses in that date range.");
                return;
            }
            double total = 0;
            for (Expense e : rangeExpenses) {
                System.out.println(e);
                total += e.getAmount();
            }
            System.out.printf("Total for date range: %.2f\n", total);
        } catch (DateTimeParseException e) {
            System.out.println("Invalid date format.");
        }
    }

    // ---------- Helper Methods ----------
    private Expense findExpenseById(int id) {
        for (Expense e : expenses) {
            if (e.getId() == id) return e;
        }
        return null;
    }

    // ---------- File Persistence ----------
    @SuppressWarnings("unchecked")
    private void loadFromFile() {
        File file = new File(FILE_NAME);
        if (!file.exists()) return;
        try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
            expenses = (List<Expense>) ois.readObject();
            // Update the static idCounter to avoid duplicate IDs
            int maxId = expenses.stream().mapToInt(Expense::getId).max().orElse(0);
            Expense.idCounter = maxId + 1;
        } catch (IOException | ClassNotFoundException e) {
            System.out.println("Error loading from file: " + e.getMessage());
        }
    }

    private void saveToFile() {
        try (ObjectOutputStream oos = new ObjectOutputStream(new FileOutputStream(FILE_NAME))) {
            oos.writeObject(expenses);
        } catch (IOException e) {
            System.out.println("Error saving to file: " + e.getMessage());
        }
    }
}

// -------------------- Main Class --------------------
public class ExpenseTrackerApp {
    private static final Scanner scanner = new Scanner(System.in);
    private static final ExpenseManager manager = new ExpenseManager();
    private static final DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public static void main(String[] args) {
        while (true) {
            printMenu();
            String choice = scanner.nextLine().trim();
            switch (choice) {
                case "1":
                    addExpense();
                    break;
                case "2":
                    manager.viewAllExpenses();
                    break;
                case "3":
                    editExpense();
                    break;
                case "4":
                    deleteExpense();
                    break;
                case "5":
                    manager.showTotalExpenses();
                    break;
                case "6":
                    manager.showCategorySummary();
                    break;
                case "7":
                    manager.showDateRangeSummary(scanner);
                    break;
                case "8":
                    System.out.println("Goodbye!");
                    return;
                default:
                    System.out.println("Invalid option. Please try again.");
            }
        }
    }

    private static void printMenu() {
        System.out.println("\n--- Personal Expense Tracker ---");
        System.out.println("1. Add Expense");
        System.out.println("2. View All Expenses");
        System.out.println("3. Edit Expense");
        System.out.println("4. Delete Expense");
        System.out.println("5. Show Total Expenses");
        System.out.println("6. Show Category Summary");
        System.out.println("7. Show Expenses by Date Range");
        System.out.println("8. Exit");
        System.out.print("Enter your choice: ");
    }

    private static void addExpense() {
        try {
            System.out.print("Enter date (yyyy-MM-dd): ");
            LocalDate date = LocalDate.parse(scanner.nextLine().trim(), formatter);
            System.out.print("Enter description: ");
            String desc = scanner.nextLine().trim();
            System.out.print("Enter amount: ");
            double amount = Double.parseDouble(scanner.nextLine().trim());
            if (amount <= 0) {
                System.out.println("Amount must be positive. Expense not added.");
                return;
            }
            System.out.print("Enter category: ");
            String cat = scanner.nextLine().trim();

            Expense expense = new Expense(date, desc, amount, cat);
            manager.addExpense(expense);
        } catch (DateTimeParseException e) {
            System.out.println("Invalid date format. Expense not added.");
        } catch (NumberFormatException e) {
            System.out.println("Invalid amount. Expense not added.");
        }
    }

    private static void editExpense() {
        System.out.print("Enter expense ID to edit: ");
        try {
            int id = Integer.parseInt(scanner.nextLine().trim());
            manager.editExpense(id, scanner);
        } catch (NumberFormatException e) {
            System.out.println("Invalid ID.");
        }
    }

    private static void deleteExpense() {
        System.out.print("Enter expense ID to delete: ");
        try {
            int id = Integer.parseInt(scanner.nextLine().trim());
            manager.deleteExpense(id);
        } catch (NumberFormatException e) {
            System.out.println("Invalid ID.");
        }
    }
}