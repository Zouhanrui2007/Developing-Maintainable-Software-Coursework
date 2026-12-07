package com.comp2042;

import javafx.scene.image.Image;

import java.awt.Point;

/**
 * A coin that awards more points than a standard coin.
 */
public class GoldCoin extends Coin {
    private static final int POINT_VALUE = 15;
    private final Image goldImage = new Image("resources/views/res/goldcoin.png");

    /**
     * Creates a gold coin at the given cell.
     *
     * @param position the cell occupied by the coin
     */
    GoldCoin(Point position) {
        super(position);
    }

    /**
     * Returns the gold coin's sprite.
     *
     * @return the gold coin image
     */
    @Override
    public Image getImage() {
        return goldImage;
    }

    /**
     * Returns the point value of the gold coin.
     *
     * @return the point value
     */
    @Override
    public int getPoints() {
        return POINT_VALUE;
    }
}
