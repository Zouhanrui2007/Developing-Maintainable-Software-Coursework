package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

/**
 * Spawns, times and collects the hammer and heart props for a game.
 */
final class PropManager {
    private static final int SPAWN_PERCENT = 20;
    private static final long DROP_DURATION = TimeUnit.SECONDS.toNanos(5);
    private static final long FLASH_INTERVAL = TimeUnit.MILLISECONDS.toNanos(500);

    private final List<Drop> drops = new ArrayList<>();
    private final Random random;
    private final LongSupplier clock;
    private long elapsed;
    private long resumedAt;
    private boolean running;

    /**
     * Creates a prop manager with the given random source and clock.
     *
     * @param random the random source
     * @param clock  the clock returning the current game time in nanoseconds
     */
    PropManager(Random random, LongSupplier clock) {
        this.random = random;
        this.clock = clock;
    }

    // measure active game time separately from the snake's speed
    /**
     * Starts or resumes the prop clock.
     */
    void resume() {
        if (!running) {
            resumedAt = clock.getAsLong();
            running = true;
        }
    }

    /**
     * Pauses the prop clock.
     */
    void pause() {
        elapsed = gameTime();
        running = false;
    }

    /**
     * Returns the active game time in nanoseconds.
     *
     * @return the active game time
     */
    long gameTime() {
        return running ? elapsed + (clock.getAsLong() - resumedAt) : elapsed;
    }

    /**
     * Clears the clock and every prop on the board.
     */
    void reset() {
        running = false;
        elapsed = 0;
        drops.clear();
    }

    // keep the snake, its starting area and the new coin clear
    /**
     * Rolls for a prop after a coin is collected in single-player mode.
     *
     * @param game     the game state
     * @param snake    the snake
     * @param coin     the coin just collected, may be null
     * @param obstacle the board obstacles
     */
    void spawnAfterCoin(Game game, Snake snake, Coin coin, Obstacle obstacle) {
        Point coinPosition = coin == null ? null : coin.getPos();
        spawnAfterCoin(game.getWidth(), game.getHeight(), obstacle,
                cell -> snake.occupies(cell) || snake.isSpawnArea(cell) || cell.equals(coinPosition));
    }

    // roll once for each coin and give each spawned prop its own timer
    /**
     * Rolls for a prop while keeping the occupied cells clear.
     *
     * @param width    the number of board columns
     * @param height   the number of board rows
     * @param obstacle the board obstacles
     * @param occupied the cells that must stay clear
     */
    void spawnAfterCoin(int width, int height, Obstacle obstacle, Predicate<Point> occupied) {
        if (random.nextInt(100) >= SPAWN_PERCENT) {
            return;
        }
        long now = gameTime();
        removeExpiredDrops(now);
        var freeCells = Coin.findFreeCells(width, height,
                cell -> occupied.test(cell) || obstacle.contains(cell) || hasDropAt(cell));
        if (!freeCells.isEmpty()) {
            Point position = Coin.takePreferredPosition(freeCells, obstacle, random);
            Type type = random.nextBoolean() ? Type.HAMMER : Type.HEART;
            drops.add(new Drop(position.x, position.y, type, now));
        }
    }

    /**
     * Chooses a coin position that does not collide with a prop.
     *
     * @param game     the game state
     * @param snake    the snake
     * @param obstacle the board obstacles
     * @return the chosen cell
     */
    Point findCoinPosition(Game game, Snake snake, Obstacle obstacle) {
        var freeCells = Coin.findFreeCells(game.getWidth(), game.getHeight(), snake, obstacle);
        return takeCoinPosition(freeCells, obstacle);
    }

    /**
     * Picks a coin position and removes it from the free cells.
     *
     * @param freeCells the cells available for the coin
     * @param obstacle  the board obstacles
     * @return the chosen cell
     */
    Point takeCoinPosition(List<Point> freeCells, Obstacle obstacle) {
        var withoutProps = new ArrayList<>(freeCells);
        withoutProps.removeIf(this::hasDropAt);
        // give the coin priority if a prop occupies the last free cell
        Point position = Coin.takePreferredPosition(withoutProps.isEmpty() ? freeCells : withoutProps,
                obstacle, random);
        freeCells.remove(position);
        drops.removeIf(drop -> drop.isAt(position));
        return position;
    }

    // transfer an unexpired prop from the map to the player's inventory
    /**
     * Collects the prop at the given head cell, if any.
     *
     * @param head      the snake head cell
     * @param inventory the inventory to receive the prop
     */
    void collectAt(Point head, Inventory inventory) {
        long now = gameTime();
        removeExpiredDrops(now);
        for (int index = 0; index < drops.size(); index++) {
            Drop drop = drops.get(index);
            if (drop.isAt(head)) {
                drops.remove(index);
                if (drop.type() == Type.HAMMER) {
                    inventory.hammer().collect(now);
                } else {
                    inventory.extraLife().collect();
                }
                return;
            }
        }
    }

    // give both views only the props that can still be picked up
    /**
     * Returns the props that are still available to pick up.
     *
     * @param now the current game time in nanoseconds
     * @return the active drops
     */
    List<Drop> getActiveDrops(long now) {
        return drops.stream().filter(drop -> !drop.expired(now)).toList();
    }

    /**
     * Removes every prop whose timer has expired.
     *
     * @param now the current game time in nanoseconds
     */
    private void removeExpiredDrops(long now) {
        drops.removeIf(drop -> drop.expired(now));
    }

    /**
     * Returns whether an active prop occupies the given cell.
     *
     * @param position the cell to check
     * @return true when an active prop is present
     */
    boolean hasDropAt(Point position) {
        long now = gameTime();
        return drops.stream().anyMatch(drop -> drop.isAt(position) && !drop.expired(now));
    }

    // keep hammer time and saved hearts separate for each player
    /**
     * A player's hammer and heart inventory.
     *
     * @param hammer   the hammer state
     * @param extraLife the heart state
     */
    record Inventory(Hammer hammer, Heart extraLife) {
        Inventory() {
            this(new Hammer(), new Heart());
        }

        /**
         * Clears both the hammer and heart state.
         */
        void reset() {
            hammer.reset();
            extraLife.reset();
        }
    }

    /**
     * The prop types.
     */
    enum Type {
        HAMMER, HEART
    }

    /**
     * A prop placed on the board.
     *
     * @param x         the column
     * @param y         the row
     * @param type      the prop type
     * @param spawnedAt the spawn time in nanoseconds
     */
    record Drop(int x, int y, Type type, long spawnedAt) {
        /**
         * Returns whether this drop is at the given cell.
         *
         * @param position the cell to check
         * @return true when the drop is at the cell
         */
        boolean isAt(Point position) {
            return x == position.x && y == position.y;
        }

        /**
         * Returns whether the drop has expired.
         *
         * @param now the current game time in nanoseconds
         * @return true when the drop has expired
         */
        boolean expired(long now) {
            return now - spawnedAt >= DROP_DURATION;
        }

        /**
         * Returns the opacity used to flash the drop.
         *
         * @param now the current game time in nanoseconds
         * @return the opacity between 0 and 1
         */
        double opacity(long now) {
            return (now - spawnedAt) / FLASH_INTERVAL % 2 == 0 ? 1 : 0.35;
        }
    }
}
