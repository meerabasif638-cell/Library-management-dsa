# Library Management System — Queue and Stack Modules

## Overview

This module is part of the **Library Book Issue, Return, and Fine Management System**.

It implements two data structures in Java:

- **Waiting Queue:** Manages students waiting for unavailable books.
- **Transaction Stack:** Stores book issue and return records, displaying the newest records first.

Both data structures are implemented using arrays without Java's built-in `Queue` or `Stack` classes.

## Project Files

| File | Description |
|---|---|
| `WaitingQueue.java` | Maintains a separate waiting queue for each book. |
| `TransactionStack.java` | Stores and displays transaction logs. |

## 1. Waiting Queue

The waiting queue follows **FIFO (First In, First Out)**. The student who joins first is served first.

Each book has its own waiting list, so students waiting for different books are kept separate.

### Methods

| Method | Description |
|---|---|
| `enqueueWaiting(int bookID, int studentID)` | Adds a student to the end of a book's waiting queue. |
| `dequeueWaiting(int bookID)` | Removes and returns the first waiting student's ID. Returns `-1` if the queue is empty. |
| `hasWaiting(int bookID)` | Returns `true` if a student is waiting for the book; otherwise, returns `false`. |

### Example

```java
WaitingQueue queue = new WaitingQueue();

queue.enqueueWaiting(10, 101);
queue.enqueueWaiting(10, 102);

int studentID = queue.dequeueWaiting(10); // Returns 101