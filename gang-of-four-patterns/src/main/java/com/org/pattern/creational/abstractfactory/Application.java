package com.org.pattern.creational.abstractfactory;

import java.util.List;

public class Application {

    private final Button button;
    private final Checkbox checkbox;

    public Application(GUIFactory factory) {
        this.button = factory.createButton();
        this.checkbox = factory.createCheckbox();
    }

    /** Renders. */
    public void render() {
        button.render();
        checkbox.render();
    }

    /** Demoes. */
    public static void demo() {
        System.out.println("=== Abstract Factory Pattern Demo ===");
        for (GUIFactory factory : List.of(new WindowsFactory(), new MacFactory())) {
            new Application(factory).render();
        }
    }
}
