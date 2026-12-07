package com.comp2042;

import javafx.scene.image.Image;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;

/**
 * Base class for every collectible coin.
 * <p>
 * A coin owns its board position and sprite, and provides the shared helpers
 * used to pick free cells and to create random coin types when a coin spawns.
 */
public class Coin {
    private static final int DEFAULT_POINTS = 5;
    private final Point pos;
    private final Image image = new Image("resources/views/res/redcoin.png");

    /**
     * Creates a coin on a random free cell of the board.
     *
     * @param width    the number of board columns
     * @param height   the number of board rows
     * @param snake    the snake whose cells must stay free
     * @param obstacle the board obstacles whose cells must stay free
     */
    public Coin(int width, int height, Snake snake, Obstacle obstacle) {
        this(findFreePosition(width, height, snake, obstacle));
    }

    /**
     * Creates a coin at the given cell.
     *
     * @param position the cell occupied by the coin
     */
    Coin(Point position) {
        pos = new Point(position);
    }

    /**
     * Chooses a random free cell, preferring open space over corners and dead ends.
     *
     * @param width    the number of board columns
     * @param height   the number of board rows
     * @param snake    the snake whose cells must stay free
     * @param obstacle the board obstacles whose cells must stay free
     * @return a free cell for a new coin
     */
    static Point findFreePosition(int width, int height, Snake snake, Obstacle obstacle) {
        List<Point> freeCells = findFreeCells(width, height, snake, obstacle);
        return takePreferredPosition(freeCells, obstacle, new Random());
    }

    // keep the remaining corner or end cell available when the board fills up
    /**
     * Picks the preferred cell from the given free cells and removes it from the list.
     *
     * @param freeCells the cells available for a coin
     * @param obstacle  the board obstacles
     * @param random    the random source used to break ties
     * @return the selected cell
     */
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
    /**
     * Returns every cell that is neither occupied by the snake nor blocked by an obstacle.
     *
     * @param width    the number of board columns
     * @param height   the number of board rows
     * @param snake    the snake whose cells must stay free
     * @param obstacle the board obstacles whose cells must stay free
     * @return the list of free cells
     */
    static List<Point> findFreeCells(int width, int height, Snake snake, Obstacle obstacle) {
        return findFreeCells(width, height, cell -> snake.occupies(cell) || obstacle.contains(cell));
    }

    // let each mode decide which board cells are occupied
    /**
     * Returns every cell for which the given occupancy test is false.
     *
     * @param width    the number of board columns
     * @param height   the number of board rows
     * @param occupied the predicate deciding whether a cell is occupied
     * @return the list of free cells
     */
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
    /**
     * Creates a random coin of the appropriate type at the given cell.
     *
     * @param position    the cell for the new coin
     * @param random      the random source
     * @param powerUp     whether special coins are enabled
     * @param allowSilver whether a silver coin may be spawned
     * @return the new coin
     */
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

    /**
     * Returns a defensive copy of the coin's position.
     *
     * @return the coin's position
     */
    public Point getPos() {
        return new Point(pos);
    }

    /**
     * Returns the number of points awarded for collecting the coin.
     *
     * @return the point value
     */
    public int getPoints() {
        return DEFAULT_POINTS;
    }

    /**
     * Returns the speed bonus applied when the coin is collected.
     *
     * @return the speed bonus
     */
    public double getSpeedBonus() {
        return 0.0;
    }

    /**
     * Returns whether collecting the coin enables border wrapping.
     *
     * @return true if the coin enables border wrapping
     */
    boolean allowsBorderWrapping() {
        return false;
    }

    /**
     * Applies the coin's effect after it has been collected.
     *
     * @param snake    the snake that collected the coin
     * @param game     the current game state
     * @param obstacle the board obstacles
     */
    public void onCollected(Snake snake, Game game, Obstacle obstacle) {
    }

    /**
     * Applies the coin's effect, keeping the reserved cells clear.
     *
     * @param snake    the snake that collected the coin
     * @param game     the current game state
     * @param obstacle the board obstacles
     * @param reserved cells that must stay clear, such as prop drops
     */
    void onCollected(Snake snake, Game game, Obstacle obstacle, Predicate<Point> reserved) {
        onCollected(snake, game, obstacle);
    }

    /**
     * Returns the coin's sprite.
     *
     * @return the coin image
     */
    public Image getImage() {
        return image;
    }
}
