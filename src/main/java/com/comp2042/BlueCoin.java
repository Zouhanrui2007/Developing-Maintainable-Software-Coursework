//collect the ability into the coin file
package com.comp2042;

import javafx.scene.image.Image;

import java.awt.Point;

public class BlueCoin extends Coin {    //define blue coin as a kind of coin
    private final Image blueImage = new Image("resources/views/res/bluecoin.png");

    public BlueCoin(int width, int height, Snake snake, Obstacle obstacle) {
        super(width, height, snake, obstacle);
    }

    BlueCoin(Point position) {
        super(position);
    }


    @Override
    public void onCollected(Snake snake, Game game, Obstacle obstacle) {  //define what to do after eaten
        snake.ignoreBorders(allowsBorderWrapping());
    }

    @Override
    boolean allowsBorderWrapping() { // let the snake cross the board edges in both modes
        return true;
    }

    @Override
    public Image getImage() {
        return blueImage;
    }
}
