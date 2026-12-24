package com.org.pattern.behavioral.iterator;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Iterator;
import java.util.NoSuchElementException;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class BookCollectionTest {

    private final Book first = new Book("Design Patterns", "GoF", 1994);
    private final Book second = new Book("Refactoring", "Martin Fowler", 1999);

    @Test
    @DisplayName("Forward and reverse traversals each keep their own position")
    void traversalsAreIndependent() {
        BookCollection library = new BookCollection();
        library.addBook(first);
        library.addBook(second);

        Iterator<Book> forward = library.iterator();
        Iterator<Book> reverse = library.reverseIterator();

        assertThat(forward.next()).isSameAs(first);
        assertThat(reverse.next()).isSameAs(second);
        assertThat(forward.next()).isSameAs(second);
        assertThat(reverse.next()).isSameAs(first);
        assertThat(reverse.hasNext()).isFalse();
        assertThatThrownBy(reverse::next).isInstanceOf(NoSuchElementException.class);
    }
}
