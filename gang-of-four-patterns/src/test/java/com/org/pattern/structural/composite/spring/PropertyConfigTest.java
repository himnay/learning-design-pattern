package com.org.pattern.structural.composite.spring;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.core.env.CompositePropertySource;

import static org.assertj.core.api.Assertions.assertThat;

class PropertyConfigTest {

    private final CompositePropertySource composite = new PropertyConfig().compositeSource();

    @Test
    @DisplayName("The override wins; keys it does not hold fall through to the defaults")
    void firstMatchWins() {
        assertThat(composite.getProperty("app.timeout")).isEqualTo("10s");
        assertThat(composite.getProperty("app.retries")).isEqualTo("3");
    }
}
