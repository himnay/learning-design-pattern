package com.org.pattern.behavioral.observer;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StockMarketTest {

    @Test
    @DisplayName("An observer may unsubscribe itself while it is being notified")
    void observerCanUnsubscribeDuringNotification() {
        StockMarket market = new StockMarket("AAPL", 100);
        List<String> calls = new ArrayList<>();
        market.subscribe(new StockObserver() {
            @Override
            public void onPriceChanged(String symbol, double newPrice, double change) {
                calls.add("once");
                market.unsubscribe(this);
            }
        });
        market.subscribe((symbol, newPrice, change) -> calls.add("always"));
        market.subscribe((symbol, newPrice, change) -> calls.add("always"));

        market.setPrice(101);
        market.setPrice(102);

        assertThat(calls).containsExactly("once", "always", "always", "always", "always");
    }
}
