package com.org.pattern.structural.adapter;

public class AudioPlayer implements MediaPlayer {

    private final MediaPlayer adapter = new MediaAdapter();

    @Override
    public void play(String audioType, String fileName) {
        if (audioType.equalsIgnoreCase("mp3")) {
            System.out.println("Playing MP3 file: " + fileName);
        } else {
            adapter.play(audioType, fileName);
        }
    }

    /** Demoes. */
    public static void demo() {
        System.out.println("=== Adapter Pattern Demo ===");
        AudioPlayer player = new AudioPlayer();
        player.play("mp3", "song.mp3");
        player.play("vlc", "movie.vlc");
        player.play("mp4", "video.mp4");
        player.play("avi", "clip.avi");
    }
}
