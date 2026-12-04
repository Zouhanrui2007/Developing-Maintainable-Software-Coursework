package com.comp2042;

import javafx.scene.image.Image;
import java.awt.Point;
import java.util.Random;

public class SilverCoin extends Coin {
    private final Image silverImage = new Image("resources/views/res/silvercoin.png");

    public SilverCoin(int width, int height, Snake snake, Obstacle obstacle) {
        super(width, height, snake, obstacle);
    }

    SilverCoin(Point position) {
        super(position);
    }

    @Override
    public void onCollected(Snake snake, Game game, Obstacle obstacle) {
        int previousCount = obstacle.getObstacleCount();
        obstacle.newObstacles(snake, this, randomObstacleCount(game.getWidth() * game.getHeight()));
        game.decMaxScore(obstacle.getObstacleCount() - previousCount);
    }

    // choose the obstacle count the same way in both modes
    int randomObstacleCount(int boardArea) {
        Random random = new Random();
        return random.nextInt(Math.max(1, boardArea / 20)) + 3;
    }

    @Override
    public Image getImage() {
        return silverImage;
    }
}
