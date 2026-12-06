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
    private LocalDate toDate(int yyyymmdd) {
        return LocalDate.of(yyyymmdd / 10000, (yyyymmdd / 100) % 100, yyyymmdd % 100);
    }

    // LocalDate -> YYYYMMDD int
    private int toInt(LocalDate d) {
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
    public int addDays(int yyyymmdd, int days) {
        return toInt(toDate(yyyymmdd).plusDays(days));
    }

    // Number of days late (0 if not late)
    public int daysLate(int dueDate, int today) {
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
                    + " | Due: " + e[2]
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

    // Issue a book. If no copy is free, the student joins the waiting queue.
    public void issueBook(int bookID, int studentID, int today) {
        if (bookID <= 0 || studentID <= 0) {
            System.out.println("Book ID and Student ID must be 1 or more.");
            return;
        }
        if (catalog.searchBook(bookID) == null) {
            System.out.println("Book " + bookID + " is not in the catalog.");
            return;
        }
        if (findIssued(bookID, studentID) != -1) {
            System.out.println("Student " + studentID + " already has book " + bookID + ".");
            return;
        }

        if (catalog.isAvailable(bookID)) {
            catalog.markIssued(bookID);
            int due = addDays(today, LOAN_DAYS);
            insertIssuedBook(bookID, studentID, due);
            log.pushLog(bookID, studentID, "ISSUE", today);
            System.out.println("Book " + bookID + " issued to student " + studentID + ". Due date: " + due);
        } else {
            waiting.enqueueWaiting(bookID, studentID);
            log.pushLog(bookID, studentID, "WAITLIST", today);
            System.out.println("No copy available. Student " + studentID + " added to the waiting list for book " + bookID + ".");
        }
    }

    // Return a book: calculate fine, then auto-issue to the first waiting student.
    public void returnBook(int bookID, int studentID, int today) {
        int index = findIssued(bookID, studentID);
        if (index == -1) {
            System.out.println("Student " + studentID + " has not issued book " + bookID + ".");
            return;
        }

        int due = dueDates[index];
        int fine = calculateFine(due, today);
        removeAt(index);
        catalog.markReturned(bookID);
        log.pushLog(bookID, studentID, "RETURN", today);

        System.out.println("Book " + bookID + " returned by student " + studentID + ".");
        if (fine > 0) {
            System.out.println("Overdue by " + daysLate(due, today) + " day(s). Fine: Rs. " + fine);
        } else {
            System.out.println("Returned on time. No fine.");
        }

        autoIssue(bookID, today);
    }

    // 6. Give the returned book to the first student in the waiting queue
    public void autoIssue(int bookID, int today) {
        if (!waiting.hasWaiting(bookID)) return;     // nobody is waiting

        int nextStudent = waiting.dequeueWaiting(bookID);
        if (nextStudent == -1) return;

        if (!catalog.markIssued(bookID)) {           // should not happen, but be safe
            waiting.enqueueWaiting(bookID, nextStudent);
            return;
        }

        int due = addDays(today, LOAN_DAYS);
        insertIssuedBook(bookID, nextStudent, due);
        log.pushLog(bookID, nextStudent, "AUTO-ISSUE", today);
        System.out.println("Auto-issued book " + bookID + " to waiting student " + nextStudent + ". Due date: " + due);
    }
}
