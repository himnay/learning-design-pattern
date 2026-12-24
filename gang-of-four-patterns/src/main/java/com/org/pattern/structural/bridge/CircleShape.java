package com.org.pattern.structural.bridge;

import java.util.List;

public class CircleShape extends Shape {

    private double x, y, radius;

    public CircleShape(double x, double y, double radius, DrawingAPI api) {
        super(api);
        this.x = x;
        this.y = y;
        this.radius = radius;
    }

    @Override
    public void draw() {
        drawingAPI.drawCircle(x, y, radius);
    }

    @Override
    public void resize(double factor) {
        radius *= factor;
    }

    /** Demoes. */
    public static void demo() {
        System.out.println("=== Bridge Pattern Demo ===");
        // two shapes x two APIs, without a class for each combination
        for (DrawingAPI api : List.of(new SvgDrawingAPI(), new CanvasDrawingAPI())) {
            new CircleShape(10, 20, 5, api).draw();
            new RectangleShape(0, 0, 40, 30, api).draw();
        }

        Shape circle = new CircleShape(10, 20, 5, new SvgDrawingAPI());
        circle.resize(2);
        circle.draw();
    }
}
