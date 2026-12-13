package library;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Command line menu for the whole project (Meerab, finalist).
 * Joins: BookCatalog (BST), WaitingQueue + TransactionStack (Queue/Stack), OverdueHeap (Min-Heap).
 * Every menu item opens its own screen.
 *
 * Run:  javac library/*.java
 *       java library.Main
 */
public class Main {

    private static final Screen ui = new Screen();
    private static final LibraryService service = new LibraryService("library_data.txt");   // saved in a file
    private static int today = todayAsNumber();

    private static final String SUBTITLE = "Library Book Issue, Return & Fine Management System";

    // =====================================================
    //  Small helpers
    // =====================================================

    // Thrown when the user types 0 (or leaves the first question empty): back to the menu
    private static class GoBack extends RuntimeException {
        GoBack() { super(null, null, false, false); }
    }

    private static int todayAsNumber() {
        LocalDate d = LocalDate.now();
        return d.getYear() * 10000 + d.getMonthValue() * 100 + d.getDayOfMonth();
    }

    private static String fmt(int ymd) { return OverdueHeap.formatDate(ymd); }

    // Starts a screen: clears the page and draws the title
    private static void screen(String title) {
        ui.begin(Screen.spaced(title.toUpperCase()), SUBTITLE + "   |   Today: " + fmt(today));
        ui.blank();
    }

