package com.comp2042;

import javafx.scene.image.Image;

import java.awt.Point;

/**
 * A coin that grants a speed boost when collected.
 */
public class RainbowCoin extends Coin {
    private final Image rainbowImage = new Image("resources/views/res/rainbowcoin.png");

    /**
     * Creates a rainbow coin at the given cell.
     *
     * @param position the cell occupied by the coin
     */
    RainbowCoin(Point position) {
        super(position);
    }


    /**
     * Returns the speed bonus granted by the coin.
     *
     * @return the speed bonus
     */
    @Override
    public double getSpeedBonus() {
        return 5.0;
    }

    /**
     * Returns the rainbow coin's sprite.
     *
     * @return the rainbow coin image
     */
    @Override
    public Image getImage() {
        return rainbowImage;
    }
}
