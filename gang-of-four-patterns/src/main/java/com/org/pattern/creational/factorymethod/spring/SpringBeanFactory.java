package com.org.pattern.creational.factorymethod.spring;

import org.springframework.beans.factory.BeanFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

/**
 * Spring Boot — Factory Method Pattern
 *
 * A @Bean method is a factory method in the everyday sense: callers ask for the interface,
 * and this one method decides which concrete class they get (by profile, property, classpath...).
 * - BeanFactory        → the interface callers ask: getBean(type)
 * - ApplicationContext → extends BeanFactory (creates singletons at startup, adds events, i18n)
 *
 * The GoF form, where a subclass overrides the creating method, is in Spring too:
 * AbstractFactoryBean.createInstance().
 */

// ── Product interface ─────────────────────────────────────────────────────────
interface NotificationSender {
    void send(String message);
}

// ── Concrete products ─────────────────────────────────────────────────────────
class EmailSender implements NotificationSender {
    @Override public void send(String message) {
        System.out.println("[EMAIL] " + message);
    }
}

class SmsSender implements NotificationSender {
    @Override public void send(String message) {
        System.out.println("[SMS] " + message);
    }
}

// ── Factory via @Configuration + @Bean ───────────────────────────────────────
@Configuration
class NotificationConfig {

    // The caller asks for NotificationSender,
    // this method decides WHICH concrete type to return.
    /** Defines the notification sender bean. */
    @Bean
    public NotificationSender notificationSender() {
        String channel = System.getProperty("notification.channel", "email");
        return switch (channel) {
            case "sms"   -> new SmsSender();
            default      -> new EmailSender();
        };
    }
}

// ── Spring BeanFactory as Factory Method ────────────────────────────────────
@Component
class AlertDispatcher {

    // BeanFactory itself is the factory — ask for a bean by type/name
    private final BeanFactory beanFactory;

    @Autowired
    public AlertDispatcher(BeanFactory beanFactory) {
        this.beanFactory = beanFactory;
    }

    /** Dispatches. */
    public void dispatch(String message) {
        // the caller names the interface only; notificationSender() above decided the class
        NotificationSender sender = beanFactory.getBean(NotificationSender.class);
        sender.send(message);
    }
}

public class SpringBeanFactory {

    /** Demoes. */
    public static void demo() {
        System.out.println("=== Spring Factory Method Pattern Demo ===");
        System.out.println("""
            The caller asks for the interface:
              NotificationSender sender = context.getBean(NotificationSender.class);
              // Spring returns EmailSender or SmsSender based on config — caller never knows which

            @Bean factory methods make the decision:
              @Bean
              public NotificationSender notificationSender() {
                  return channel.equals("sms") ? new SmsSender() : new EmailSender();
              }

            Spring Boot makes the choice declarative with conditions:
              @Bean @ConditionalOnProperty(name="feature.x", havingValue="true")
              public FeatureService featureService() { return new FeatureServiceImpl(); }
            """);
    }
}
