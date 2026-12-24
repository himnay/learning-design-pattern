package com.org.pattern.creational.singleton.spring;

import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

/**
 * Spring Boot — Singleton Pattern
 *
 * Spring applies Singleton as its DEFAULT bean scope. Every @Bean, @Component,
 * @Service, @Repository, and @Controller is a singleton within the ApplicationContext
 * unless explicitly scoped otherwise.
 *
 * You never manage the instance — the IoC container does. The promise is one instance per bean
 * definition per container, not one per JVM as in the GoF pattern. All threads share that instance,
 * so keep its fields immutable.
 */

// ── The singleton bean (a @Bean method in a @Configuration class works the same) ─
@Component
class EmailService {

    public EmailService() {
        System.out.println("EmailService created once by Spring IoC");
    }

    /** Sends. */
    public void send(String to, String body) {
        System.out.println("Email -> " + to + ": " + body);
    }
}

// ── Consumer ─────────────────────────────────────────────────────────────────
// Explicit bean name — this demo package and the observer-pattern demo package both
// declare a class named OrderService; without distinct names, component-scanning both
// under the same context throws ConflictingBeanDefinitionException (default bean name
// is derived from the simple class name, so both would collide on "orderService").
@Service("singletonDemoOrderService")
class OrderService {

    private final EmailService emailService; // Spring injects the SAME singleton

    public OrderService(EmailService emailService) {
        this.emailService = emailService;
    }

    /** Handles place order. */
    public void placeOrder(String userId) {
        emailService.send(userId, "Your order is confirmed.");
    }
}

// ── Demo (illustrates how Spring resolves singletons) ────────────────────────
public class SpringSingletonBean {

    /** Demoes. */
    public static void demo() {
        System.out.println("=== Spring Singleton Bean Demo ===");
        System.out.println("""
            In a real Spring Boot app:
              @Autowired EmailService a;
              @Autowired EmailService b;
              System.out.println(a == b); // true — same instance from ApplicationContext

            Spring creates it once per context, safely, even with many threads,
            without any volatile / synchronized / double-check boilerplate.
            """);
    }
}
