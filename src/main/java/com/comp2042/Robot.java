package com.comp2042;

import com.comp2042.VersusMatch.Cell;
import com.comp2042.VersusMatch.Direction;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

/**
 * Breadth-first pathfinding used by the versus robot opponent.
 */
final class Robot {
    // look for the closest coin and prefer more space when two routes are equally good
    /**
     * Chooses the direction with the closest reachable coin, preferring more space.
     *
     * @param head          the robot snake's head
     * @param heading       the current direction
     * @param wrapsBorders  whether the snake wraps around the borders
     * @param coins         the coin cells
     * @param blocked       the cells that cannot be entered
     * @param safeFirstStep whether a first step is safe
     * @return the chosen direction
     */
    Direction chooseDirection(Cell head, Direction heading, boolean wrapsBorders, Set<Cell> coins,
                              Predicate<Cell> blocked, Predicate<Direction> safeFirstStep) {
            // keep the current direction if there is no safe first step
        Direction bestDirection = heading;
        int bestDistance = Integer.MAX_VALUE;
        int bestArea = -1;
        for (Direction direction : Direction.values()) {
                // skip turns that reverse the snake or cause an immediate collision
            if (direction.isOppositeTo(heading) || !safeFirstStep.test(direction)) {
                continue;
            }
            Cell next = direction.nextCell(head, wrapsBorders);
            Route route = search(next, head, wrapsBorders, coins, blocked);
            if (route.distance() < bestDistance
                    || (route.distance() == bestDistance && route.area() > bestArea)) {
                bestDirection = direction;
                bestDistance = route.distance();
                bestArea = route.area();
            }
        }
        return bestDirection;
    }

    // count steps to the first reachable coin and how much space the route opens up
    /**
     * Searches from the given cell for the nearest coin and open area.
     *
     * @param start        the first cell
     * @param head         the snake's head
     * @param wrapsBorders whether the snake wraps around the borders
     * @param coins        the coin cells
     * @param blocked      the cells that cannot be entered
     * @return the route distance and area
     */
    private Route search(Cell start, Cell head, boolean wrapsBorders, Set<Cell> coins, Predicate<Cell> blocked) {
        Set<Cell> visited = new HashSet<>();
        ArrayDeque<Cell> pending = new ArrayDeque<>();
        visited.add(start);
        pending.add(start);
        int distance = 1;
        int nearestCoin = Integer.MAX_VALUE;
        while (!pending.isEmpty()) {
                // check all cells at the same distance before moving one step farther
            int layerSize = pending.size();
            for (int i = 0; i < layerSize; i++) {
                Cell cell = pending.removeFirst();
                if (nearestCoin == Integer.MAX_VALUE && coins.contains(cell)) {
                    nearestCoin = distance;
                }
                    // keep searching after finding a coin to measure the available space
                for (Direction direction : Direction.values()) {
                    Cell next = direction.nextCell(cell, wrapsBorders);
                    if (next.isOnBoard() && !next.equals(head) && !blocked.test(next) && visited.add(next)) {
                        pending.addLast(next);
                    }
                }
            }
            distance++;
        }
        return new Route(nearestCoin, visited.size());
    }

    /**
     * A search result: distance to the nearest coin and the open area reached.
     *
     * @param distance the distance to the nearest coin
     * @param area     the number of reachable cells
     */
    private record Route(int distance, int area) {
    }
}
