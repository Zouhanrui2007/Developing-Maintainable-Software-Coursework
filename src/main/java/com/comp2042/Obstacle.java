package com.comp2042;

import javafx.scene.paint.Color;

import java.awt.*;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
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
                // skip a wall if it splits the board or creates a new dead end
                if (createsDeadEnd(p) || !openCellsAreConnected(p)) {
                    obstacles.removeLast();
                } else {
                    added++;
                }
            }
        }
    }

    private boolean createsDeadEnd(Point addedWall) { // check if a nearby cell is left with one exit or none
        for (Point neighbor : openNeighbors(addedWall)) {
            // this cell lost one route when the wall was added
            if (openNeighbors(neighbor).size() <= 1) {
                return true;
            }
        }
        return false;
    }

    // check that all open cells can still be reached from one starting cell
    private boolean openCellsAreConnected(Point addedWall) {
        List<Point> neighbors = openNeighbors(addedWall);
        if (neighbors.isEmpty()) {
            return false;
        }

        Set<Point> visited = new HashSet<>();
        ArrayDeque<Point> pending = new ArrayDeque<>();
        Point start = neighbors.getFirst();
        visited.add(start);
        pending.add(start);
        while (!pending.isEmpty()) {
            // visit each open cell once by moving up, down, left or right
            for (Point neighbor : openNeighbors(pending.removeFirst())) {
                if (visited.add(neighbor)) {
                    pending.addLast(neighbor);
                }
            }
        }
        return visited.size() == x * y - obstacles.size();
    }

    // prefer open areas and straight passages over corners and dead ends
    int coinSpace(Point position) {
        List<Point> neighbors = openNeighbors(position);
        if (neighbors.size() != 2) {
            return Math.min(neighbors.size(), 3);
        }
        Point first = neighbors.getFirst();
        Point second = neighbors.getLast();
        // two opposite exits make a straight passage
        return first.x == second.x || first.y == second.y ? 3 : 2;
    }

    private List<Point> openNeighbors(Point position) {
        List<Point> neighbors = new ArrayList<>(4);
        for (Point neighbor : List.of(new Point(position.x - 1, position.y), new Point(position.x + 1, position.y),
                new Point(position.x, position.y - 1), new Point(position.x, position.y + 1))) {
            if (isOnBoard(neighbor) && !contains(neighbor)) {
                neighbors.add(neighbor);
            }
        }
        return neighbors;
    }

    public Color getColor() {
        return color;
    }

    boolean addObstacle(Point position) {
        if (!isOnBoard(position) || contains(position)) {
            return false;
        }
        obstacles.add(new Point(position));
        return true;
    }

    private boolean isOnBoard(Point position) {
        return position.x >= 0 && position.x < x && position.y >= 0 && position.y < y;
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
