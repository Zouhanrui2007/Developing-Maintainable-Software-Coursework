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

    /**
     * Starts the menu music.
     */
    void playMenu() {
        play(menuMusic);
    }

    /**
     * Stops the menu music.
     */
    void leaveMenu() {
        if (menuMusic != null) {
            menuMusic.stop();
        }
    }

    /**
     * Starts the gameplay music.
     */
    void playGameplay() {
        play(gameplayMusic);
    }

    /**
     * Pauses the gameplay music.
     */
    void pauseGameplay() {
        // keep the music position so the round can continue from the same point
        if (gameplayMusic != null) {
            gameplayMusic.pause();
        }
        stop(coin);
    }

    /**
     * Resumes the gameplay music.
     */
    void resumeGameplay() {
        play(gameplayMusic);
    }

    /**
     * Stops the gameplay music and round sound effects.
     */
    void stopRound() {
        // stop the gameplay music and any sounds still playing from the round
        if (gameplayMusic != null) {
            gameplayMusic.stop();
        }
        stop(coin);
        stop(victory);
        stop(defeat);
    }

    /**
     * Plays the victory or defeat sound.
     *
     * @param win whether the round was won
     */
    void finishRound(boolean win) {
        // stop the background music before playing the result sound
        stopRound();
        play(win ? victory : defeat);
    }

    /**
     * Plays the button click sound.
     */
    void playClick() {
        play(click);
    }

    /**
     * Plays the coin sound.
     */
    void playCoin() {
        play(coin);
    }

    /**
     * Stops and disposes the audio resources.
     */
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

    /**
     * Loads a looping music track.
     *
     * @param filename the music file
     * @param volume   the playback volume
     * @return the player, or null when the file is missing
     */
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

    /**
     * Loads a sound effect.
     *
     * @param path   the effect resource
     * @param volume the playback volume
     * @return the clip, or null when the resource is missing
     */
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

    /**
     * Resolves the classpath URL for the given resource.
     *
     * @param path the resource path
     * @return the URL, or null when the resource is missing
     */
    private static String resourceUrl(String path) {
        // load the audio from the classpath so it works inside the packaged jar
        var resource = GameAudio.class.getResource(path);
        if (resource == null) {
            LOGGER.log(System.Logger.Level.WARNING, "Missing audio resource " + path);
            return null;
        }
        return resource.toExternalForm();
    }

    /**
     * Plays the given music player if it is usable.
     *
     * @param player the player, may be null
     */
    private static void play(MediaPlayer player) {
        if (player != null && player.getError() == null) {
            player.play();
        }
    }

    /**
     * Plays the given sound clip.
     *
     * @param clip the clip, may be null
     */
    private static void play(AudioClip clip) {
        if (clip != null) {
            clip.play();
        }
    }

    /**
     * Stops the given sound clip.
     *
     * @param clip the clip, may be null
     */
    private static void stop(AudioClip clip) {
        if (clip != null) {
            clip.stop();
        }
    }

    /**
     * Logs an audio failure.
     *
     * @param path      the resource that failed
     * @param exception the failure
     */
    private static void logError(String path, MediaException exception) {
        LOGGER.log(System.Logger.Level.WARNING, "Could not play audio resource " + path, exception);
    }
}
