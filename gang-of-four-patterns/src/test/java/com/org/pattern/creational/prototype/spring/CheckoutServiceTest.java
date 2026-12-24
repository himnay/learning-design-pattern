package com.org.pattern.creational.prototype.spring;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
class CheckoutServiceTest {

    @Autowired
    private CheckoutService checkoutService;

    @Test
    @DisplayName("Every createCart() call returns a new cart")
    void createsANewCartEachTime() {
        assertThat(checkoutService.createCart()).isNotSameAs(checkoutService.createCart());
    }
}
