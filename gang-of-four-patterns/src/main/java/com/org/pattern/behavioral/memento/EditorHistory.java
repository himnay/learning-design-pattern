package com.org.pattern.behavioral.memento;

import com.org.pattern.behavioral.memento.TextEditor.EditorMemento;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Optional;

public class EditorHistory {

    private final Deque<EditorMemento> history = new ArrayDeque<>();

    /** Pushes. */
    public void push(EditorMemento memento) {
        history.push(memento);
    }

    /** Empty when there is nothing left to undo. */
    public Optional<EditorMemento> pop() {
        return Optional.ofNullable(history.poll());
    }

    /** Demoes. */
    public static void demo() {
        System.out.println("=== Memento Pattern Demo ===");
        TextEditor editor = new TextEditor();
        EditorHistory history = new EditorHistory();

        editor.type("Hello");
        history.push(editor.save());
        System.out.println("After 'Hello': " + editor);

        editor.type(", World");
        history.push(editor.save());
        System.out.println("After ', World': " + editor);

        editor.type("!!!");
        System.out.println("After '!!!': " + editor);

        System.out.print("Undo -> ");
        history.pop().ifPresent(editor::restore);
        System.out.println(editor);

        System.out.print("Undo -> ");
        history.pop().ifPresent(editor::restore);
        System.out.println(editor);
    }
}