    // Asks for a whole number. Empty answer = go back (returns null) when allowBack is true.
    private static Integer askInt(String label, boolean allowBack) {
        while (true) {
            String s = ui.prompt(label);
            if (s.equals("0") || (s.isEmpty() && allowBack)) throw new GoBack();
            if (s.isEmpty()) {
                ui.error("Please type a value.");
                continue;
            }
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException e) {
                ui.error("\"" + s + "\" is not a whole number. Example: 12");
            }
        }
    }

    // Asks for a Book ID or Student ID (must be 1 or more)
    private static Integer askId(String label, boolean allowBack) {
        while (true) {
            Integer v = askInt(label, allowBack);
            if (v == null) return null;
            if (v >= 1) return v;
            ui.error("The ID must be 1 or more.");
        }
    }

    private static String askText(String label, boolean required) {
        while (true) {
            String s = ui.prompt(label);
            if (s.equals("0")) throw new GoBack();
            if (!s.isEmpty() || !required) return s;
            ui.error("This field is required.");
        }
    }

    private static void finish() {
        ui.pause();
        ui.end();
    }

    // =====================================================
    //  Menu
    // =====================================================

    private static void showMenu() {
        int[][] overdue = service.overdueRows(today);
        int fine = 0;
        for (int[] r : overdue) fine += r[4];

        screen("Main Menu");

        String stats = Screen.col(Screen.TEAL, "Books " + service.listBooks().size())
                + Screen.col(Screen.MUTED, "   |   ")
                + Screen.col(Screen.BLUE, "Issued " + service.issuedCount())
                + Screen.col(Screen.MUTED, "   |   ")
                + Screen.col(Screen.YELLOW, "Overdue " + overdue.length)
                + Screen.col(Screen.MUTED, "   |   ")
                + Screen.col(Screen.RED, "Fine Rs. " + fine);
        ui.center(stats);
        ui.blank();

        String[][] items = {
            {"1", "Add Book"},        {"6", "Return Book"},
            {"2", "Delete Book"},     {"7", "Overdue Books"},
            {"3", "Search Book"},     {"8", "Transactions"},
            {"4", "View Catalog"},    {"9", "Change Today's Date"},
            {"5", "Issue Book"},      {"D", "Load Demo Books"},
            {"0", "Exit"},            {"", ""}
        };
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < items.length; i += 2) {
            lines.add(menuCell(items[i]) + menuCell(items[i + 1]));
        }
        ui.centerBlock(lines);
        ui.blank();
    }

    private static String menuCell(String[] item) {
        String cell;
        if (item[0].isEmpty()) {
            cell = "";
        } else {
            cell = Screen.col(Screen.TEAL, Screen.bold("[" + item[0] + "]")) + "  " + item[1];
        }
        // fixed width so the two columns line up
        int visible = item[0].isEmpty() ? 0 : item[0].length() + 2 + 2 + item[1].length();
        StringBuilder sb = new StringBuilder(cell);
        for (int i = visible; i < 30; i++) sb.append(' ');
        return sb.toString();
    }

    // =====================================================
    //  Screens
    // =====================================================

    private static void addBookScreen() {
        screen("Add New Book");
        ui.hint("Fields marked * are required. Type 0 at any question to go back to the menu.");
        ui.blank();

        Integer id;
        while (true) {
            id = askId("Book ID *      :", true);
            if (id == null) { ui.end(); return; }
            BookCatalog.Book existing = service.searchBook(id);
            if (existing == null) break;
            ui.error("Book ID " + id + " is already used by \"" + existing.title + "\". Choose a different ID.");
        }
        String title = askText("Title *        :", true);
        String author = askText("Author         :", false);
        String isbn = askText("ISBN           :", false);
        Integer copies;
        while (true) {
            copies = askInt("Copies *       :", false);
            if (copies >= 1 && copies <= LibraryService.MAX_COPIES) break;
            ui.error("Copies must be between 1 and " + LibraryService.MAX_COPIES + ".");
        }

        ui.blank();
        OverdueHeap.Result r = service.addBook(id, isbn, title, author, copies);
        showResult(r);
        finish();
    }

    private static void showResult(OverdueHeap.Result r) {
        if (r.ok) ui.success(r.message); else ui.error(r.message);
    }

    private static void deleteBookScreen() {
        screen("Delete Book");
        ui.hint("Type 0 at any question to go back to the menu.");
        ui.blank();

        Integer id = askId("Book ID :", true);
        if (id == null) { ui.end(); return; }

        BookCatalog.Book b = service.searchBook(id);
        ui.blank();
        if (b == null) {
            ui.error("No book found with ID " + id + ". Nothing was deleted.");
            finish();
            return;
        }

        ui.detail("Book ID", String.valueOf(b.bookID));
        ui.detail("Title", b.title);
        ui.detail("Author", b.author);
        ui.blank();
        String answer = ui.prompt("Type YES to delete this book :");
        if (answer.equals("0")) throw new GoBack();
        ui.blank();
        if (answer.equalsIgnoreCase("yes") || answer.equalsIgnoreCase("y")) {
            showResult(service.deleteBook(id));
        } else {
            ui.info("Cancelled. The book was not deleted.");
        }
        finish();
    }

    private static void searchBookScreen() {
        screen("Search Book");
        ui.hint("Type 0 at any question to go back to the menu.");
        ui.blank();

        Integer id = askId("Book ID :", true);
        if (id == null) { ui.end(); return; }

        BookCatalog.Book b = service.searchBook(id);
        ui.blank();
        if (b == null) {
            ui.error("No book found with ID " + id + ".\nCheck the ID, or open View Catalog to see all books.");
            finish();
            return;
        }

        ui.detail("Book ID", String.valueOf(b.bookID));
        ui.detail("Title", b.title);
        ui.detail("Author", b.author);
        ui.detail("ISBN", b.isbn);
        if (b.availableCopies > 0) {
            ui.detail("Stock", Screen.col(Screen.GREEN, b.availableCopies + " of " + b.totalCopies + " copies available"));
        } else {
            ui.detail("Stock", Screen.col(Screen.RED, "Not available (all " + b.totalCopies + " copies are issued)"));
        }
        finish();
    }

    private static void catalogScreen() {
        screen("Book Catalog");
        List<BookCatalog.Book> books = service.listBooks();
        if (books.isEmpty()) {
            ui.info("The catalog is empty. Use Add Book, or Load Demo Books from the menu.");
        } else {
            ui.hint(books.size() + " book(s), sorted by Book ID.");
            ui.blank();
            List<String[]> rows = new ArrayList<>();
            for (BookCatalog.Book b : books) {
                rows.add(new String[] { String.valueOf(b.bookID), b.title, b.author, b.isbn,
                        String.valueOf(b.totalCopies), String.valueOf(b.availableCopies) });
            }
            ui.table(new String[] { "ID", "Title", "Author", "ISBN", "Total", "Free" }, rows,
                    new String[] { Screen.TEAL, null, null, null, null, Screen.GREEN });
        }
        finish();
    }

    private static void issueBookScreen() {
        screen("Issue Book");
        ui.hint("Loan period is " + OverdueHeap.LOAN_DAYS + " days. Due date will be "
                + fmt(OverdueHeap.addDays(today, OverdueHeap.LOAN_DAYS)) + ". Type 0 at any question to go back to the menu.");
        ui.blank();

        Integer bookID = askId("Book ID    :", true);
        if (bookID == null) { ui.end(); return; }
        Integer studentID = askId("Student ID :", false);

        ui.blank();
        showResult(service.issueBook(bookID, studentID, today));
        finish();
    }

    private static void returnBookScreen() {
        screen("Return Book");
        ui.hint("Fine is Rs. " + OverdueHeap.FINE_PER_DAY
                + " per late day. The first waiting student gets the book automatically. "
                + "Type 0 at any question to go back to the menu.");
        ui.blank();

        Integer bookID = askId("Book ID    :", true);
        if (bookID == null) { ui.end(); return; }
        Integer studentID = askId("Student ID :", false);

        ui.blank();
        showResult(service.returnBook(bookID, studentID, today));
        finish();
    }

    private static void overdueScreen() {
        screen("Overdue Books");
        int[][] rows = service.overdueRows(today);
        if (rows.length == 0) {
            ui.info("No overdue books on " + fmt(today) + ".");
            ui.hint("Tip: use 'Change Today's Date' in the menu to test overdue fines.");
        } else {
            int total = 0;
            List<String[]> table = new ArrayList<>();
            int n = 0;
            for (int[] r : rows) {
                n++;
                total += r[4];
                BookCatalog.Book b = service.searchBook(r[0]);
                table.add(new String[] { String.valueOf(n), String.valueOf(r[0]),
                        b == null ? "(deleted)" : b.title, String.valueOf(r[1]),
                        fmt(r[2]), String.valueOf(r[3]), "Rs. " + r[4] });
            }
            ui.hint(rows.length + " overdue book(s) on " + fmt(today) + ", most overdue first.");
            ui.blank();
            ui.table(new String[] { "#", "Book", "Title", "Student", "Due date", "Late days", "Fine" }, table,
                    new String[] { null, Screen.TEAL, null, null, null, Screen.YELLOW, Screen.RED });
            ui.blank();
            ui.center(Screen.col(Screen.RED, Screen.bold("Total fine: Rs. " + total)));
        }
        finish();
    }

    private static void transactionsScreen() {
        screen("Transactions");
        List<String[]> logs = service.listLogs();
        if (logs.isEmpty()) {
            ui.info("No transactions yet.");
        } else {
            ui.hint(logs.size() + " recent transaction(s), newest first.");
            ui.blank();
            List<String[]> rows = new ArrayList<>();
            for (String[] l : logs) {
                String action;
                switch (l[2]) {
                    case "ISSUE": action = "Issued"; break;
                    case "RETURN": action = "Returned"; break;
                    case "WAITLIST": action = "Joined waiting list"; break;
                    case "AUTO-ISSUE": action = "Auto-issued"; break;
                    default: action = l[2];
                }
                rows.add(new String[] { fmt(Integer.parseInt(l[3])), action, l[0], l[1] });
            }
            ui.table(new String[] { "Date", "Action", "Book", "Student" }, rows,
                    new String[] { null, Screen.TEAL, null, null });
        }
        finish();
    }

    private static void changeDateScreen() {
        screen("Change Today's Date");
        ui.hint("Used for due dates and fines. Format: YYYY-MM-DD, for example 2026-12-20. "
                + "Type 0 to go back to the menu.");
        ui.blank();
        ui.detail("Current date", fmt(today));
        ui.blank();

        while (true) {
            String s = ui.prompt("New date :");
            if (s.isEmpty() || s.equals("0")) throw new GoBack();
            int d = parseDate(s);
            if (d > 0) {
                today = d;
                ui.blank();
                ui.success("Today's date is now " + fmt(today) + ".");
                finish();
                return;
            }
            ui.error("\"" + s + "\" is not a valid date. Use YYYY-MM-DD, for example 2026-12-20.");
        }
    }

    // "2026-12-20" -> 20261220, or -1 if it is not a real date
    private static int parseDate(String s) {
        String[] p = s.split("[-/.]");
        if (p.length != 3) return -1;
        try {
            int y = Integer.parseInt(p[0].trim());
            int m = Integer.parseInt(p[1].trim());
            int d = Integer.parseInt(p[2].trim());
            LocalDate.of(y, m, d);
            if (y < 2000 || y > 2100) return -1;
            return y * 10000 + m * 100 + d;
        } catch (NumberFormatException | DateTimeException e) {
            return -1;
        }
    }

    private static void demoScreen() {
        screen("Load Demo Books");
        String[][] demo = {
            {"1", "Data Structures and Algorithms in Java", "Demo Author A", "2"},
            {"2", "Introduction to Algorithms", "Demo Author B", "1"},
            {"3", "Clean Code", "Demo Author C", "3"},
            {"4", "Java: The Complete Reference", "Demo Author D", "2"},
            {"5", "Database System Concepts", "Demo Author E", "1"},
            {"6", "Computer Networking", "Demo Author F", "2"}
        };
        int added = 0;
        for (String[] d : demo) {
            if (service.addBook(Integer.parseInt(d[0]), "DEMO-000" + d[0], d[1], d[2], Integer.parseInt(d[3])).ok) {
                added++;
            }
        }
        if (added == 0) ui.info("The demo books (IDs 1 to 6) are already in the catalog.");
        else ui.success(added + " demo book(s) added with IDs 1 to 6.");
        finish();
    }

    private static void exitScreen() {
        ui.begin(Screen.spaced("GOODBYE"), SUBTITLE);
        ui.blank();
        ui.center("Thank you for using the Library System.");
        ui.blank();
        ui.end();
        ui.goodbye();
    }

    // =====================================================
    //  Start
    // =====================================================

    public static void main(String[] args) {
        while (true) {
            showMenu();
            String choice = ui.prompt("Enter your choice :").toLowerCase();

            try {
            switch (choice) {
                case "1": addBookScreen(); break;
                case "2": deleteBookScreen(); break;
                case "3": searchBookScreen(); break;
                case "4": catalogScreen(); break;
                case "5": issueBookScreen(); break;
                case "6": returnBookScreen(); break;
                case "7": overdueScreen(); break;
                case "8": transactionsScreen(); break;
                case "9": changeDateScreen(); break;
                case "d": demoScreen(); break;
                case "0": exitScreen(); return;
                default:
                    ui.error("\"" + choice + "\" is not on the menu. Please type a number from the list.");
                    ui.pause();
                    ui.end();
            }
            } catch (GoBack e) {
                // user typed 0: simply show the menu again
            }
        }
    }
}
