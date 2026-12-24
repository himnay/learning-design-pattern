package com.org.pattern.behavioral.interpreter;

import java.util.List;

public class TerminalExpression implements Expression {

    private final String data;

    public TerminalExpression(String data) {
        this.data = data;
    }

    @Override
    public boolean interpret(String context) {
        // whole words only: a plain context.contains("ACTIVE") would also accept INACTIVE
        return List.of(context.split("\\s+")).contains(data);
    }
}
