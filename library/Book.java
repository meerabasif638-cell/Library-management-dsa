package library;

public class Book {
    public int id;
    public String title;
    public int dueDate;   // YYYYMMDD, e.g. 20261215
    public int studentID;
    public boolean available = true;

    public Book(int id, String title) {
        this.id = id;
        this.title = title;
    }
}
