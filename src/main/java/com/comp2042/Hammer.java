package com.comp2042;

import java.awt.Point;
import java.util.concurrent.TimeUnit;

/**
 * Timed hammer power-up state held by a player's inventory.
 */
final class Hammer {
    private static final long DURATION = TimeUnit.SECONDS.toNanos(8);
    private long expiresAt;

    // start eight seconds from the latest pickup
    /**
     * Starts the hammer timer.
     *
     * @param now the current game time in nanoseconds
     */
    void collect(long now) {
        expiresAt = now + DURATION;
    }

    /**
     * Returns whether the hammer is currently active.
     *
     * @param now the current game time in nanoseconds
     * @return true while the hammer is active
     */
    boolean isActive(long now) {
        return now < expiresAt;
    }

    /**
     * Breaks an obstacle if the hammer is active.
     *
     * @param obstacle     the obstacle board
     * @param position     the cell to break
     * @param now          the current game time in nanoseconds
     * @param keepBalanced whether to keep the board balanced
     * @return true if an obstacle was broken
     */
    boolean breakObstacle(Obstacle obstacle, Point position, long now, boolean keepBalanced) {
        return isActive(now) && obstacle.removeObstacle(position, keepBalanced);
    }

    /**
     * Returns the whole seconds of hammer time remaining.
     *
     * @param now the current game time in nanoseconds
     * @return the remaining seconds, rounded up
     */
    long secondsLeft(long now) {
        // round up the remaining time for the score display
        return Math.ceilDiv(Math.max(0, expiresAt - now), TimeUnit.SECONDS.toNanos(1));
    }

    /**
     * Clears the hammer timer.
     */
    void reset() {
        expiresAt = 0;
    }
}
