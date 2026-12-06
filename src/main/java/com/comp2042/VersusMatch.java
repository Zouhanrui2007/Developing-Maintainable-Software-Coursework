package com.comp2042;

import java.awt.Point;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.TimeUnit;

final class VersusMatch {
    static final int BOARD_SIZE = 20;
    static final int TURN_MILLIS = 25; // update the match clock every 25 milliseconds

    private static final int TURNS_PER_SECOND = 1000 / TURN_MILLIS;
    private static final int MATCH_TURNS = 60 * TURNS_PER_SECOND;
    private static final int RESPAWN_TURNS = 3 * TURNS_PER_SECOND;
    private static final int BASE_SPEED = 8;
    private static final int FLASH_TURNS = TURNS_PER_SECOND / 4; // make each flash last a quarter of a second
    private static final int COIN_COUNT = 2;
    private static final int DEATH_PENALTY = 5;

    private final Player first = new Player(new Cell(5, 10), Direction.RIGHT);
    private final Player second = new Player(new Cell(14, 10), Direction.LEFT);
    private final Obstacle obstacles = new Obstacle(BOARD_SIZE, BOARD_SIZE);
    // store the type of coin at each occupied coin cell
    private final Map<Cell, Coin> coins = new HashMap<>();
    private final Random random = new Random();
    private final Robot robot;
    private int turnsLeft = MATCH_TURNS;
    private final PropManager props = new PropManager(random,
            () -> TimeUnit.MILLISECONDS.toNanos((long) (MATCH_TURNS - turnsLeft) * TURN_MILLIS));

    VersusMatch(boolean robotOpponent) { // place snakes and two coins on a fresh board
        robot = robotOpponent ? new Robot() : null;
        first.placeAtStart();
        second.placeAtStart();
        props.resume();
        fillCoins(false);
    }


    Player getFirst() { // give the controller to player1
        return first;
    }


    Player getSecond() {    // give the controller to player2
        return second;
    }


    Map<Cell, Coin> getCoins() { // give the view a copy of current coin positions
        return Map.copyOf(coins);
    }

    List<Point> getObstacles() { // give the view a copy of the obstacle positions
        return obstacles.getObstacles();
    }

    PropManager getProps() {
        return props;
    }


    int getSecondsLeft() {
        // round up the remaining turns so the clock only shows zero when time is up
        return (turnsLeft + TURNS_PER_SECOND - 1) / TURNS_PER_SECOND;
    }


    boolean isFinished() {  // check whether the match has run out of turns
        return turnsLeft == 0;
    }


    boolean advanceTurn() {    // replace coins and advance the clock
        if (isFinished()) {
            return false;
        }
        // prop timers use the match clock so they pause whenever turns pause
        turnsLeft--;
        Move firstMove = first.planMove(coins);
        Move secondMove = second.planMove(coins);
        if (robot != null && secondMove != null) {
            secondMove = planRobotMove(firstMove);
        }

        // use the same board state to check both snakes for collisions
        boolean sameCell = firstMove != null && secondMove != null && firstMove.head().equals(secondMove.head());
        boolean firstCrash = sameCell || crashes(firstMove, first, second, secondMove);
        boolean secondCrash = sameCell || crashes(secondMove, second, first, firstMove);
        Coin firstCoin = applyMove(first, firstMove, firstCrash);
        Coin secondCoin = applyMove(second, secondMove, secondCrash);
        // place new obstacles after both moves so neither player gets priority
        addSilverObstacles(firstCoin);
        addSilverObstacles(secondCoin);
        tryRespawn(first, second);
        tryRespawn(second, first);
        fillCoins(true);
        if (isFinished()) {
            props.reset();
            first.inventory.reset();
            second.inventory.reset();
        } else {
            // roll for both pickups if the players eat coins on the same turn
            spawnProp(firstCoin);
            spawnProp(secondCoin);
        }
        // report whether either player collected a coin this turn
        return firstCoin != null || secondCoin != null;
    }

    // choose a robot direction after the normal movement timer allows a step
    private Move planRobotMove(Move firstMove) {
        // let the robot plan through walls while its hammer is active
        var occupied = new HashSet<>(first.body);
        occupied.addAll(second.body);
        if (!second.inventory.hammer().isActive(props.gameTime())) {
            for (Point wall : obstacles.getObstacles()) {
                occupied.add(new Cell(wall.x, wall.y));
            }
        }
        Direction direction = robot.chooseDirection(second.body.getLast(), second.direction, second.wrapsBorders,
                coins.keySet(), occupied::contains,
                candidate -> {
                    Move move = second.moveInDirection(coins, candidate);
                    // use the match collision rules and avoid the other snake's next cell
                    return !crashes(move, second, first, firstMove)
                            && (firstMove == null || !move.head().equals(firstMove.head()));
                });
        second.turn(direction);
        return second.moveInDirection(coins, second.nextDirection);
    }

