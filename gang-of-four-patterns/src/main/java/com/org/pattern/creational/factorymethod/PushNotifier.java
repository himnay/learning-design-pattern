package com.org.pattern.creational.factorymethod;

public class PushNotifier extends Notifier {

    @Override
    protected Notification createNotification() {
        return new PushNotification();
    }
}
