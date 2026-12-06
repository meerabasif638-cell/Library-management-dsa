package library;

import java.util.Scanner;

/**
 * Menu for the whole project (Meerab, finalist).
 * Joins: BookCatalog (BST), WaitingQueue + TransactionStack (Queue/Stack), OverdueHeap (Min-Heap).
 */
public class Main {

    private static Scanner sc = new Scanner(System.in);

    // Read a whole number safely (no crash on wrong input)
    private static int readInt(String message) {
        while (true) {
            System.out.print(message);
            String line = sc.nextLine().trim();
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number.");
            }
        }
    }

    private static String readText(String message) {
        System.out.print(message);
        return sc.nextLine().trim();
    }

    // Read a valid date like 20261215
    private static int readDate(String message) {
        while (true) {
            int d = readInt(message);
            if (OverdueHeap.isValidDate(d)) return d;
            System.out.println("Invalid date. Use YYYYMMDD, for example 20261215.");
        }
    }

    private static void printMenu(int today) {
        System.out.println();
        System.out.println("===== Library Book Issue, Return & Fine Management System =====");
        System.out.println("Today's date: " + today);
        System.out.println("1. Add book");
        System.out.println("2. Delete book");
        System.out.println("3. Search book");
        System.out.println("4. Print catalog (sorted)");
        System.out.println("5. Issue book");
        System.out.println("6. Return book (fine + auto-issue)");
        System.out.println("7. Show overdue books (most overdue first)");
        System.out.println("8. Show most overdue book");
        System.out.println("9. Show recent transactions");
        System.out.println("10. Change today's date");
        System.out.println("0. Exit");
    }

    public static void main(String[] args) {
        BookCatalog catalog = new BookCatalog();
        WaitingQueue waiting = new WaitingQueue();
        TransactionStack log = new TransactionStack();
        OverdueHeap heap = new OverdueHeap(catalog, waiting, log);

        System.out.println("Fine: Rs. " + OverdueHeap.FINE_PER_DAY + " per late day. Loan period: "
                + OverdueHeap.LOAN_DAYS + " days.");
        int today = readDate("Enter today's date (YYYYMMDD): ");

        int choice = -1;
        while (choice != 0) {
            printMenu(today);
            choice = readInt("Choose: ");

            switch (choice) {
                case 1: {
                    int id = readInt("Book ID (1 or more): ");
                    if (id <= 0) { System.out.println("Book ID must be 1 or more."); break; }
                    String isbn = readText("ISBN: ");
                    String title = readText("Title: ");
                    String author = readText("Author: ");
                    int copies = readInt("Total copies: ");
                    if (copies <= 0) { System.out.println("Copies must be 1 or more."); break; }
                    if (catalog.addBook(id, isbn, title, author, copies)) {
                        System.out.println("Book added.");
                    } else {
                        System.out.println("Book ID already exists.");
                    }
                    break;
                }
                case 2: {
                    int id = readInt("Book ID to delete: ");
                    System.out.println(catalog.deleteBook(id) ? "Book deleted." : "Book not found.");
                    break;
                }
                case 3: {
                    int id = readInt("Book ID to search: ");
                    BookCatalog.Book b = catalog.searchBook(id);
                    if (b == null) {
                        System.out.println("Book not found.");
                    } else {
                        System.out.println("ID: " + b.bookID + " | ISBN: " + b.isbn + " | Title: " + b.title
                                + " | Author: " + b.author + " | Available: " + b.availableCopies + "/" + b.totalCopies);
                    }
                    break;
                }
                case 4:
                    catalog.printCatalog();
                    break;
                case 5: {
                    int bookID = readInt("Book ID: ");
                    int studentID = readInt("Student ID: ");
                    heap.issueBook(bookID, studentID, today);
                    break;
                }
                case 6: {
                    int bookID = readInt("Book ID: ");
                    int studentID = readInt("Student ID: ");
                    heap.returnBook(bookID, studentID, today);
                    break;
                }
                case 7:
                    heap.displayOverdueBooks(today);
                    break;
                case 8: {
                    int[] top = heap.getMostOverdue();
                    if (top == null) {
                        System.out.println("No books are currently issued.");
                    } else {
                        System.out.println("Most overdue: Book ID " + top[0] + " | Student ID " + top[1]
                                + " | Due " + top[2] + " | Days late: " + heap.daysLate(top[2], today)
                                + " | Fine: Rs. " + heap.calculateFine(top[2], today));
                    }
                    break;
                }
                case 9:
                    log.showRecentLogs();
                    break;
                case 10:
                    today = readDate("New date (YYYYMMDD): ");
                    break;
                case 0:
                    System.out.println("Goodbye!");
                    break;
                default:
                    System.out.println("Invalid choice.");
            }
        }
    }
}
