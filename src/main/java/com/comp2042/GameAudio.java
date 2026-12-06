package com.comp2042;

import javafx.scene.media.AudioClip;
import javafx.scene.media.Media;
import javafx.scene.media.MediaException;
import javafx.scene.media.MediaPlayer;

/**
 * keeps the music and sound effects shared by all game screens
 */
final class GameAudio implements AutoCloseable {
    private static final String AUDIO_DIRECTORY = "/resources/audio/";
    private static final System.Logger LOGGER = System.getLogger(GameAudio.class.getName());

    private final MediaPlayer menuMusic = loadMusic("menu.wav", 0.22);
    private final MediaPlayer gameplayMusic = loadMusic("gameplay.wav", 0.18);
    private final AudioClip click = loadEffect(AUDIO_DIRECTORY + "click.wav", 0.35);
    private final AudioClip victory = loadEffect(AUDIO_DIRECTORY + "level_passed.wav", 0.55);
    private final AudioClip defeat = loadEffect(AUDIO_DIRECTORY + "game_over.wav", 0.55);
    private final AudioClip coin = loadEffect("/resources/views/res/coinSound.wav", 0.40);

    void playMenu() {
        play(menuMusic);
    }

    void leaveMenu() {
        if (menuMusic != null) {
            menuMusic.stop();
        }
    }

    void playGameplay() {
        play(gameplayMusic);
    }

    void pauseGameplay() {
        // keep the music position so the round can continue from the same point
        if (gameplayMusic != null) {
            gameplayMusic.pause();
        }
        stop(coin);
    }

    void resumeGameplay() {
        play(gameplayMusic);
    }

    void stopRound() {
        // stop the gameplay music and any sounds still playing from the round
        if (gameplayMusic != null) {
            gameplayMusic.stop();
        }
        stop(coin);
        stop(victory);
        stop(defeat);
    }

    void finishRound(boolean win) {
        // stop the background music before playing the result sound
        stopRound();
        play(win ? victory : defeat);
    }

    void playClick() {
        play(click);
    }

    void playCoin() {
        play(coin);
    }

    @Override
    public void close() {
        stopRound();
        stop(click);
        if (menuMusic != null) {
            menuMusic.dispose();
        }
        if (gameplayMusic != null) {
            gameplayMusic.dispose();
        }
    }

    private static MediaPlayer loadMusic(String filename, double volume) {
        String path = AUDIO_DIRECTORY + filename;
        String source = resourceUrl(path);
        if (source == null) {
            return null;
        }
        try {
            MediaPlayer player = new MediaPlayer(new Media(source));
            // keep the track looping during menu or gameplay playback
            player.setCycleCount(MediaPlayer.INDEFINITE);
            player.setVolume(volume);
            player.setOnError(() -> logError(path, player.getError()));
            return player;
        } catch (MediaException exception) {
            logError(path, exception);
            return null;
        }
    }

    private static AudioClip loadEffect(String path, double volume) {
        String source = resourceUrl(path);
        if (source == null) {
            return null;
        }
        try {
            AudioClip clip = new AudioClip(source);
            clip.setVolume(volume);
            return clip;
        } catch (MediaException exception) {
            logError(path, exception);
            return null;
        }
    }

    private static String resourceUrl(String path) {
        // load the audio from the classpath so it works inside the packaged jar
        var resource = GameAudio.class.getResource(path);
        if (resource == null) {
            LOGGER.log(System.Logger.Level.WARNING, "Missing audio resource " + path);
            return null;
        }
        return resource.toExternalForm();
    }

    private static void play(MediaPlayer player) {
        if (player != null && player.getError() == null) {
            player.play();
        }
    }

    private static void play(AudioClip clip) {
        if (clip != null) {
            clip.play();
        }
    }

    private static void stop(AudioClip clip) {
        if (clip != null) {
            clip.stop();
        }
    }

    private static void logError(String path, MediaException exception) {
        LOGGER.log(System.Logger.Level.WARNING, "Could not play audio resource " + path, exception);
    }
}
