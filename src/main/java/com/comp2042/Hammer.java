package com.comp2042;

import java.awt.Point;
import java.util.concurrent.TimeUnit;

final class Hammer {
    private static final long DURATION = TimeUnit.SECONDS.toNanos(8);
    private long expiresAt;

    // start eight seconds from the latest pickup
    void collect(long now) {
        expiresAt = now + DURATION;
    }

    boolean isActive(long now) {
        return now < expiresAt;
    }

    boolean breakObstacle(Obstacle obstacle, Point position, long now, boolean keepBalanced) {
        return isActive(now) && obstacle.removeObstacle(position, keepBalanced);
    }

    long secondsLeft(long now) {
        // round up the remaining time for the score display
        return Math.ceilDiv(Math.max(0, expiresAt - now), TimeUnit.SECONDS.toNanos(1));
    }

    void reset() {
        expiresAt = 0;
    }
}
