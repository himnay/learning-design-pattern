package com.org.pattern.structural.flyweight;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TreeFactoryTest {

    @Test
    @DisplayName("Equal intrinsic state shares one TreeType")
    void sharesEqualTypes() {
        assertThat(TreeFactory.getTreeType("Oak", "Green", "rough"))
                .isSameAs(TreeFactory.getTreeType("Oak", "Green", "rough"));
    }

    @Test
    @DisplayName("A hyphen in a value does not make two different types share one object")
    void keepsDifferentTypesApart() {
        assertThat(TreeFactory.getTreeType("Oak", "Dark-Green", "rough"))
                .isNotSameAs(TreeFactory.getTreeType("Oak-Dark", "Green", "rough"));
    }
}
