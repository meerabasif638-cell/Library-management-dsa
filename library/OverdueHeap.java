package library;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

/**
 * Student 3: Overdue Fine and Auto-Issue (Min-Heap on due date).
 *
 * The heap stores every book that is currently issued.
 * The smallest due date (YYYYMMDD) is always at the top = the most overdue book.
 * Insert and remove are O(log n), peek is O(1).
 */
public class OverdueHeap {

    // ---------- Settings ----------
    private static final int MAX_ISSUED = 500;   // heap capacity
    public static final int LOAN_DAYS = 14;      // days a book can be kept
    public static final int FINE_PER_DAY = 10;   // Rs. per late day

    // ---------- Heap storage (3 parallel arrays, own implementation) ----------
    private int[] bookIDs = new int[MAX_ISSUED];
    private int[] studentIDs = new int[MAX_ISSUED];
    private int[] dueDates = new int[MAX_ISSUED];   // YYYYMMDD
    private int size = 0;

    // ---------- Other members' modules ----------
    private BookCatalog catalog;           // Amina (BST)
    private WaitingQueue waiting;          // Pakiza (Queue)
    private TransactionStack log;          // Pakiza (Stack)

    public OverdueHeap(BookCatalog catalog, WaitingQueue waiting, TransactionStack log) {
        this.catalog = catalog;
        this.waiting = waiting;
        this.log = log;
    }

    // =====================================================
    //  Heap basics
    // =====================================================

    private int parent(int i) { return (i - 1) / 2; }
    private int leftChild(int i) { return 2 * i + 1; }
    private int rightChild(int i) { return 2 * i + 2; }

    private void swap(int i, int j) {
        int b = bookIDs[i];     bookIDs[i] = bookIDs[j];         bookIDs[j] = b;
        int s = studentIDs[i];  studentIDs[i] = studentIDs[j];   studentIDs[j] = s;
        int d = dueDates[i];    dueDates[i] = dueDates[j];       dueDates[j] = d;
    }

    // Move an element up while it is smaller than its parent
    private void heapifyUp(int i) {
        while (i > 0 && dueDates[i] < dueDates[parent(i)]) {
            swap(i, parent(i));
            i = parent(i);
        }
    }

    // Move an element down while a child is smaller
    private void heapifyDown(int i) {
        while (true) {
            int smallest = i;
            int l = leftChild(i);
            int r = rightChild(i);

            if (l < size && dueDates[l] < dueDates[smallest]) smallest = l;
            if (r < size && dueDates[r] < dueDates[smallest]) smallest = r;

            if (smallest == i) return;

            swap(i, smallest);
            i = smallest;
        }
    }

    public boolean isEmpty() { return size == 0; }

    public int getSize() { return size; }

    // 1. Add an issued book to the heap (heapify up)
    public boolean insertIssuedBook(int bookID, int studentID, int dueDate) {
        if (size == MAX_ISSUED) {
            System.out.println("Heap is full. Cannot track more issued books.");
            return false;
        }
        bookIDs[size] = bookID;
        studentIDs[size] = studentID;
        dueDates[size] = dueDate;
        size++;
        heapifyUp(size - 1);
        return true;
    }

    // 2. Peek: most overdue book {bookID, studentID, dueDate}, or null if empty
    public int[] getMostOverdue() {
        if (size == 0) return null;
        return new int[] { bookIDs[0], studentIDs[0], dueDates[0] };
    }

    // 3. Remove and return the most overdue book (heapify down)
    public int[] removeMostOverdue() {
        if (size == 0) return null;
        int[] top = { bookIDs[0], studentIDs[0], dueDates[0] };
        removeAt(0);
        return top;
    }

    // Remove the element at any index (used by returnBook)
    private void removeAt(int index) {
        size--;
        if (index == size) return;          // it was the last element

        // Put the last element in the hole, then fix the heap in the right direction
        bookIDs[index] = bookIDs[size];
        studentIDs[index] = studentIDs[size];
        dueDates[index] = dueDates[size];

        heapifyUp(index);
        heapifyDown(index);
    }

