package com.org.pattern.behavioral.iterator;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.NoSuchElementException;

/**
 * Iterator — provides a way to sequentially access elements without exposing the underlying collection.
 *
 * Real-world analogy: Iterating over a library's book catalog with different traversal strategies.
 */
public class BookCollection implements Iterable<Book> {

    private final List<Book> books = new ArrayList<>();

    /** Adds book. */
    public void addBook(Book book) {
        books.add(book);
    }

    @Override
    public Iterator<Book> iterator() {
        return books.iterator();
    }

    /** The iterator holds the position, so any number of traversals can run at the same time. */
    public Iterator<Book> reverseIterator() {
        return new Iterator<>() {
            private int next = books.size() - 1;

            @Override
            public boolean hasNext() {
                return next >= 0;
            }

            @Override
            public Book next() {
                if (!hasNext()) throw new NoSuchElementException();
                return books.get(next--);
            }
        };
    }

    /** Demoes. */
    public static void demo() {
        System.out.println("=== Iterator Pattern Demo ===");
        BookCollection library = new BookCollection();
        library.addBook(new Book("Design Patterns", "GoF", 1994));
        library.addBook(new Book("Clean Code", "Robert Martin", 2008));
        library.addBook(new Book("Refactoring", "Martin Fowler", 1999));

        System.out.println("Forward:");
        for (Book book : library) {
            System.out.println("  " + book);
        }

        System.out.println("Reverse:");
        var iter = library.reverseIterator();
        while (iter.hasNext()) {
            System.out.println("  " + iter.next());
        }
    }
}
