package com.comp2042;

import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.TextAlignment;

import java.awt.*;
import java.util.Arrays;
import java.util.List;

public class GameView {
    private static final Image HAMMER_IMAGE = new Image("resources/props/hammer.png");
    private static final Image HEART_IMAGE = new Image("resources/props/heart.png");

    public Canvas gridCanvas;
    public GraphicsContext gc;

    public Label gameOverLabel;
    public Label gameWinLabel;
    public Label scoreLabel;
    private Label highestScoreLabel;
    private boolean gameOverVis = false;
    private boolean gameWinVis = false;

    private final Game game;
    private int bestScore;
    private final int[][] turnArray;
    private PropManager props;
    private PropManager.Inventory inventory;

    public GameView(Game game) {
        this.game = game;
        turnArray = new int[game.getWidth()][game.getHeight()];
    }

    public void makeScene(Scene scene, Snake snake, Coin coin) {
        if (!scene.getStylesheets().contains(GameWindow.STYLESHEET)) {
            scene.getStylesheets().add(GameWindow.STYLESHEET);
        }
        gridCanvas = new Canvas(game.getWidth() * game.getMultiplier(), game.getHeight() * game.getMultiplier());
        gc = gridCanvas.getGraphicsContext2D();
        drawGrid(coin, snake, gc);

        gameOverLabel = GameWindow.resultLabel("GAME OVER");
        gameOverLabel.setId("gameOverLabel");
        gameWinLabel = GameWindow.resultLabel("YOU WIN!");
        gameWinLabel.setId("gameWinLabel");

        scoreLabel = new Label();
        scoreLabel.setId("scoreLabel");
        scoreLabel.setTextAlignment(TextAlignment.CENTER);
        if (game.getLevel() == Level.CLASSIC) {
            highestScoreLabel = new Label();
            highestScoreLabel.getStyleClass().add("highest-score");
        }
        updateScoreLabel();
    }

    VBox createLayout() {
        VBox header = new VBox(4, scoreLabel);
        if (highestScoreLabel != null) {
            header.getChildren().add(highestScoreLabel);
        }
        header.setAlignment(Pos.CENTER);
        return GameWindow.createLayout(header, gridCanvas);
    }

    public void drawGrid(Coin coin, Snake snake, Obstacle obstacle, GraphicsContext gc) {
        drawGrid(coin, snake, gc);

        double cellSize = game.getMultiplier();
        gc.setFill(obstacle.getColor());
        for (Point point : obstacle.getObstacles()) {
            gc.fillRect(point.x * cellSize, point.y * cellSize, cellSize, cellSize);
        }
        drawProps(gc, props, cellSize, 2);
    }

    void setPropManager(PropManager props, PropManager.Inventory inventory) {
        this.props = props;
        this.inventory = inventory;
    }

    // share the prop sprites and flashing effect between both boards
    static void drawProps(GraphicsContext gc, PropManager props, double cellSize, double inset) {
        if (props == null) {
            return;
        }
        double imageSize = cellSize - 2 * inset;
        long now = props.gameTime();
        gc.save();
        gc.setImageSmoothing(false);
        for (PropManager.Drop drop : props.getActiveDrops(now)) {
            Image image = drop.type() == PropManager.Type.HAMMER ? HAMMER_IMAGE : HEART_IMAGE;
            gc.setGlobalAlpha(drop.opacity(now));
            gc.drawImage(image, drop.x() * cellSize + inset, drop.y() * cellSize + inset,
                    imageSize, imageSize);
        }
        gc.restore();
    }

    private void drawGrid(Coin coin, Snake snake, GraphicsContext gc) {
        gc.setFill(game.getColor());
        gc.fillRect(0, 0, gridCanvas.getWidth(), gridCanvas.getHeight());

        if (coin != null) {
            Point coinPosition = coin.getPos();
            double cellSize = game.getMultiplier();
            gc.drawImage(coin.getImage(), coinPosition.x * cellSize, coinPosition.y * cellSize,
                    cellSize - 3, cellSize - 3);
        }

        List<Point> body = snake.getBody();
        if (!body.isEmpty()) {
            drawBody(snake, body, 0);
            Point tail = body.getFirst();
            turnArray[tail.x][tail.y] = 0;
            for (int index = 1; index < body.size(); index++) {
                drawBody(snake, body, index);
            }
        }

        drawHead(snake);
    }

