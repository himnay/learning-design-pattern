package com.org.pattern.structural.bridge;

public class RectangleShape extends Shape {

    private final double x, y;
    private double width, height;

    public RectangleShape(double x, double y, double width, double height, DrawingAPI api) {
        super(api);
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
    }

    @Override
    public void draw() {
        drawingAPI.drawRectangle(x, y, width, height);
    }

    @Override
    public void resize(double factor) {
        width *= factor;
        height *= factor;
    }
}
