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

final class HighestScores {
    private static final System.Logger LOGGER = System.getLogger(HighestScores.class.getName());
    private static final Object SAVE_MONITOR = new Object();

    private final Path file;
    private final Properties scores = new Properties();
    private boolean dirty;

    HighestScores(Path file) {
        this.file = file.toAbsolutePath().normalize();
        try {
            scores.putAll(readSavedScores());
        } catch (IOException exception) {
            LOGGER.log(System.Logger.Level.WARNING, "Could not read highest scores", exception);
        }
    }

    int get(String mode) {
        return scoreFor(scores, mode);
    }

    private static int scoreFor(Properties values, String mode) {
        try {
            return Math.max(0, Integer.parseInt(values.getProperty(mode, "0")));
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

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

    private void save() {
        try {
            Files.createDirectories(file.getParent());
            // lock a separate file so the score file can still be replaced
            Path lockFile = file.resolveSibling(file.getFileName() + ".lock");
            try (var channel = FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
                 var lock = channel.lock()) {
                mergeSavedScores();
                replaceSave();
                dirty = false;
            }
        } catch (IOException exception) {
            LOGGER.log(System.Logger.Level.WARNING, "Could not save highest scores", exception);
        }
    }

    private void mergeSavedScores() throws IOException {
        Properties savedScores = readSavedScores();
        for (String mode : savedScores.stringPropertyNames()) {
            int saved = scoreFor(savedScores, mode);
            if (saved > get(mode)) {
                scores.setProperty(mode, Integer.toString(saved));
            }
        }
    }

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
