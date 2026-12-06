package com.comp2042;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;

import java.awt.*;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.function.Predicate;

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

    public Snake(int x, int y, boolean noBorder, Obstacle obstacle) {
        Game.validateBoardDimensions(x, y);
        this.obstacle = obstacle;
        this.noBorder = noBorder;
        this.gx = x;
        this.gy = y;
        resetToStart(2);
    }

    public void move(char dir) {
        move(dir, position -> false);
    }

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

    public int getBodyDir(int bodyCount) {
        if (bodyCount == 0) {
            return 0;
        } else if (body.get(bodyCount).getY() == body.get(bodyCount - 1).getY()) {
            return 270;
        } else {
            return 0;
        }
    }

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

    private boolean borderControl(Point position) {
        return position.x < 0 || position.y < 0 || position.x >= gx || position.y >= gy;
    }

    public boolean hitSelf() {
        // count the tail as blocked while it stays in place for regrowth
        int blockedFrom = getLength() <= targetLength ? 0 : 1;
        return body.lastIndexOf(head) >= blockedFrom;
    }

    boolean occupies(Point position) {
        return head.equals(position) || body.contains(position);
    }

    // start with two segments and remember the length to grow back to
    void resetToStart(int length) {
        head.setLocation(gx / 2, gy / 2);
        body.clear();
        body.add(new Point(head.x + 1, head.y));
        targetLength = length;
        snakeDir = 270;
        dead = false;
        ignoreBorders = false;
    }

    boolean isSpawnArea(Point position) {
        return position.y == gy / 2 && Math.abs(position.x - gx / 2) <= 1;
    }

    int getLength() {
        return body.size() + 1;
    }

    int getTargetLength() {
        return targetLength;
    }

    boolean wrapsBorders() {
        return ignoreBorders || noBorder;
    }

    boolean hasSafeRoute(int steps, int openCells) {
        // try the next few moves on a copy of the body while placing walls
        var trail = new ArrayDeque<>(body);
        trail.addLast(head);
        return hasSafeRoute(trail, snakeDir / 90, steps, openCells);
    }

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

    public ArrayList<Point> getBody() {
        ArrayList<Point> snapshot = new ArrayList<>(body.size());
        for (Point segment : body) {
            snapshot.add(new Point(segment));
        }
        return snapshot;
    }

    public Point getHead() {
        return new Point(head);
    }

    public boolean getDead() {
        return dead;
    }

    public void ignoreBorders(boolean ign) {
        ignoreBorders = ign;
    }

    public ImageView getImageViewHead() {
        return imageHead;
    }

    public ImageView getImageViewBody() {
        return imageBody;
    }

    public ImageView getImageViewTurn() {
        return imageTurn;
    }

    public int getSnakeDir() {
        return snakeDir;
    }

    public ImageView getImageViewTail() {
        return imageTail;
    }
}
