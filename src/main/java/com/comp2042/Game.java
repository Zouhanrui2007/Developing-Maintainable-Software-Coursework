package com.comp2042;

import javafx.scene.paint.Color;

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

    public Game(int x, int y, boolean powerUp, char difficulty) {
        this(x, y, powerUp, difficulty, Level.CLASSIC);
    }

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

    static void validateBoardDimensions(int width, int height) {
        if (width < 3 || height < 1 || (long) width * height > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("Unsupported board dimensions: " + width + "x" + height);
        }
    }

    public boolean gameWon() {
        return level == Level.CLASSIC ? score == maxScore : score >= level.getCoinTarget();
    }

    Level getLevel() {
        return level;
    }

    int getCoinsCollected() {
        return score;
    }

    public void incScore() {
        score++;
    }

    public void decMaxScore(int num) {
        this.maxScore -= num;
    }   //there is problem with max score

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    public void resetScore() {
        score = 0;
        scorePoints = 0;
        maxScore = width * height - 2;      //forget to reset
    }

    public Color getColor() {
        return color;
    }

    public double getMultiplier() {
        return multiplier;
    }

    public void addPoints(int n) {
        scorePoints += n;
    }

    public int getScorePoints() {
        return scorePoints;
    }

    public boolean isPowerUp() {
        return powerUp;
    }

    public double getSpeed() {
        return speed;
    }

    public boolean isNoBorder() {
        return noBorder;
    }
}
