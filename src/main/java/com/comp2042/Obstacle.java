package com.comp2042;

import javafx.scene.paint.Color;

import java.awt.*;
import java.util.ArrayList;
import java.util.Random;
import java.util.function.Predicate;

public class Obstacle {
    private final Color color = Color.BLACK;
    private final ArrayList<Point> obstacles = new ArrayList<>();
    private final int x;
    private final int y;

    public Obstacle(int x, int y) {
       this.x = x;
       this.y = y;
    }

    public void newObstacles(Snake snake, Coin coin, int amount) {
        Point coinPosition = coin.getPos();
        newObstacles(amount, position -> snake.occupies(position) || position.equals(coinPosition));
    }

    // use the same placement rule with each mode's occupied cells
    void newObstacles(int amount, Predicate<Point> occupied) {
        if (obstacles.size() > 50) {
            return;
        }
        Random rnd = new Random();
        ArrayList<Point> positions = new ArrayList<>();

        for (int row = 0; row < y; row++) {
            for (int col = 0; col < x; col++) {
                positions.add(new Point(col, row));
            }
        }
        int added = 0;
        while (added < amount && !positions.isEmpty()) {
            int index = rnd.nextInt(positions.size());
            Point p = positions.remove(index);

            if (occupied.test(p)) {
                continue;
            }

            if (addObstacle(p)) {
                added++;
            }
        }
    }

    public Color getColor() {
        return color;
    }

    boolean addObstacle(Point position) {
        if (position.x < 0 || position.x >= x || position.y < 0 || position.y >= y || contains(position)) {
            return false;
        }
        obstacles.add(new Point(position));
        return true;
    }

    boolean contains(Point position) {
        return obstacles.contains(position);
    }

    int getObstacleCount() {
        return obstacles.size();
    }

    public ArrayList<Point> getObstacles() {
        ArrayList<Point> snapshot = new ArrayList<>(obstacles.size());
        for (Point position : obstacles) {
            snapshot.add(new Point(position));
        }
        return snapshot;
    }

    public void reset() {
        obstacles.clear();
    }
}
