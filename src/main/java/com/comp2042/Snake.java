package com.comp2042;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.awt.*;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.function.Predicate;

/**
 * Models the snake: its head, body, direction, border wrapping and collisions.
 */
public class Snake {
    // the offsets follow the sprite angles clockwise from up
    private static final int[][] STEP_OFFSETS = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

    private boolean dead = false;
    private final Point head = new Point();
    private final ArrayList<Point> body = new ArrayList<>();
    private final int gx;
    private final int gy;
    private boolean ignoreBorders = false;
    private int targetLength;
    private final boolean noBorder;
    private final Obstacle obstacle;
    private final Image imgInputHead = new Image("resources/views/res/snakehead.png");
    private final ImageView imageHead = new ImageView(imgInputHead);
    private final Image imgInputBody = new Image("resources/views/res/snakebody.png");
    private final ImageView imageBody = new ImageView(imgInputBody);
    private final Image imgInputTurn = new Image("resources/views/res/snaketurnleft.png");
    private final ImageView imageTurn = new ImageView(imgInputTurn);
    private final Image imgInputTail = new Image("resources/views/res/snaketail.png");
    private final ImageView imageTail = new ImageView(imgInputTail);
    private int snakeDir = 270;

    /**
     * Creates a snake at the centre of the board.
     *
     * @param x         the number of board columns
     * @param y         the number of board rows
     * @param noBorder  whether the snake wraps around the borders
     * @param obstacle  the board obstacles
     */
    public Snake(int x, int y, boolean noBorder, Obstacle obstacle) {
        Game.validateBoardDimensions(x, y);
        this.obstacle = obstacle;
        this.noBorder = noBorder;
        this.gx = x;
        this.gy = y;
        resetToStart(2);
    }

    /**
     * Moves the snake one cell in the given direction.
     *
     * @param dir the direction, U, R, D or L
     */
    public void move(char dir) {
        move(dir, _ -> false);
    }

    /**
     * Moves the snake and lets the given predicate break obstacles in its path.
     *
     * @param dir           the direction, U, R, D or L
     * @param breakObstacle decides whether an obstacle at the next cell is broken
     */
    void move(char dir, Predicate<Point> breakObstacle) {
        Point previousHead = new Point(head);
        switch (dir) {
            case 'U' -> snakeDir = 0;
            case 'R' -> snakeDir = 90;
            case 'D' -> snakeDir = 180;
            case 'L' -> snakeDir = 270;
            default -> {
                return;
            }
        }

        Point next = nextCell(previousHead, snakeDir / 90);
        if (next == null) {
            dead = true;
            return;
        }
        head.setLocation(next);
        if (dead) {
            return;
        }
        if (obstacle.contains(head) && !breakObstacle.test(new Point(head))) {
            head.setLocation(previousHead);
            dead = true;
            return;
        }

        body.add(previousHead);
        if (hitSelf()) {
            dead = true;
        }
    }

    /**
     * Returns the rotation for a body segment.
     *
     * @param bodyCount the index of the body segment
     * @return the rotation in degrees
     */
    public int getBodyDir(int bodyCount) {
        if (bodyCount == 0) {
            return 0;
        } else if (body.get(bodyCount).getY() == body.get(bodyCount - 1).getY()) {
            return 270;
        } else {
            return 0;
        }
    }

    /**
     * Grows or shrinks the snake depending on whether it reached a coin.
     *
     * @param coin the coin to check, may be null
     * @return true when the coin was eaten
     */
    public boolean ateCoin(Coin coin) {
        boolean collected = coin != null && head.equals(coin.getPos());
        if (collected) {
            targetLength++;
        } else if (getLength() > targetLength) {
            // keep the tail in place while regrowing after a classic revive
            body.removeFirst();
        }
        return collected;
    }

    /**
     * Returns whether the given cell is outside the board.
     *
     * @param position the cell to check
     * @return true when the cell is outside the board
     */
    private boolean borderControl(Point position) {
        return position.x < 0 || position.y < 0 || position.x >= gx || position.y >= gy;
    }

    /**
     * Returns whether the head overlaps its own body.
     *
     * @return true when the snake hit itself
     */
    public boolean hitSelf() {
        // count the tail as blocked while it stays in place for regrowth
        int blockedFrom = getLength() <= targetLength ? 0 : 1;
        return body.lastIndexOf(head) >= blockedFrom;
    }

    /**
     * Returns whether the snake occupies the given cell.
     *
     * @param position the cell to check
     * @return true when the cell is occupied
     */
    boolean occupies(Point position) {
        return head.equals(position) || body.contains(position);
    }

