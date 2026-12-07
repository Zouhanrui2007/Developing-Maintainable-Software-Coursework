package com.comp2042;

import javafx.scene.paint.Color;

/**
 * Holds the mutable state of a single game: board size, score, speed, difficulty
 * and the win condition.
 */
public class Game {
    private final Color color = Color.web("feffe4");
    private final int width;
    private final int height;
    private int score;
    private int maxScore;
    private final double multiplier;
    private int scorePoints;
    private double speed;
    private final boolean powerUp;
    private final Level level;
    private boolean noBorder;

    /**
     * Creates a classic game.
     *
     * @param x         the number of board columns
     * @param y         the number of board rows
     * @param powerUp   whether power-up coins are enabled
     * @param difficulty the difficulty code, E, N or H
     */
    public Game(int x, int y, boolean powerUp, char difficulty) {
        this(x, y, powerUp, difficulty, Level.CLASSIC);
    }

    /**
     * Creates a game on the given level.
     *
     * @param x          the number of board columns
     * @param y          the number of board rows
     * @param powerUp    whether power-up coins are enabled
     * @param difficulty the difficulty code, E, N or H
     * @param level      the level to play
     */
    Game(int x, int y, boolean powerUp, char difficulty, Level level) {
        validateBoardDimensions(x, y);
        if (difficulty == 'E') {
            speed = 8.5;
            noBorder = true;
        } else if (difficulty == 'N') {
            speed = 8.5;
            noBorder = false;
        } else if (difficulty == 'H') {
            speed = 13;
            noBorder = false;
        }
        this.powerUp = powerUp;
        this.level = level;
        width = x;
        height = y;
        maxScore = x * y - 2;
        if (height > 50) {
            multiplier = 10;
        } else {
            multiplier = 20;
        }
    }

    /**
     * Checks that the board dimensions are supported.
     *
     * @param width  the number of columns
     * @param height the number of rows
     * @throws IllegalArgumentException when the dimensions are invalid
     */
    static void validateBoardDimensions(int width, int height) {
        if (width < 3 || height < 1 || (long) width * height > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Unsupported board dimensions: " + width + "x" + height);
        }
    }

    /**
     * Returns whether the current round has been won.
     *
     * @return true when the win condition is met
     */
    public boolean gameWin() {
        return level == Level.CLASSIC ? score == maxScore : score >= level.getCoinTarget();
    }

    /**
     * Returns the level being played.
     *
     * @return the level
     */
    Level getLevel() {
        return level;
    }

    /**
     * Returns the number of coins collected.
     *
     * @return the collected coin count
     */
    int getCoinsCollected() {
        return score;
    }

    /**
     * Increments the collected coin count.
     */
    public void incScore() {
        score++;
    }

    /**
     * Subtracts the given amount from the classic win target.
     *
     * @param num the amount to subtract
     */
    public void decMaxScore(int num) {
        this.maxScore -= num;
    }   //there is problem with max score

    /**
     * Returns the number of board columns.
     *
     * @return the board width
     */
    public int getWidth() {
        return width;
    }

    /**
     * Returns the number of board rows.
     *
     * @return the board height
     */
    public int getHeight() {
        return height;
    }

    /**
     * Resets the score and restores the original win target.
     */
    public void resetScore() {
        score = 0;
        scorePoints = 0;
        maxScore = width * height - 2;      //forget to reset
    }

    /**
     * Returns the board background colour.
     *
     * @return the background colour
     */
    public Color getColor() {
        return color;
    }

    /**
     * Returns the pixel size of one board cell.
     *
     * @return the cell size in pixels
     */
    public double getMultiplier() {
        return multiplier;
    }

    /**
     * Adds points to the player's score.
     *
     * @param n the number of points to add
     */
    public void addPoints(int n) {
        scorePoints += n;
    }

    /**
     * Returns the player's current points.
     *
     * @return the current points
     */
    public int getScorePoints() {
        return scorePoints;
    }

    /**
     * Returns whether power-up coins are enabled.
     *
     * @return true when power-ups are enabled
     */
    public boolean isPowerUp() {
        return powerUp;
    }

    /**
     * Returns the base speed of the snake.
     *
     * @return the speed in cells per second
     */
    public double getSpeed() {
        return speed;
    }

    /**
     * Returns whether the border is disabled for this game.
     *
     * @return true when the snake wraps around the borders
     */
    public boolean isNoBorder() {
        return noBorder;
    }
}
