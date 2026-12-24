package com.org.pattern.behavioral.memento;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class EditorHistoryTest {

    @Test
    @DisplayName("Undo restores the last snapshot, and one undo too many changes nothing")
    void undoRestoresTheLastSnapshot() {
        TextEditor editor = new TextEditor();
        EditorHistory history = new EditorHistory();
        editor.type("Hello");
        history.push(editor.save());
        editor.type(", World");

        history.pop().ifPresent(editor::restore);
        assertThat(editor.getContent()).isEqualTo("Hello");

        history.pop().ifPresent(editor::restore);
        assertThat(editor.getContent()).isEqualTo("Hello");
    }
}