    // Find the position of an issued (book, student) pair, -1 if not found
    private int findIssued(int bookID, int studentID) {
        for (int i = 0; i < size; i++) {
            if (bookIDs[i] == bookID && studentIDs[i] == studentID) return i;
        }
        return -1;
    }

    // =====================================================
    //  Dates and fine
    // =====================================================

    // YYYYMMDD int -> LocalDate
    private static LocalDate toDate(int yyyymmdd) {
        return LocalDate.of(yyyymmdd / 10000, (yyyymmdd / 100) % 100, yyyymmdd % 100);
    }

    // LocalDate -> YYYYMMDD int
    private static int toInt(LocalDate d) {
        return d.getYear() * 10000 + d.getMonthValue() * 100 + d.getDayOfMonth();
    }

    // Is this a real date like 20261215 ?
    public static boolean isValidDate(int yyyymmdd) {
        try {
            LocalDate.of(yyyymmdd / 10000, (yyyymmdd / 100) % 100, yyyymmdd % 100);
            return yyyymmdd >= 10000101;
        } catch (Exception e) {
            return false;
        }
    }

    // Add days to a YYYYMMDD date
    public static int addDays(int yyyymmdd, int days) {
        return toInt(toDate(yyyymmdd).plusDays(days));
    }

    // Number of days late (0 if not late)
    public static int daysLate(int dueDate, int today) {
        long days = ChronoUnit.DAYS.between(toDate(dueDate), toDate(today));
        return (int) Math.max(0, days);
    }

    // 4. Fine = max(0, days late) * rate
    public int calculateFine(int dueDate, int today) {
        return daysLate(dueDate, today) * FINE_PER_DAY;
    }

    // =====================================================
    //  Display
    // =====================================================

    // 5. Show overdue books, most overdue first.
    //    We work on a copy of the heap, so the real heap is not changed.
    public void displayOverdueBooks(int today) {
        if (size == 0) {
            System.out.println("No books are currently issued.");
            return;
        }

        OverdueHeap copy = new OverdueHeap(catalog, waiting, log);
        for (int i = 0; i < size; i++) {
            copy.insertIssuedBook(bookIDs[i], studentIDs[i], dueDates[i]);
        }

        System.out.println("Overdue books (most overdue first), today = " + today + ":");
        int count = 0;
        while (!copy.isEmpty()) {
            int[] e = copy.removeMostOverdue();
            if (e[2] >= today) break;   // everything left is not overdue yet
            count++;
            System.out.println(count + ". Book ID: " + e[0]
                    + " | Student ID: " + e[1]
                    + " | Due: " + formatDate(e[2])
                    + " | Days late: " + daysLate(e[2], today)
                    + " | Fine: Rs. " + calculateFine(e[2], today));
        }
        if (count == 0) System.out.println("No overdue books.");
    }

    // Show every issued book in heap order (for demo / debugging)
    public void displayAllIssued() {
        if (size == 0) {
            System.out.println("No books are currently issued.");
            return;
        }
        System.out.println("Issued books (heap order):");
        for (int i = 0; i < size; i++) {
            System.out.println("Book ID: " + bookIDs[i] + " | Student ID: " + studentIDs[i] + " | Due: " + dueDates[i]);
        }
    }

    // =====================================================
    //  Issue, return, auto-issue (uses Amina's and Pakiza's code)
    // =====================================================

    // Result of an action: ok = it worked, message = text to show the user
    public static class Result {
        public final boolean ok;
        public final String message;

        public Result(boolean ok, String message) {
            this.ok = ok;
            this.message = message;
        }
    }

    // YYYYMMDD number -> readable text like 2026-12-15
    public static String formatDate(int yyyymmdd) {
        int y = yyyymmdd / 10000;
        int m = (yyyymmdd / 100) % 100;
        int d = yyyymmdd % 100;
        return y + "-" + (m < 10 ? "0" : "") + m + "-" + (d < 10 ? "0" : "") + d;
    }

