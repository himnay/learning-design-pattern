package com.org.pattern.creational.prototype.spring;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.config.ConfigurableBeanFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Service;

/**
 * Spring Boot — Prototype Pattern
 *
 * Spring's @Scope("prototype") shares the name and the goal (a new object for every caller)
 * but not the mechanism: nothing is copied. Every getBean() call, and every injection point,
 * makes Spring build a new instance from the bean definition.
 *
 * Use cases:
 *   - Stateful beans (shopping cart, request context, user session data)
 *   - Report generators, batch job steps, connection wrappers
 *
 * Gotcha: injecting a prototype into a singleton via @Autowired only creates
 * ONE prototype at startup. Use ApplicationContext.getBean() or an ObjectProvider<T>
 * to get a fresh instance on each use.
 */

// ── Prototype-scoped bean ─────────────────────────────────────────────────────
@Component
@Scope(ConfigurableBeanFactory.SCOPE_PROTOTYPE)  // new instance on every getBean()
class ShoppingCart {

    private final long id = System.nanoTime();
    private int itemCount = 0;

    /** Adds item. */
    public void addItem(String item) {
        itemCount++;
        System.out.println("Cart[" + id + "] added: " + item + " (total: " + itemCount + ")");
    }

    public long getId() { return id; }
}

// ── Correct way: inject ApplicationContext to pull a fresh prototype each time ─
@Service
class CheckoutService {

    private final ApplicationContext context;

    @Autowired
    public CheckoutService(ApplicationContext context) {
        this.context = context;
    }

    /** Creates cart. */
    public ShoppingCart createCart() {
        // Each call returns a brand new ShoppingCart prototype
        return context.getBean(ShoppingCart.class);
    }
}

public class SpringPrototypeBean {

    /** Demoes. */
    public static void demo() {
        System.out.println("=== Spring Prototype Bean Demo ===");
        System.out.println("""
            @Scope("prototype") — Spring returns a NEW instance on every getBean():

              ShoppingCart cart1 = context.getBean(ShoppingCart.class);
              ShoppingCart cart2 = context.getBean(ShoppingCart.class);
              System.out.println(cart1 == cart2); // false — different instances

            Gotcha — @Autowired prototype in a singleton only injects ONCE:
              @Service
              class OrderService {
                  @Autowired ShoppingCart cart; // same cart forever — WRONG
              }

            Fix — use ApplicationContext or Spring's ObjectProvider<T>:
              @Autowired ObjectProvider<ShoppingCart> cartProvider;
              ShoppingCart fresh = cartProvider.getObject(); // new instance each call
            """);
    }
}
