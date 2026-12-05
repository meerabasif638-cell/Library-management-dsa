# Library Management System — Queue and Stack Modules

Overview

This module is part of the Library Book Issue, Return, and Fine Management System. It implements two data structures in Java:

- Waiting Queue: Manages students waiting for unavailable books.
- Transaction Stack: Stores book issue and return records, with the most recent records displayed first.

Both structures are implemented using arrays without Java's built-in "Queue" or "Stack" classes.

Files

File| Description
"WaitingQueue.java"| Maintains separate waiting queues for different books.
"TransactionStack.java"| Stores and displays transaction logs.

1. Waiting Queue

The waiting queue follows FIFO (First In, First Out). The student who joins the queue first is served first.

Each book has a separate waiting list, so students waiting for one book are not mixed with students waiting for another.

Methods

Method| Description
"enqueueWaiting(int bookID, int studentID)"| Adds a student to the end of a book's waiting queue.
"dequeueWaiting(int bookID)"| Removes and returns the first waiting student's ID. Returns "-1" if the queue is empty.
"hasWaiting(int bookID)"| Returns "true" if at least one student is waiting for the book; otherwise returns "false".

Example

WaitingQueue queue = new WaitingQueue();

queue.enqueueWaiting(10, 101);
queue.enqueueWaiting(10, 102);

int studentID = queue.dequeueWaiting(10); // Returns 101

2. Transaction Stack

The transaction stack follows LIFO (Last In, First Out). The most recently added transaction is displayed first.

Each transaction stores the book ID, student ID, action, and date.

Methods

Method| Description
"pushLog(int bookID, int studentID, String action, int date)"| Adds an issue or return record to the stack.
"showRecentLogs()"| Displays transaction records from newest to oldest.

The date is stored as an integer in "YYYYMMDD" format, for example "20261215".

Example

TransactionStack logs = new TransactionStack();

logs.pushLog(10, 101, "ISSUED", 20261215);
logs.pushLog(10, 101, "RETURNED", 20261220);

logs.showRecentLogs();

The return record is displayed before the issue record because it was added later.

Implementation Details

- The waiting queue supports up to 100 book queues.
- Each book's waiting queue can hold up to 100 students.
- The transaction stack stores up to 500 records.
- When the transaction stack is full, the oldest record is removed to make room for a new one.
- Book ID "0" is reserved to identify an unused queue row.

Testing

The modules can be tested using a separate Java test file that creates objects and calls their methods.

Compile the module files and test file:

javac WaitingQueue.java TransactionStack.java Test.java

Run the test:

java Test

"Test.java" is for local testing and is not part of these two module files.

Integration

The main library system can use the waiting queue when a book is unavailable. When the book is returned, the system can retrieve the first waiting student and record the transaction using the stack.

These modules provide the waiting-list and transaction-log functionality for integration with the other components of the Library Management System.