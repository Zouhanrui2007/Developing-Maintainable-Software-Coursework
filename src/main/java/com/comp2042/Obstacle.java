package com.comp2042;

import javafx.scene.paint.Color;

import java.awt.*;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;

public class Obstacle {
    private static final int SAFE_STEPS = 6;
    private final Color color = Color.BLACK;
    private final ArrayList<Point> obstacles = new ArrayList<>();
    private final int x;
    private final int y;

    public Obstacle(int x, int y) {
       this.x = x;
       this.y = y;
    }

    public void newObstacles(Snake snake, Coin coin, int amount) {
        newObstacles(snake, coin, amount, position -> false);
    }

    void newObstacles(Snake snake, Coin coin, int amount, Predicate<Point> reserved) {
        Point coinPosition = coin.getPos();
        boolean checkBalance = needsBalancedCells(snake.wrapsBorders());
        // keep the starting area and any reserved cells free for the snake and props
        newObstacles(amount, position -> snake.occupies(position) || snake.isSpawnArea(position)
                        || position.equals(coinPosition) || reserved.test(position),
                () -> {
                    // leave enough room for the snake to recover its stored length
                    int openCells = x * y - obstacles.size();
                    return (!checkBalance || Math.abs(openCellBalance()) <= 1)
                            && openCells >= snake.getTargetLength()
                            && snake.hasSafeRoute(SAFE_STEPS, openCells);
                });
    }

    // wrapping across an odd-sized edge can join two cells of the same color
    boolean needsBalancedCells(boolean wrapsBorders) {
        return !wrapsBorders || (x % 2 == 0 && (y == 1 || y % 2 == 0));
    }

    // use the same placement rule with each mode's occupied cells
    void newObstacles(int amount, Predicate<Point> occupied) {
        newObstacles(amount, occupied, () -> true);
    }

    private void newObstacles(int amount, Predicate<Point> occupied, BooleanSupplier layoutAllowed) {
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
                if (createsDeadEnd(p) || !layoutAllowed.getAsBoolean() || !openCellsAreConnected(p)) {
                    obstacles.removeLast();
                } else {
                    added++;
                }
            }
        }
    }

    private int openCellBalance() {
        // a snake filling the board needs to alternate between the two checkerboard colors
        int difference = (x * y) % 2;
        for (Point wall : obstacles) {
            difference += (wall.x + wall.y) % 2 == 0 ? -1 : 1;
        }
        return difference;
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

    boolean removeObstacle(Point position, boolean keepBalanced) {
        if (!obstacles.remove(position)) {
            return false;
        }
        if (keepBalanced) {
            int balance = openCellBalance();
            if (Math.abs(balance) > 1) {
                // reopen a nearby cell of the other color to keep a full board possible
                int colorToOpen = balance > 0 ? 1 : 0;
                obstacles.stream()
                        .filter(wall -> (wall.x + wall.y) % 2 == colorToOpen && !openNeighbors(wall).isEmpty())
                        .min(Comparator.comparingDouble(position::distanceSq))
                        .ifPresent(obstacles::remove);
            }
        }
        return true;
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
