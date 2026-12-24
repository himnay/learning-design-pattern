package com.org.pattern.structural.adapter;

/** Adaptee: does the work, but not through the {@link MediaPlayer} interface. */
public class VlcPlayer {

    public void playVlc(String fileName) {
        System.out.println("Playing VLC file: " + fileName);
    }
}
