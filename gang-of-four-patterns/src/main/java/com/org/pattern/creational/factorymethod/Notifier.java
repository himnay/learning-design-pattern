package com.org.pattern.creational.factorymethod;

import java.util.List;

/**
 * The creator. {@link #notifyUser} is written once, against the {@link Notification} interface;
 * each subclass decides which notification it works with by overriding the factory method.
 */
public abstract class Notifier {

    public void notifyUser(String recipient, String message) {
        Notification notification = createNotification();
        notification.send(recipient, message);
    }

    /** The factory method. */
    protected abstract Notification createNotification();

    public static void demo() {
        System.out.println("=== Factory Method Pattern Demo ===");
        List<Notifier> notifiers = List.of(new EmailNotifier(), new SmsNotifier(), new PushNotifier());
        for (Notifier notifier : notifiers) {
            notifier.notifyUser("user@example.com", "Your order has been shipped!");
        }
    }
}
