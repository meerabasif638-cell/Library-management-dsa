package library;
public class TransactionStack {

    // Maximum number of logs stored
    private static final int MAX_LOGS = 500;

    private int[] bookIDs = new int[MAX_LOGS];
    private int[] studentIDs = new int[MAX_LOGS];
    private String[] actions = new String[MAX_LOGS];
    private int[] dates = new int[MAX_LOGS];

    // Points to the next empty position
    private int top = 0;

    // Records an issue or return transaction
    // Date format: YYYYMMDD, for example 20261215
    public void pushLog(int bookID, int studentID, String action, int date) {

        // If full, remove the oldest log to make room
        if (top == MAX_LOGS) {
            for (int i = 0; i < MAX_LOGS - 1; i++) {
                bookIDs[i] = bookIDs[i + 1];
                studentIDs[i] = studentIDs[i + 1];
                actions[i] = actions[i + 1];
                dates[i] = dates[i + 1];
            }

            top--;
        }

        // Add the new log at the top
        bookIDs[top] = bookID;
        studentIDs[top] = studentID;
        actions[top] = action;
        dates[top] = date;

        top++;
    }

    // Displays logs from newest to oldest
    public void showRecentLogs() {
        if (top == 0) {
            System.out.println("No transaction logs.");
            return;
        }

        System.out.println("Recent Transaction Logs:");

        // Start at the newest log and move backward
        for (int i = top - 1; i >= 0; i--) {
            System.out.println(
                "Book ID: " + bookIDs[i]
                + ", Student ID: " + studentIDs[i]
                + ", Action: " + actions[i]
                + ", Date: " + dates[i]
            );
        }
    }
}