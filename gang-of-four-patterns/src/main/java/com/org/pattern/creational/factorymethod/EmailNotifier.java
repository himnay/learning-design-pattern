package com.org.pattern.creational.factorymethod;

public class EmailNotifier extends Notifier {

    @Override
    protected Notification createNotification() {
        return new EmailNotification();
    }
}
