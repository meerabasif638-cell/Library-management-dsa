package library;

public class WaitingQueue {

    // Maximum number of different books with waiting lists
    private static final int MAX_BOOKS = 100;

    // Maximum students waiting for one book
    private static final int MAX_WAITING = 100;

    // Each row represents one book's waiting queue
    private int[][] waitingStudents = new int[MAX_BOOKS][MAX_WAITING];

    // Stores the book ID for each row
    private int[] bookIDs = new int[MAX_BOOKS];

    // Number of students currently waiting for each book
    private int[] counts = new int[MAX_BOOKS];

    // Finds the row belonging to a book
    private int findBookIndex(int bookID) {
        for (int i = 0; i < MAX_BOOKS; i++) {
            if (bookIDs[i] == bookID) {
                return i;
            }
        }

        return -1; // Book does not have a queue yet
    }

    // Finds an existing queue or creates a new one
    private int getOrCreateBookIndex(int bookID) {
        int index = findBookIndex(bookID);

        if (index != -1) {
            return index;
        }

        // Find an unused row
        for (int i = 0; i < MAX_BOOKS; i++) {
            if (bookIDs[i] == 0) {
                bookIDs[i] = bookID;
                return i;
            }
        }

        throw new IllegalStateException("No more book queues available.");
    }

    // Adds a student to the end of a book's waiting queue
    public void enqueueWaiting(int bookID, int studentID) {
        int index = getOrCreateBookIndex(bookID);

        if (counts[index] == MAX_WAITING) {
            throw new IllegalStateException("This book's waiting queue is full.");
        }

        // Add the student after the last waiting student
        waitingStudents[index][counts[index]] = studentID;
        counts[index]++;
    }

    // Removes and returns the first waiting student
    public int dequeueWaiting(int bookID) {
        int index = findBookIndex(bookID);

        // No queue or an empty queue
        if (index == -1 || counts[index] == 0) {
            return -1;
        }

        // The first student is at position 0
        int firstStudent = waitingStudents[index][0];

        // Move everyone one position forward
        for (int i = 0; i < counts[index] - 1; i++) {
            waitingStudents[index][i] = waitingStudents[index][i + 1];
        }

        counts[index]--;

        return firstStudent;
    }

    // Checks whether any student is waiting for this book
    public boolean hasWaiting(int bookID) {
        int index = findBookIndex(bookID);

        return index != -1 && counts[index] > 0;
    }
}
