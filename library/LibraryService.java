package library;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.io.UnsupportedEncodingException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Glue between the screen (LibraryApp) and the three modules:
 *   BookCatalog (BST) + WaitingQueue/TransactionStack + OverdueHeap (Min-Heap).
 *
 * It also saves every successful action to a text file, and replays that file
 * when the program starts, so data is not lost when the program is closed.
 * The other members' classes are used exactly as they are, without any change.
 */
public class LibraryService {

    public static final int MAX_COPIES = 1000;

    private BookCatalog catalog;
    private WaitingQueue waiting;
    private TransactionStack log;
    private OverdueHeap heap;

    private final Path file;
    private boolean replaying = false;
    private String saveWarning = "";

    // Saves to a file and reloads it at start
    public LibraryService(String fileName) {
        this.file = Paths.get(fileName);
        init();
        load();
    }

    // Memory only: nothing is saved, every run starts empty
    public LibraryService() {
        this.file = null;
        init();
    }

    private void init() {
        catalog = new BookCatalog();
        waiting = new WaitingQueue();
        log = new TransactionStack();
        heap = new OverdueHeap(catalog, waiting, log);
    }

    // ---------- Saving and loading ----------

    private static String clean(String s) {
        if (s == null) return "";
        return s.replace('|', ' ').replace('\n', ' ').replace('\r', ' ').trim();
    }

    private void save(String line) {
        if (replaying || file == null) return;
        try {
            Files.write(file, (line + System.lineSeparator()).getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            saveWarning = "Could not save data to " + file.toAbsolutePath() + " (" + e.getMessage() + ")";
        }
    }

    private void load() {
        if (file == null || !Files.exists(file)) return;
        replaying = true;
        try {
            for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
                String[] p = line.split("\\|", -1);
                try {
                    if (p[0].equals("ADD")) {
                        addBook(Integer.parseInt(p[1]), p[2], p[3], p[4], Integer.parseInt(p[5]));
                    } else if (p[0].equals("DEL")) {
                        deleteBook(Integer.parseInt(p[1]));
                    } else if (p[0].equals("ISSUE")) {
                        issueBook(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
                    } else if (p[0].equals("RETURN")) {
                        returnBook(Integer.parseInt(p[1]), Integer.parseInt(p[2]), Integer.parseInt(p[3]));
                    }
                } catch (RuntimeException e) {
                    // skip a broken line
                }
            }
        } catch (IOException e) {
            saveWarning = "Could not read saved data (" + e.getMessage() + ")";
        } finally {
            replaying = false;
        }
    }

    // Delete all saved data and start fresh
    public void clearAllData() {
        try {
            if (file != null) Files.deleteIfExists(file);
        } catch (IOException e) {
            saveWarning = "Could not delete " + file.toAbsolutePath();
        }
        init();
    }

    public String getSaveWarning() { return saveWarning; }

    public String getDataFilePath() { return file == null ? "(not saved)" : file.toAbsolutePath().toString(); }

    // ---------- Actions ----------

    private static OverdueHeap.Result fail(String m) { return new OverdueHeap.Result(false, m); }
    private static OverdueHeap.Result ok(String m) { return new OverdueHeap.Result(true, m); }

    public OverdueHeap.Result addBook(int id, String isbn, String title, String author, int copies) {
        isbn = clean(isbn);
        title = clean(title);
        author = clean(author);

        if (id <= 0) return fail("Book ID must be a whole number of 1 or more.");
        if (title.isEmpty()) return fail("Please enter the book title.");
        if (copies <= 0 || copies > MAX_COPIES) {
            return fail("Number of copies must be between 1 and " + MAX_COPIES + ".");
        }
        if (isbn.isEmpty()) isbn = "-";
        if (author.isEmpty()) author = "-";

        BookCatalog.Book existing = catalog.searchBook(id);
        if (existing != null) {
            return fail("Book ID " + id + " is already used by \"" + existing.title + "\". Please choose a different ID.");
        }

        catalog.addBook(id, isbn, title, author, copies);
        save("ADD|" + id + "|" + isbn + "|" + title + "|" + author + "|" + copies);
        return ok("Book added: \"" + title + "\" (ID " + id + ", " + copies + (copies == 1 ? " copy)." : " copies)."));
    }

    public OverdueHeap.Result deleteBook(int id) {
        BookCatalog.Book b = catalog.searchBook(id);
        if (b == null) return fail("No book found with ID " + id + ". Nothing was deleted.");

        int issued = b.totalCopies - b.availableCopies;
        if (issued > 0) {
            return fail("\"" + b.title + "\" cannot be deleted because " + issued
                    + (issued == 1 ? " copy is" : " copies are") + " still issued. Return them first.");
        }

        catalog.deleteBook(id);
        save("DEL|" + id);
        return ok("Book deleted: \"" + b.title + "\" (ID " + id + ").");
    }

    public BookCatalog.Book searchBook(int id) {
        return catalog.searchBook(id);
    }

    public OverdueHeap.Result issueBook(int bookID, int studentID, int today) {
        try {
            OverdueHeap.Result r = heap.issueBook(bookID, studentID, today);
            if (r.ok) save("ISSUE|" + bookID + "|" + studentID + "|" + today);
            return r;
        } catch (IllegalStateException e) {
            return fail(e.getMessage());
        }
    }

    public OverdueHeap.Result returnBook(int bookID, int studentID, int today) {
        try {
            OverdueHeap.Result r = heap.returnBook(bookID, studentID, today);
            if (r.ok) save("RETURN|" + bookID + "|" + studentID + "|" + today);
            return r;
        } catch (IllegalStateException e) {
            return fail(e.getMessage());
        }
    }

    // ---------- Reading data for the screens ----------

    // The other modules print their lists, so we capture that text and read it back.
    private static String capture(Runnable r) {
        PrintStream old = System.out;
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        try {
            System.setOut(new PrintStream(buf, true, "UTF-8"));
            r.run();
        } catch (UnsupportedEncodingException e) {
            // UTF-8 always exists
        } finally {
            System.setOut(old);
        }
        return new String(buf.toByteArray(), StandardCharsets.UTF_8);
    }

    // All books in sorted order (BST in-order)
    public List<BookCatalog.Book> listBooks() {
        String out = capture(() -> catalog.printCatalog());
        List<BookCatalog.Book> books = new ArrayList<>();
        Pattern p = Pattern.compile("^ID: (\\d+) \\|");
        for (String line : out.split("\\R")) {
            Matcher m = p.matcher(line);
            if (m.find()) {
                BookCatalog.Book b = catalog.searchBook(Integer.parseInt(m.group(1)));
                if (b != null) books.add(b);
            }
        }
        return books;
    }

    // Recent transactions, newest first: {bookID, studentID, action, date}
    public List<String[]> listLogs() {
        String out = capture(() -> log.showRecentLogs());
        List<String[]> rows = new ArrayList<>();
        Pattern p = Pattern.compile("Book ID: (\\d+), Student ID: (-?\\d+), Action: (.*), Date: (\\d+)");
        for (String line : out.split("\\R")) {
            Matcher m = p.matcher(line);
            if (m.find()) {
                rows.add(new String[] { m.group(1), m.group(2), m.group(3), m.group(4) });
            }
        }
        return rows;
    }

    public int[][] overdueRows(int today) { return heap.getOverdueRows(today); }

    public int issuedCount() { return heap.getSize(); }
}
