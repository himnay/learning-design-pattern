package com.org.pattern.behavioral.observer;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

public class StockMarket {

    private final String symbol;
    private double price;
    // copy-on-write: an observer may subscribe or unsubscribe while it is being notified
    private final List<StockObserver> observers = new CopyOnWriteArrayList<>();

    public StockMarket(String symbol, double initialPrice) {
        this.symbol = symbol;
        this.price = initialPrice;
    }

    /** Subscribes. */
    public void subscribe(StockObserver observer) {
        observers.add(observer);
    }

    /** Unsubscribes. */
    public void unsubscribe(StockObserver observer) {
        observers.remove(observer);
    }

    public void setPrice(double newPrice) {
        double change = newPrice - price;
        this.price = newPrice;
        notifyObservers(change);
    }

    private void notifyObservers(double change) {
        observers.forEach(o -> o.onPriceChanged(symbol, price, change));
    }
}
