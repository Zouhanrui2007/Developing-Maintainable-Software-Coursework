package com.comp2042;

import javafx.scene.image.Image;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

public class Coin {
    private static final int DEFAULT_POINTS = 5;
    private final Point pos;
    private final Image image = new Image("resources/views/res/redcoin.png");

    public Coin(int width, int height, Snake snake, Obstacle obstacle) {
        this(findFreePosition(width, height, snake, obstacle));
    }

    Coin(Point position) {
        pos = new Point(position);
    }

    static Point findFreePosition(int width, int height, Snake snake, Obstacle obstacle) {
        List<Point> freeCells = findFreeCells(width, height, cell -> snake.occupies(cell) || obstacle.contains(cell));
        if (freeCells.isEmpty()) {
            throw new IllegalStateException("No free cell for a coin");
        }
        return freeCells.get(new Random().nextInt(freeCells.size()));
    }

    // let each mode decide which board cells are occupied
    static List<Point> findFreeCells(int width, int height, Predicate<Point> occupied) {
        Game.validateBoardDimensions(width, height);
        List<Point> freeCells = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Point position = new Point(x, y);
                if (!occupied.test(position)) {
                    freeCells.add(position);
                }
            }
        }
        return freeCells;
    }

    // use the same coin draw for single player and versus
    static Coin spawnAt(Point position, Random random, boolean powerUp, boolean allowSilver) {
        if (!powerUp) {
            return new Coin(position);
        }
        int ran = random.nextInt(12);
        if (ran == 1) {
            return new GoldCoin(position);
        } else if (ran == 2) {      //2 ran==1? the rainbow coin will not appear
            return new RainbowCoin(position);
        } else if (ran == 3) {
            return new BlueCoin(position);
        } else if (ran == 4 && allowSilver) {
            return new SilverCoin(position);
        }
        return new Coin(position);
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

    boolean allowsBorderWrapping() {
        return false;
    }

    public void onCollected(Snake snake, Game game, Obstacle obstacle) {
    }

    public Image getImage() {
        return image;
    }
}
