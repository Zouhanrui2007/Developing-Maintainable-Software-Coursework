package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.function.Predicate;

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

    PropManager(Random random, LongSupplier clock) {
        this.random = random;
        this.clock = clock;
    }

    // measure active game time separately from the snake's speed
    void resume() {
        if (!running) {
            resumedAt = clock.getAsLong();
            running = true;
        }
    }

    void pause() {
        elapsed = gameTime();
        running = false;
    }

    long gameTime() {
        return running ? elapsed + (clock.getAsLong() - resumedAt) : elapsed;
    }

    void reset() {
        running = false;
        elapsed = 0;
        drops.clear();
    }

    // keep the snake, its starting area and the new coin clear
    void spawnAfterCoin(Game game, Snake snake, Coin coin, Obstacle obstacle) {
        Point coinPosition = coin == null ? null : coin.getPos();
        spawnAfterCoin(game.getWidth(), game.getHeight(), obstacle,
                cell -> snake.occupies(cell) || snake.isSpawnArea(cell) || cell.equals(coinPosition));
    }

    // roll once for each coin and give each spawned prop its own timer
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

    Point findCoinPosition(Game game, Snake snake, Obstacle obstacle) {
        var freeCells = Coin.findFreeCells(game.getWidth(), game.getHeight(), snake, obstacle);
        return takeCoinPosition(freeCells, obstacle);
    }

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
    List<Drop> getActiveDrops(long now) {
        return drops.stream().filter(drop -> !drop.expired(now)).toList();
    }

    private void removeExpiredDrops(long now) {
        drops.removeIf(drop -> drop.expired(now));
    }

    boolean hasDropAt(Point position) {
        long now = gameTime();
        return drops.stream().anyMatch(drop -> drop.isAt(position) && !drop.expired(now));
    }

    // keep hammer time and saved hearts separate for each player
    record Inventory(Hammer hammer, heart extraLife) {
        Inventory() {
            this(new Hammer(), new heart());
        }

        void reset() {
            hammer.reset();
            extraLife.reset();
        }
    }

    enum Type {
        HAMMER, HEART
    }

    record Drop(int x, int y, Type type, long spawnedAt) {
        boolean isAt(Point position) {
            return x == position.x && y == position.y;
        }

        boolean expired(long now) {
            return now - spawnedAt >= DROP_DURATION;
        }

        double opacity(long now) {
            return (now - spawnedAt) / FLASH_INTERVAL % 2 == 0 ? 1 : 0.35;
        }
    }
}
