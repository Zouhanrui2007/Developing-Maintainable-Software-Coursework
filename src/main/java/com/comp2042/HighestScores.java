package com.comp2042;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.util.Properties;

/**
 * Loads and saves the highest scores for each game mode in a properties file.
 */
final class HighestScores {
    private static final System.Logger LOGGER = System.getLogger(HighestScores.class.getName());
    private static final Object SAVE_MONITOR = new Object();

    private final Path file;
    private final Properties scores = new Properties();
    private boolean dirty;

    /**
     * Creates the store backed by the given file.
     *
     * @param file the properties file
     */
    HighestScores(Path file) {
        this.file = file.toAbsolutePath().normalize();
        try {
            scores.putAll(readSavedScores());
        } catch (IOException exception) {
            LOGGER.log(System.Logger.Level.WARNING, "Could not read highest scores", exception);
        }
    }

    /**
     * Returns the highest score for the given mode.
     *
     * @param mode the game mode
     * @return the highest score
     */
    int get(String mode) {
        return scoreFor(scores, mode);
    }

    /**
     * Parses the score stored for the given mode.
     *
     * @param values the properties to read
     * @param mode   the game mode
     * @return the parsed score, or zero when missing or invalid
     */
    private static int scoreFor(Properties values, String mode) {
        try {
            return Math.max(0, Integer.parseInt(values.getProperty(mode, "0")));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    /**
     * Records a score and returns the current highest value.
     *
     * @param mode  the game mode
     * @param score the score to record
     * @return the highest score after recording
     */
    int record(String mode, int score) {
        synchronized (SAVE_MONITOR) {
            if (score > get(mode)) {
                scores.setProperty(mode, Integer.toString(score));
                dirty = true;
            }
            if (dirty) {
                save();
            } else {
                // refresh the record when a round finishes without a new score to save
                try {
                    mergeSavedScores();
                } catch (IOException exception) {
                    LOGGER.log(System.Logger.Level.WARNING, "Could not read highest scores", exception);
                }
            }
            return get(mode);
        }
    }

    /**
     * Persists the scores, merging any changes made by other processes.
     */
    private void save() {
        try {
            Files.createDirectories(file.getParent());
            // lock a separate file so the score file can still be replaced
            Path lockFile = file.resolveSibling(file.getFileName() + ".lock");
            try (var channel = FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                 var lock = channel.lock()) {
                if (!lock.isValid()) {
                    throw new IOException("Could not lock highest scores file");
                }
                mergeSavedScores();
                replaceSave();
                dirty = false;
            }
        } catch (IOException exception) {
            LOGGER.log(System.Logger.Level.WARNING, "Could not save highest scores", exception);
        }
    }

    /**
     * Merges the on-disk scores into the in-memory copy.
     *
     * @throws IOException when the file cannot be read
     */
    private void mergeSavedScores() throws IOException {
        Properties savedScores = readSavedScores();
        for (String mode : savedScores.stringPropertyNames()) {
            int saved = scoreFor(savedScores, mode);
            if (saved > get(mode)) {
                scores.setProperty(mode, Integer.toString(saved));
            }
        }
    }

    /**
     * Reads the saved scores from disk.
     *
     * @return the saved scores
     * @throws IOException when the file cannot be read
     */
    private Properties readSavedScores() throws IOException {
        Properties savedScores = new Properties();
        try (var input = Files.newInputStream(file)) {
            savedScores.load(input);
        } catch (NoSuchFileException missing) {
            // the first game has no saved scores yet
        } catch (IllegalArgumentException exception) {
            LOGGER.log(System.Logger.Level.WARNING, "Could not read all highest scores", exception);
        }
        return savedScores;
    }

    /**
     * Atomically replaces the score file with the in-memory values.
     *
     * @throws IOException when the file cannot be written
     */
    private void replaceSave() throws IOException {
        // write the new scores before replacing the previous save
        Path temporary = Files.createTempFile(file.getParent(), "snake-scores-", ".tmp");
        try {
            try (var output = Files.newOutputStream(temporary)) {
                scores.store(output, "snake highest scores");
            }
            try {
                Files.move(temporary, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temporary);
        }
    }
}
