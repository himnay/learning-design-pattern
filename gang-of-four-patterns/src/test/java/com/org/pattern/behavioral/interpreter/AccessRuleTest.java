package com.org.pattern.behavioral.interpreter;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class AccessRuleTest {

    /** (ADMIN OR MANAGER) AND ACTIVE */
    private final Expression canAccess = new AndExpression(
            new OrExpression(new TerminalExpression("ADMIN"), new TerminalExpression("MANAGER")),
            new TerminalExpression("ACTIVE"));

    @Test
    @DisplayName("The rule needs one of the roles and the ACTIVE status")
    void evaluatesTheTree() {
        assertThat(canAccess.interpret("ADMIN ACTIVE")).isTrue();
        assertThat(canAccess.interpret("MANAGER ACTIVE")).isTrue();
        assertThat(canAccess.interpret("USER ACTIVE")).isFalse();
        assertThat(canAccess.interpret("ADMIN SUSPENDED")).isFalse();
    }

    @Test
    @DisplayName("A token matches whole words only: INACTIVE is not ACTIVE")
    void doesNotMatchPartOfAWord() {
        assertThat(canAccess.interpret("ADMIN INACTIVE")).isFalse();
    }
}
