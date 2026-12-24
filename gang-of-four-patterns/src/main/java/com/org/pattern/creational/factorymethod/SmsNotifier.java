package com.org.pattern.creational.factorymethod;

public class SmsNotifier extends Notifier {

    @Override
    protected Notification createNotification() {
        return new SmsNotification();
    }
}
