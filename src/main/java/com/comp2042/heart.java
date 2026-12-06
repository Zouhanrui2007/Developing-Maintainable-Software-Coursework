package com.comp2042;

final class heart {
    private int lives;

    void collect() {
        lives++;
    }

    // use one saved heart for a revive or to skip the versus score penalty
    boolean consume() {
        if (lives == 0) {
            return false;
        }
        lives--;
        return true;
    }

    // spend one heart to bring the snake back to its starting position
    boolean revive(Snake snake, int length) {
        if (!consume()) {
            return false;
        }
        snake.resetToStart(length);
        return true;
    }

    int getLives() {
        return lives;
    }

    void reset() {
        lives = 0;
    }
}