    // Overdue rows, most overdue first: {bookID, studentID, dueDate, daysLate, fine}
    // Works on a copy of the heap, so the real heap is not changed.
    public int[][] getOverdueRows(int today) {
        OverdueHeap copy = new OverdueHeap(catalog, waiting, log);
        for (int i = 0; i < size; i++) {
            copy.insertIssuedBook(bookIDs[i], studentIDs[i], dueDates[i]);
        }

        int[][] rows = new int[size][];
        int count = 0;
        while (!copy.isEmpty()) {
            int[] e = copy.removeMostOverdue();
            if (e[2] >= today) break;   // the rest are not overdue yet
            rows[count++] = new int[] { e[0], e[1], e[2], daysLate(e[2], today), calculateFine(e[2], today) };
        }

        int[][] result = new int[count][];
        for (int i = 0; i < count; i++) result[i] = rows[i];
        return result;
    }

    // Issue a book. If no copy is free, the student joins the waiting queue.
    public Result issueBook(int bookID, int studentID, int today) {
        if (bookID <= 0 || studentID <= 0) {
            return new Result(false, "Book ID and Student ID must be 1 or more.");
        }
        BookCatalog.Book book = catalog.searchBook(bookID);
        if (book == null) {
            return new Result(false, "Book " + bookID + " was not found in the catalog. Please add the book first.");
        }
        if (findIssued(bookID, studentID) != -1) {
            return new Result(false, "Student " + studentID + " already has \"" + book.title + "\" issued.");
        }

        if (catalog.isAvailable(bookID)) {
            if (size == MAX_ISSUED) {
                return new Result(false, "Too many books are issued at once. Return some books first.");
            }
            catalog.markIssued(bookID);
            int due = addDays(today, LOAN_DAYS);
            insertIssuedBook(bookID, studentID, due);
            log.pushLog(bookID, studentID, "ISSUE", today);
            return new Result(true, "Issued \"" + book.title + "\" (Book " + bookID + ") to student " + studentID
                    + ".\nDue date: " + formatDate(due));
        } else {
            waiting.enqueueWaiting(bookID, studentID);
            log.pushLog(bookID, studentID, "WAITLIST", today);
            return new Result(true, "No copy of \"" + book.title + "\" is free right now.\nStudent " + studentID
                    + " was added to the waiting list.");
        }
    }

    // Return a book: calculate fine, then auto-issue to the first waiting student.
    public Result returnBook(int bookID, int studentID, int today) {
        if (bookID <= 0 || studentID <= 0) {
            return new Result(false, "Book ID and Student ID must be 1 or more.");
        }
        int index = findIssued(bookID, studentID);
        if (index == -1) {
            return new Result(false, "Student " + studentID + " has not issued book " + bookID
                    + ". Please check both IDs.");
        }

        BookCatalog.Book book = catalog.searchBook(bookID);
        String title = (book == null) ? "Book " + bookID : "\"" + book.title + "\"";

        int due = dueDates[index];
        int fine = calculateFine(due, today);
        removeAt(index);
        catalog.markReturned(bookID);
        log.pushLog(bookID, studentID, "RETURN", today);

        StringBuilder msg = new StringBuilder();
        msg.append(title).append(" returned by student ").append(studentID).append(".");
        if (fine > 0) {
            msg.append("\nOverdue by ").append(daysLate(due, today)).append(" day(s). Fine: Rs. ").append(fine);
        } else {
            msg.append("\nReturned on time. No fine.");
        }

        String auto = autoIssue(bookID, today);
        if (!auto.isEmpty()) msg.append("\n").append(auto);

        return new Result(true, msg.toString());
    }

    // 6. Give the returned book to the first student in the waiting queue.
    //    Returns a message, or "" if nobody was waiting.
    public String autoIssue(int bookID, int today) {
        if (!waiting.hasWaiting(bookID)) return "";     // nobody is waiting

        int nextStudent = waiting.dequeueWaiting(bookID);
        if (nextStudent == -1) return "";

        if (!catalog.markIssued(bookID)) {              // should not happen, but be safe
            waiting.enqueueWaiting(bookID, nextStudent);
            return "";
        }

        int due = addDays(today, LOAN_DAYS);
        insertIssuedBook(bookID, nextStudent, due);
        log.pushLog(bookID, nextStudent, "AUTO-ISSUE", today);
        return "Auto-issued to waiting student " + nextStudent + ". Due date: " + formatDate(due);
    }
}
