package com.org.pattern.creational.prototype;

import java.util.HashMap;
import java.util.Map;

public class ShapeRegistry {

    private final Map<String, Shape> cache = new HashMap<>();

    /** Registers. */
    public void register(String key, Shape shape) {
        cache.put(key, shape.clone()); // the caller keeps its own object and cannot change the prototype
    }

    public Shape get(String key) {
        Shape prototype = cache.get(key);
        if (prototype == null) throw new IllegalArgumentException("No prototype for key: " + key);
        return prototype.clone();
    }

    /** Demoes. */
    public static void demo() {
        System.out.println("=== Prototype Pattern Demo ===");
        ShapeRegistry registry = new ShapeRegistry();
        registry.register("red-circle", new Circle(5.0, "Red"));
        registry.register("blue-rectangle", new Rectangle(4.0, 6.0, "Blue"));

        Shape c1 = registry.get("red-circle");
        Shape c2 = registry.get("red-circle");
        c2.setColor("Green");

        System.out.println("Copy 1: " + c1);
        System.out.println("Copy 2 (recoloured): " + c2);
        System.out.println("Same instance? " + (c1 == c2));

        Shape r1 = registry.get("blue-rectangle");
        System.out.println("Rectangle clone: " + r1);
    }
}
