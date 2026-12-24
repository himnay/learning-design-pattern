package com.org.pattern.structural.flyweight;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class TreeFactory {

    private static final Map<List<String>, TreeType> cache = new ConcurrentHashMap<>();

    public static TreeType getTreeType(String name, String color, String texture) {
        // a list, not a joined string: "a-b" + "c" and "a" + "b-c" would give the same text
        return cache.computeIfAbsent(List.of(name, color, texture), key -> new TreeType(name, color, texture));
    }

    public static int getCachedTypeCount() {
        return cache.size();
    }
}