    // start with two segments and remember the length to grow back to
    /**
     * Resets the snake to its starting position.
     *
     * @param length the length the snake should regrow to
     */
    final void resetToStart(int length) {
        head.setLocation(gx / 2, gy / 2);
        body.clear();
        body.add(new Point(head.x + 1, head.y));
        targetLength = length;
        snakeDir = 270;
        dead = false;
        ignoreBorders = false;
    }

    /**
     * Returns whether the given cell is part of the snake's spawn area.
     *
     * @param position the cell to check
     * @return true when the cell is in the spawn area
     */
    boolean isSpawnArea(Point position) {
        return position.y == gy / 2 && Math.abs(position.x - gx / 2) <= 1;
    }

    /**
     * Returns the current snake length.
     *
     * @return the number of body segments plus the head
     */
    int getLength() {
        return body.size() + 1;
    }

    /**
     * Returns the length the snake is regrowing to.
     *
     * @return the target length
     */
    int getTargetLength() {
        return targetLength;
    }

    /**
     * Returns whether border wrapping is active.
     *
     * @return true when the snake wraps around the borders
     */
    boolean wrapsBorders() {
        return ignoreBorders || noBorder;
    }

    /**
     * Returns whether the snake has a safe route for the next few steps.
     *
     * @param steps     the number of steps to look ahead
     * @param openCells the number of open cells on the board
     * @return true when a safe route exists
     */
    boolean hasSafeRoute(int steps, int openCells) {
        // try the next few moves on a copy of the body while placing walls
        var trail = new ArrayDeque<>(body);
        trail.addLast(head);
        return hasSafeRoute(trail, snakeDir / 90, steps, openCells);
    }

    /**
     * Recursively searches for a safe route from the current heading.
     *
     * @param trail     the cells the snake currently occupies
     * @param heading   the current direction index
     * @param steps     the remaining steps to search
     * @param openCells the number of open cells on the board
     * @return true when a safe route exists
     */
    private boolean hasSafeRoute(ArrayDeque<Point> trail, int heading, int steps, int openCells) {
        if (steps == 0 || trail.size() == openCells) {
            return true;
        }
        Point from = trail.getLast();
        // the tail only moves once the snake has finished regrowing
        Point tail = trail.size() < targetLength ? null : trail.removeFirst();
        boolean safe = false;
        for (int turn = -1; turn <= 1 && !safe; turn++) {
            int direction = Math.floorMod(heading + turn, STEP_OFFSETS.length);
            Point next = nextCell(from, direction);
            if (next != null && !obstacle.contains(next) && !trail.contains(next)) {
                trail.addLast(next);
                safe = hasSafeRoute(trail, direction, steps - 1, openCells);
                trail.removeLast();
            }
        }
        if (tail != null) {
            trail.addFirst(tail);
        }
        return safe;
    }

    /**
     * Returns the cell reached by moving in the given direction.
     *
     * @param from      the starting cell
     * @param direction the direction index
     * @return the next cell, or null when the move is blocked by a border
     */
    private Point nextCell(Point from, int direction) {
        int[] offset = STEP_OFFSETS[direction];
        Point next = new Point(from.x + offset[0], from.y + offset[1]);
        if (!borderControl(next)) {
            return next;
        }
        if (!wrapsBorders()) {
            return null;
        }
        next.setLocation(Math.floorMod(next.x, gx), Math.floorMod(next.y, gy));
        return next;
    }

    /**
     * Returns a defensive copy of the body cells.
     *
     * @return the body cells
     */
    public ArrayList<Point> getBody() {
        ArrayList<Point> snapshot = new ArrayList<>(body.size());
        for (Point segment : body) {
            snapshot.add(new Point(segment));
        }
        return snapshot;
    }

    /**
     * Returns a defensive copy of the head position.
     *
     * @return the head position
     */
    public Point getHead() {
        return new Point(head);
    }

    /**
     * Returns whether the snake is dead.
     *
     * @return true when the snake is dead
     */
    public boolean getDead() {
        return dead;
    }

    /**
     * Sets whether the snake ignores the board borders.
     *
     * @param ign true to enable border wrapping
     */
    public void ignoreBorders(boolean ign) {
        ignoreBorders = ign;
    }

    /**
     * Returns the head sprite view.
     *
     * @return the head image view
     */
    public ImageView getImageViewHead() {
        return imageHead;
    }

    /**
     * Returns the body sprite view.
     *
     * @return the body image view
     */
    public ImageView getImageViewBody() {
        return imageBody;
    }

    /**
     * Returns the corner sprite view.
     *
     * @return the corner image view
     */
    public ImageView getImageViewTurn() {
        return imageTurn;
    }

    /**
     * Returns the snake's facing direction in degrees.
     *
     * @return the direction in degrees
     */
    public int getSnakeDir() {
        return snakeDir;
    }

    /**
     * Returns the tail sprite view.
     *
     * @return the tail image view
     */
    public ImageView getImageViewTail() {
        return imageTail;
    }
}
