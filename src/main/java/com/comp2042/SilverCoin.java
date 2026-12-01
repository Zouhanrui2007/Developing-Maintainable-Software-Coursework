package com.comp2042;

import javafx.scene.image.Image;
import java.util.Random;

public class SilverCoin extends Coin {
    private final Image silverImage = new Image("resources/views/res/silvercoin.png");

    public SilverCoin(int width, int height, Snake snake, Obstacle obstacle) {
        super(width, height, snake, obstacle);
    }

    @Override
    public void onCollected(Snake snake, Game game, Obstacle obstacle) {
        Random random = new Random();
        int boardArea = game.getWidth() * game.getHeight();
        int amount = random.nextInt(Math.max(1, boardArea / 20)) + 3;

        int previousCount = obstacle.getObstacleCount();
        obstacle.newObstacles(snake, this, amount);
        game.decMaxScore(obstacle.getObstacleCount() - previousCount);
    }

    @Override
    public Image getImage() {
        return silverImage;
    }
}