    private boolean crashes(Move move, Player player, Player opponent, Move opponentMove) {
        if (move == null) { // check  the next head position hits anything
            return false;
        }
        Cell head = move.head();
        return !head.isOnBoard() || (!player.inventory.hammer().isActive(props.gameTime())
                && obstacles.contains(head.toPoint()))
                || player.blocks(head, move) || opponent.blocks(head, opponentMove);
    }


    private Coin applyMove(Player player, Move move, boolean crash) {
        if (crash) {    // apply collision result or move the snake and award points for a coin
            // spend one heart to skip this death penalty
            if (!player.inventory.extraLife().consume()) {
                player.score = Math.max(0, player.score - DEATH_PENALTY);
            }
            player.body.clear();
        } else if (move != null) {  // minus point and clear the body and record length
            Point head = move.head().toPoint();
            // remove the wall only after both players' collisions have been checked
            player.inventory.hammer().breakObstacle(obstacles, head, props.gameTime(), false);
            player.direction = player.nextDirection;
            player.body.add(move.head());
            Coin collected = null;
            if (move.eatsCoin()) {
                // use the coin type to award points and grow by one cell
                collected = coins.remove(move.head());
                player.score += collected.getPoints();
                player.targetLength++;
                // replace this player's speed and border effects with those of the latest coin
                player.speedBonus = collected.getSpeedBonus();
                player.wrapsBorders = collected.allowsBorderWrapping();
            }
            if (!move.keepsTail()) {
                player.body.removeFirst();
            }
            // give a prop to the player whose head reaches it
            props.collectAt(head, player.inventory);
            return collected;
        }
        return null;
    }

    private void addSilverObstacles(Coin coin) {
        if (coin instanceof SilverCoin silver) {
            // keep new obstacles away from both snakes, coins and spawn areas
            obstacles.newObstacles(silver.randomObstacleCount(),
                    position -> reservedForMatch(position) || props.hasDropAt(position));
        }
    }

    private boolean reservedForMatch(Point position) {
        Cell cell = new Cell(position.x, position.y);
        return occupiedBySnakeOrCoin(cell) || first.protectsStart(cell) || second.protectsStart(cell);
    }

    private boolean occupiedBySnakeOrCoin(Cell cell) {
        return first.body.contains(cell) || second.body.contains(cell) || coins.containsKey(cell);
    }

    private void spawnProp(Coin coin) {
        if (coin != null) {
            props.spawnAfterCoin(BOARD_SIZE, BOARD_SIZE, obstacles, this::reservedForMatch);
        }
    }

    private void tryRespawn(Player player, Player opponent) {
        // wait until starting cells are free before starting
        if (player.body.isEmpty() && !opponent.body.contains(player.startHead)
                && !opponent.body.contains(player.startTail)) {
            // clear coins to make they can be placed elsewhere
            coins.remove(player.startHead);
            coins.remove(player.startTail);
            player.placeAtStart();
            player.cooldown = RESPAWN_TURNS;
        }
    }

    private void fillCoins(boolean powerUp) {      // avoid putting two coins in the same cell
        if (coins.size() == COIN_COUNT) {
            return;
        }
        List<Point> freeCells = Coin.findFreeCells(BOARD_SIZE, BOARD_SIZE,
                position -> occupiedBySnakeOrCoin(new Cell(position.x, position.y)) || obstacles.contains(position));
        while (coins.size() < COIN_COUNT && !freeCells.isEmpty()) {
            Point position = props.takeCoinPosition(freeCells, obstacles);

            Coin coin = Coin.spawnAt(position, random, powerUp, obstacles.getObstacleCount() == 0);
            coins.put(new Cell(position.x, position.y), coin);  // allow silver only when the board has no obstacles
        }
    }

    record Cell(int x, int y) {
        boolean isOnBoard() {
            return x >= 0 && x < BOARD_SIZE && y >= 0 && y < BOARD_SIZE;
        }

        Point toPoint() {
            return new Point(x, y);
        }
    }