    private void drawHead(Snake snake) {
        snake.getImageViewHead().setRotate(snake.getSnakeDir());
        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);
        Image rotatedImage = snake.getImageViewHead().snapshot(params, null);
        Point head = snake.getHead();
        double cellSize = game.getMultiplier();
        gc.drawImage(rotatedImage, head.x * cellSize, head.y * cellSize, cellSize, cellSize);
    }

    private void drawBody(Snake snake, List<Point> body, int index) {
        Point point = body.get(index);
        Image rotatedImage;
        if (body.size() == 1) {
            snake.getImageViewTail().setRotate(snake.getSnakeDir());
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.TRANSPARENT);
            rotatedImage = snake.getImageViewTail().snapshot(params, null);
        } else if (index == 0) {
            int rotateTail = getRotateTail(point, body.get(1));
            snake.getImageViewTail().setRotate(rotateTail);
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.TRANSPARENT);
            rotatedImage = snake.getImageViewTail().snapshot(params, null);
        } else if (turnArray[point.x][point.y] != 0) {
            snake.getImageViewTurn().setRotate(90 * turnArray[point.x][point.y]);
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.TRANSPARENT);
            rotatedImage = snake.getImageViewTurn().snapshot(params, null);
        } else {
            snake.getImageViewBody().setRotate(snake.getBodyDir(index));
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.TRANSPARENT);
            rotatedImage = snake.getImageViewBody().snapshot(params, null);
        }

        double cellSize = game.getMultiplier();
        gc.drawImage(rotatedImage, point.x * cellSize, point.y * cellSize, cellSize, cellSize);
    }

    private int getRotateTail(Point tail, Point next) {
        int dx = next.x - tail.x;
        int dy = next.y - tail.y;

        // A gap larger than one cell can identify a move across the board edge.
        if (dx == 0) {
            if (dy == -1 || (dy > 1 && dy == game.getHeight() - 1)) {
                return 0;
            }
            if (dy == 1 || (dy < -1 && dy == 1 - game.getHeight())) {
                return 180;
            }
        } else if (dy == 0 && (dx == -1 || (dx > 1 && dx == game.getWidth() - 1))) {
            return 270;
        }
        return 90;
    }

    void resetTurns() {
        for (int[] column : turnArray) {
            Arrays.fill(column, 0);
        }
    }

    public void turnDir(Snake snake, KeyCode previousKey, KeyCode currentKey) {
        Point head = snake.getHead();

        if ((previousKey == KeyCode.LEFT && currentKey == KeyCode.UP)
                || (previousKey == KeyCode.DOWN && currentKey == KeyCode.RIGHT)) {
            turnArray[head.x][head.y] = 2;
        } else if ((previousKey == KeyCode.LEFT && currentKey == KeyCode.DOWN)
                || (previousKey == KeyCode.UP && currentKey == KeyCode.RIGHT)) {
            turnArray[head.x][head.y] = 3;
        } else if ((previousKey == KeyCode.RIGHT && currentKey == KeyCode.UP)
                || (previousKey == KeyCode.DOWN && currentKey == KeyCode.LEFT)) {
            turnArray[head.x][head.y] = 1;
        } else if ((previousKey == KeyCode.UP && currentKey == KeyCode.LEFT)
                || (previousKey == KeyCode.RIGHT && currentKey == KeyCode.DOWN)) {
            turnArray[head.x][head.y] = 4;
        } else {
            turnArray[head.x][head.y] = 0;
        }
    }

    public void gameOver(Snake snake) {
        if (snake.getDead() && !gameOverVis) {
            gameOverVis = true;
            gameOverLabel.setVisible(true);
        } else if (!snake.getDead() && gameOverVis) {
            gameOverLabel.setVisible(false);
            gameOverVis = false;
        }
    }

    public void gameWin(boolean win) {
        if (win && !gameWinVis) {
            gameWinVis = true;
            gameWinLabel.setVisible(true);
        } else if (!win && gameWinVis) {
            gameWinVis = false;
            gameWinLabel.setVisible(false);
        }
    }

    void setBestScore(int bestScore) {
        this.bestScore = bestScore;
    }

    public void updateScoreLabel() {
        String text = "Score: " + game.getScorePoints();
        if (game.getLevel() != Level.CLASSIC) {
            text += "    Coins: " + game.getCoinsCollected() + "/" + game.getLevel().getCoinTarget();
        }
        if (props != null) {
            long hammerTime = inventory.hammer().secondsLeft(props.gameTime());
            int lives = inventory.extraLife().getLives();
            String hammerStatus = hammerTime > 0 ? "Hammer: " + hammerTime + "s" : "";
            String lifeStatus = lives > 0 ? "Extra lives: " + lives : "";
            if (!hammerStatus.isEmpty() || !lifeStatus.isEmpty()) {
                text += "\n" + (hammerStatus + "    " + lifeStatus).strip();
            }
        }
        scoreLabel.setText(text);
        if (highestScoreLabel != null) {
            highestScoreLabel.setText("Highest Score: " + Math.max(bestScore, game.getScorePoints()));
        }
    }

}
