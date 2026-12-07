package com.comp2042;

import javafx.scene.image.Image;

import java.awt.Point;

/**
 * A coin that lets the snake wrap around the board edges when collected.
 */
public class BlueCoin extends Coin {
    private final Image blueImage = new Image("resources/views/res/bluecoin.png");

    /**
     * Creates a blue coin on a random free cell of the board.
     *
     * @param width    the number of board columns
     * @param height   the number of board rows
     * @param snake    the snake whose cells must stay free
     * @param obstacle the board obstacles whose cells must stay free
     */
    public BlueCoin(int width, int height, Snake snake, Obstacle obstacle) {
        super(width, height, snake, obstacle);
    }

    /**
     * Creates a blue coin at the given cell.
     *
     * @param position the cell occupied by the coin
     */
    BlueCoin(Point position) {
        super(position);
    }


    /**
     * Enables border wrapping for the snake that collected the coin.
     *
     * @param snake    the snake that collected the coin
     * @param game     the current game state
     * @param obstacle the board obstacles
     */
    @Override
    public void onCollected(Snake snake, Game game, Obstacle obstacle) {  //define what to do after eaten
        snake.ignoreBorders(allowsBorderWrapping());
    }

    /**
     * Returns true so the snake crosses the board edges after collecting the coin.
     *
     * @return true
     */
    @Override
    boolean allowsBorderWrapping() { // let the snake cross the board edges in both modes
        return true;
    }

    /**
     * Returns the blue coin's sprite.
     *
     * @return the blue coin image
     */
    @Override
    public Image getImage() {
        return blueImage;
    }
}
