package com.comp2042;

import javafx.scene.image.Image;
import java.awt.Point;
import java.util.Random;
import java.util.function.Predicate;

/**
 * A coin that adds obstacles to the board when collected.
 */
public class SilverCoin extends Coin {
    private final Image silverImage = new Image("resources/views/res/silvercoin.png");

    /**
     * Creates a silver coin on a random free cell of the board.
     *
     * @param width    the number of board columns
     * @param height   the number of board rows
     * @param snake    the snake whose cells must stay free
     * @param obstacle the board obstacles whose cells must stay free
     */
    public SilverCoin(int width, int height, Snake snake, Obstacle obstacle) {
        super(width, height, snake, obstacle);
    }

    /**
     * Creates a silver coin at the given cell.
     *
     * @param position the cell occupied by the coin
     */
    SilverCoin(Point position) {
        super(position);
    }

    /**
     * Adds obstacles to the board after the coin is collected.
     *
     * @param snake    the snake that collected the coin
     * @param game     the current game state
     * @param obstacle the board obstacles
     */
    @Override
    public void onCollected(Snake snake, Game game, Obstacle obstacle) {
        onCollected(snake, game, obstacle, _ -> false);
    }

    /**
     * Adds obstacles while keeping the reserved cells clear.
     *
     * @param snake    the snake that collected the coin
     * @param game     the current game state
     * @param obstacle the board obstacles
     * @param reserved cells that must stay clear, such as prop drops
     */
    @Override
    void onCollected(Snake snake, Game game, Obstacle obstacle, Predicate<Point> reserved) {
        int previousCount = obstacle.getObstacleCount();
        // keep any props on the board clear when the silver coin adds walls
        obstacle.newObstacles(snake, this, randomObstacleCount(game.getWidth() * game.getHeight()), reserved);
        game.decMaxScore(obstacle.getObstacleCount() - previousCount);
    }

    // choose the obstacle count the same way in both modes
    /**
     * Chooses the number of obstacles the coin adds, based on the board size.
     *
     * @param cellCount the total number of board cells
     * @return the obstacle count
     */
    int randomObstacleCount(int cellCount) {
        return new Random().nextInt(Math.max(1, cellCount / 20)) + 3;
    }

    /**
     * Returns the silver coin's sprite.
     *
     * @return the silver coin image
     */
    @Override
    public Image getImage() {
        return silverImage;
    }
}
