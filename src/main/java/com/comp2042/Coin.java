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
        List<Point> freeCells = findFreeCells(width, height, snake, obstacle);
        return takePreferredPosition(freeCells, obstacle, new Random());
    }

    // keep the remaining corner or end cell available when the board fills up
    static Point takePreferredPosition(List<Point> freeCells, Obstacle obstacle, Random random) {
        if (freeCells.isEmpty()) {
            throw new IllegalStateException("No free cell for a coin");
        }
        List<Point> preferred = new ArrayList<>();
        int bestSpace = -1;
        for (Point cell : freeCells) {
            int space = obstacle.coinSpace(cell);
            if (space > bestSpace) {
                // drop earlier choices when a better position is found
                preferred.clear();
                bestSpace = space;
            }
            if (space == bestSpace) {
                preferred.add(cell);
            }
        }
        Point position = preferred.get(random.nextInt(preferred.size()));
        // remove this position so the next coin uses a different cell
        freeCells.remove(position);
        return position;
    }

    // use the same single player cells for coins with or without props
    static List<Point> findFreeCells(int width, int height, Snake snake, Obstacle obstacle) {
        return findFreeCells(width, height, cell -> snake.occupies(cell) || obstacle.contains(cell));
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

    void onCollected(Snake snake, Game game, Obstacle obstacle, Predicate<Point> reserved) {
        onCollected(snake, game, obstacle);
    }

    public Image getImage() {
        return image;
    }
}
