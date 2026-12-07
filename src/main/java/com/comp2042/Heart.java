package com.comp2042;

/**
 * Stores the extra lives collected by a player.
 */
final class Heart {
    private int lives;

    /**
     * Adds one extra life.
     */
    void collect() {
        lives++;
    }

    // use one saved heart for a revive or to skip the versus score penalty
    /**
     * Consumes one saved life if any are available.
     *
     * @return true if a life was consumed
     */
    boolean consume() {
        if (lives == 0) {
            return false;
        }
        lives--;
        return true;
    }

    // spend one heart to bring the snake back to its starting position
    /**
     * Consumes one life and moves the snake back to its starting position.
     *
     * @param snake  the snake to revive
     * @param length the length the snake should regrow to
     * @return true if the snake was revived
     */
    boolean revive(Snake snake, int length) {
        if (consume()) {
            snake.resetToStart(length);
            return true;
        }
        return false;
    }

    /**
     * Returns the number of saved lives.
     *
     * @return the number of lives
     */
    int getLives() {
        return lives;
    }

    /**
     * Clears all saved lives.
     */
    void reset() {
        lives = 0;
    }
}
