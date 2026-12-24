package com.org.pattern.creational.factorymethod;

import java.util.Locale;

/**
 * A Simple Factory, kept next to {@link Notifier} for comparison: one static method with a switch.
 * It is not the Factory Method pattern, because no subclass decides anything and a new channel
 * means editing this switch.
 */
public class NotificationFactory {

    /** Creates. */
    public static Notification create(String channel) {
        return switch (channel.toUpperCase(Locale.ROOT)) {
            case "EMAIL" -> new EmailNotification();
            case "SMS"   -> new SmsNotification();
            case "PUSH"  -> new PushNotification();
            default      -> throw new IllegalArgumentException("Unknown channel: " + channel);
        };
    }

    /** Demoes. */
    public static void demo() {
        System.out.println("=== Simple Factory Demo ===");
        String[] channels = {"EMAIL", "SMS", "PUSH"};
        for (String channel : channels) {
            Notification n = NotificationFactory.create(channel);
            n.send("user@example.com", "Your order has been shipped!");
        }
    }
}
