package com.comp2042;

import java.awt.Point;

/**
 * The playable levels, each with a display name, a coin target and a preset
 * obstacle layout.
 */
enum Level {
    CLASSIC("Classic", 0),
    LEVEL_1("Level 1", 8),
    LEVEL_2("Level 2", 12),
    LEVEL_3("Level 3", 16);

    private final String name;
    private final int coinTarget;

    Level(String name, int coinTarget) {
        this.name = name;
        this.coinTarget = coinTarget;
    }

    /**
     * Returns the level's display name.
     *
     * @return the display name
     */
    String getName() {
        return name;
    }

    /**
     * Returns the number of coins required to win the level.
     *
     * @return the coin target
     */
    int getCoinTarget() {
        return coinTarget;
    }

    /**
     * Fills the obstacle board with the level's preset layout.
     *
     * @param obstacle the obstacle board to fill
     */
    void addObstacles(Obstacle obstacle) {
        switch (this) {
            case CLASSIC -> {
                //classic is the empty map
            }
            case LEVEL_1 -> {       //to make the obstacle symmetry, use mirror to make it cross
                for (int offset = 0; offset < 9; offset += 2) {
                    int mirror = 19 - offset;
                    obstacle.addObstacle(new Point(offset, offset));
                    obstacle.addObstacle(new Point(mirror, offset));
                    obstacle.addObstacle(new Point(offset, mirror));
                    obstacle.addObstacle(new Point(mirror, mirror));
                }
            }
            case LEVEL_2 -> {       //I want to design it like a net
                for (int y = 1; y < 9; y += 3){
                    int mirrorY = 19 - y;
                    for (int x = 1; x < 9; x += 3) {
                        int mirrorX = 19 - x;
                        obstacle.addObstacle(new Point(x, y));
                        obstacle.addObstacle(new Point(mirrorX, y));
                        obstacle.addObstacle(new Point(x, mirrorY));
                        obstacle.addObstacle(new Point(mirrorX, mirrorY));
                    }
                }
            }
            case LEVEL_3 -> {   //cross the line, make it more difficult
                for (int y = 1; y < 8; y += 3) {
                    int mirrorY = 19 - y;
                    int startX = y % 5 == 4 ? 0 : 1;
                    for (int x = startX; x < 8; x += 3) {
                        int mirrorX = 19 - x;
                        obstacle.addObstacle(new Point(x, y));
                        obstacle.addObstacle(new Point(mirrorX, y));
                        obstacle.addObstacle(new Point(x, mirrorY));
                        obstacle.addObstacle(new Point(mirrorX, mirrorY));
                    }
                }
            }
        }
    }
}
