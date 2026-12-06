package library;
public class BookCatalog {

    // Inner class for Book
    public static class Book {
        public int bookID;
        public String isbn;
        public String title;
        public String author;
        public int totalCopies;
        public int availableCopies;

        public Book(int bookID, String isbn, String title, String author, int totalCopies) {
            this.bookID = bookID;
            this.isbn = isbn;
            this.title = title;
            this.author = author;
            this.totalCopies = totalCopies;
            this.availableCopies = totalCopies;
        }
    }

    // Node for BST
    private static class BSTNode {
        Book data;
        BSTNode left, right;
        BSTNode(Book data) { this.data = data; }
    }

    private BSTNode root;

    public BookCatalog() { root = null; }

    // 1. addBook
    public boolean addBook(int bookID, String isbn, String title, String author, int totalCopies) {
        if (searchBook(bookID) != null) return false; // Duplicate
        Book b = new Book(bookID, isbn, title, author, totalCopies);
        root = insertRec(root, b);
        return true;
    }

    private BSTNode insertRec(BSTNode node, Book b) {
        if (node == null) return new BSTNode(b);
        if (b.bookID < node.data.bookID)      node.left  = insertRec(node.left,  b);
        else if (b.bookID > node.data.bookID) node.right = insertRec(node.right, b);
        return node;
    }

    // 2. searchBook (returns null if not found)
    public Book searchBook(int bookID) {
        BSTNode cur = root;
        while (cur != null) {
            if (bookID == cur.data.bookID) return cur.data;
            else if (bookID < cur.data.bookID) cur = cur.left;
            else cur = cur.right;
        }
        return null;
    }

    // 3. deleteBook
    public boolean deleteBook(int bookID) {
        if (searchBook(bookID) == null) return false;
        root = deleteRec(root, bookID);
        return true;
    }

    private BSTNode deleteRec(BSTNode node, int bookID) {
        if (node == null) return null;
        if (bookID < node.data.bookID)      node.left  = deleteRec(node.left,  bookID);
        else if (bookID > node.data.bookID) node.right = deleteRec(node.right, bookID);
        else {
            if (node.left == null)  return node.right;
            if (node.right == null) return node.left;
            BSTNode succ = minValue(node.right);
            node.data  = succ.data;
            node.right = deleteRec(node.right, succ.data.bookID);
        }
        return node;
    }

    private BSTNode minValue(BSTNode node) {
        while (node.left != null) node = node.left;
        return node;
    }

    // 4. isAvailable
    public boolean isAvailable(int bookID) {
        Book b = searchBook(bookID);
        return b != null && b.availableCopies > 0;
    }

    // 5. markIssued
    public boolean markIssued(int bookID) {
        Book b = searchBook(bookID);
        if (b == null || b.availableCopies <= 0) return false;
        b.availableCopies--;
        return true;
    }

    // 6. markReturned
    public boolean markReturned(int bookID) {
        Book b = searchBook(bookID);
        if (b == null || b.availableCopies >= b.totalCopies) return false;
        b.availableCopies++;
        return true;
    }

    // 7. printCatalog (sorted)
    public void printCatalog() {
        if (root == null) { 
            System.out.println("(Catalog is empty)"); 
            return; 
        }
        inorderRec(root);
    }

    private void inorderRec(BSTNode node) {
        if (node == null) return;
        inorderRec(node.left);
        System.out.println("ID: " + node.data.bookID + " | Title: " + node.data.title + " | Available: " + node.data.availableCopies);
        inorderRec(node.right);
    }
}