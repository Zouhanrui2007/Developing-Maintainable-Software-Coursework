package com.comp2042;

import javafx.scene.paint.Color;

import java.awt.*;
import java.util.ArrayList;
import java.util.Random;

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

            if (p.equals(snake.getHead()) || snake.getBody().contains(p)
                    || obstacles.contains(p) || p.equals(coin.getPos())) {
                continue;
            }

            obstacles.add(p);
            added++;
        }
        }

    public Color getColor() {
        return color;
    }

    public ArrayList<Point> getObstacles() {
        return obstacles;
    }

    public void reset() {
        obstacles.clear();
    }
}
