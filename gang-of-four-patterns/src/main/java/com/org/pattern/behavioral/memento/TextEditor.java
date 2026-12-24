package com.org.pattern.behavioral.memento;

/**
 * Memento — captures an object's internal state so it can be restored later.
 *
 * Real-world analogy: Undo in a text editor.
 */
public class TextEditor {

    private String content = "";
    private int cursorPosition = 0;

    /** Handles type. */
    public void type(String text) {
        content = content.substring(0, cursorPosition) + text + content.substring(cursorPosition);
        cursorPosition += text.length();
    }

    /** Saves. */
    public EditorMemento save() {
        return new EditorMemento(content, cursorPosition);
    }

    /** Restores. */
    public void restore(EditorMemento memento) {
        this.content = memento.content;
        this.cursorPosition = memento.cursorPosition;
    }

    public String getContent() { return content; }

    /**
     * The snapshot. Everything in it is private, and Java lets only the enclosing TextEditor read a
     * nested class's private members: other classes can hold a memento but not look inside.
     */
    public static final class EditorMemento {

        private final String content;
        private final int cursorPosition;

        private EditorMemento(String content, int cursorPosition) {
            this.content = content;
            this.cursorPosition = cursorPosition;
        }
    }

    @Override
    public String toString() {
        return "Editor{content='" + content + "', cursor=" + cursorPosition + "}";
    }
}
