package com.org.pattern.structural.adapter;

/** Adapter: looks like a {@link MediaPlayer}, and translates each call for the player that can do it. */
public class MediaAdapter implements MediaPlayer {

    private final VlcPlayer vlcPlayer = new VlcPlayer();
    private final Mp4Player mp4Player = new Mp4Player();

    @Override
    public void play(String audioType, String fileName) {
        switch (audioType.toLowerCase()) {
            case "vlc" -> vlcPlayer.playVlc(fileName);
            case "mp4" -> mp4Player.playMp4(fileName);
            default    -> System.out.println("Unsupported format: " + audioType);
        }
    }
}
