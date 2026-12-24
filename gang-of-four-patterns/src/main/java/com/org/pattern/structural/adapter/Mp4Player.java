package com.org.pattern.structural.adapter;

/** Adaptee: does the work, but not through the {@link MediaPlayer} interface. */
public class Mp4Player {

    public void playMp4(String fileName) {
        System.out.println("Playing MP4 file: " + fileName);
    }
}