    enum Direction {
        UP(0, -1), DOWN(0, 1), LEFT(-1, 0), RIGHT(1, 0);

        private final int dx;
        private final int dy;


        Direction(int dx, int dy) { // store how far the snake moves along each axis in one turn
            this.dx = dx;
            this.dy = dy;
        }

        boolean isOppositeTo(Direction direction) {
            return dx == -direction.dx && dy == -direction.dy;
        }

        // find the next cell using the same border rule for both players
        Cell nextCell(Cell head, boolean wrapsBorders) {
            Cell next = new Cell(head.x() + dx, head.y() + dy);
            if (wrapsBorders) {
                // move the head to the opposite edge while the blue effect is active
                return new Cell(Math.floorMod(next.x(), BOARD_SIZE), Math.floorMod(next.y(), BOARD_SIZE));
            }
            return next;
        }
    }


    private record Move(Cell head, boolean eatsCoin, boolean keepsTail) {
        // keep the planned result so both moves can be checked
    }

    static final class Player {
        private final Cell startHead;
        private final Cell startTail;
        private final Direction startDirection;
        private final ArrayList<Cell> body = new ArrayList<>();
        private final PropManager.Inventory inventory = new PropManager.Inventory();
        private int targetLength = 2;
        private int score;
        private int cooldown;
        private double moveProgress;
        private double speedBonus;
        private boolean wrapsBorders;
        private Direction direction;
        private Direction nextDirection;


        private Player(Cell startHead, Direction startDirection) {
            // save starting direction, find the tail cell behind the head
            this.startHead = startHead;
            this.startDirection = startDirection;
            startTail = new Cell(startHead.x() - startDirection.dx, startHead.y() - startDirection.dy);
        }

        List<Cell> getBody() {
            return List.copyOf(body);
        }


        int getScore() {    // return the current score after coin rewards and collision penalties
            return score;
        }

        int getHearts() {
            return inventory.extraLife().getLives();
        }

        long getHammerSeconds(long now) {
            return inventory.hammer().secondsLeft(now);
        }

        boolean isFlashing() {
            return cooldown > 0 && (RESPAWN_TURNS - cooldown) % TURNS_PER_SECOND < FLASH_TURNS;
        }   //snake for the first two turns of each cooldown second


        void turn(Direction next) { // accept change of direction per turn
            if (cooldown == 0 && !body.isEmpty() && nextDirection == direction
                    && !next.isOppositeTo(direction)) {
                nextDirection = next;
            }
        }

        private void countDown() {
            // reduce player's respawn cooldown by one turn
            if (cooldown > 0) {
                cooldown--;
            }
        }


        private Move planMove(Map<Cell, Coin> coins) {
            // predict next head cell and tail movement without changing board
            if (body.isEmpty() || !readyToMove()) {
                return null;
            }
            return moveInDirection(coins, nextDirection);
        }

        private Move moveInDirection(Map<Cell, Coin> coins, Direction direction) {
            Cell next = direction.nextCell(body.getLast(), wrapsBorders);
            boolean eatsCoin = coins.containsKey(next);
            return new Move(next, eatsCoin, eatsCoin || body.size() < targetLength);
            // keep the tail in place while growing into recorded length
        }

        private boolean readyToMove() {
            if (cooldown > 0) {
                countDown();
                // give the player time to turn before the first move after respawning
                return false;
            }
            // speed up this snake without changing the match clock or its opponent
            moveProgress += BASE_SPEED + speedBonus;
            if (moveProgress < TURNS_PER_SECOND) {
                return false;
            }
            moveProgress -= TURNS_PER_SECOND;
            return true;
        }

        private boolean protectsStart(Cell cell) {
            // leave enough room for the snake to move after respawning
            return Math.abs(cell.x() - startHead.x()) + Math.abs(cell.y() - startHead.y()) <= 1;
        }

        private boolean blocks(Cell cell, Move move) {
            // allow entry into the tail cell only if it will move away this turn
            int firstBlocked = move != null && !move.keepsTail() ? 1 : 0;
            return body.lastIndexOf(cell) >= firstBlocked;
        }

        private void placeAtStart() {   // place the head and tail at the start and reset the direction
            body.add(startTail);
            body.add(startHead);
            direction = startDirection;
            nextDirection = startDirection;
            // clear the coin effects when the snake respawns
            moveProgress = 0;
            speedBonus = 0;
            wrapsBorders = false;
        }
    }
}
