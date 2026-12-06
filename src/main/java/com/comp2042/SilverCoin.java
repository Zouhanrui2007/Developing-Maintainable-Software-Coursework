package com.comp2042;

import javafx.scene.image.Image;
import java.awt.Point;
import java.util.Random;
import java.util.function.Predicate;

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
        onCollected(snake, game, obstacle, position -> false);
    }

    @Override
    void onCollected(Snake snake, Game game, Obstacle obstacle, Predicate<Point> reserved) {
        int previousCount = obstacle.getObstacleCount();
        // keep any props on the board clear when the silver coin adds walls
        obstacle.newObstacles(snake, this, randomObstacleCount(), reserved);
        game.decMaxScore(obstacle.getObstacleCount() - previousCount);
    }

    // choose the obstacle count the same way in both modes
    int randomObstacleCount() {
        return new Random().nextInt(10, 16);
    }

    @Override
    public Image getImage() {
        return silverImage;
    }
}
