package com.comp2042;

import javafx.scene.image.Image;

import java.awt.Point;
import java.util.ArrayList;
import java.util.Random;

public class Coin {
    private static final int DEFAULT_POINTS = 5;
    private final Point pos;
    private final Image image = new Image("resources/views/res/redcoin.png");

    public Coin(int width, int height, Snake snake, Obstacle obstacle) {
        Game.validateBoardDimensions(width, height);
        ArrayList<Point> freeCells = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Point position = new Point(x, y);
                if (!snake.occupies(position) && !obstacle.contains(position)) {
                    freeCells.add(position);
                }
            }
        }
        if (freeCells.isEmpty()) {
            throw new IllegalStateException("No free cell for a coin");
        }
        pos = freeCells.get(new Random().nextInt(freeCells.size()));
    }

    public Point getPos() {
        return new Point(pos);
    }

    public int getPoints() {
        return DEFAULT_POINTS;
    }

    public double getSpeedBonus() {
        return 0.0;
    }

    public void onCollected(Snake snake, Game game, Obstacle obstacle) {
    }

    public Image getImage() {
        return image;
    }
}
