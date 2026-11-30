package com.comp2042;

import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.stage.Screen;
import javafx.stage.Stage;

import java.awt.*;
import java.util.Arrays;

public class GameView {

    public Canvas gridCanvas;
    public GraphicsContext gc;

    public Label gameOverLabel;
    public Label gameWonLabel;
    public Label scoreLabel;
    private boolean gameOverVis = false;
    private boolean gameWonVis = false;

    private final Game game;
    private double initX;
    private double initY;
    private double fullScale = 1;
    private boolean fullSize = false;
    private final int[][] turnArray;

    public GameView(Game game) {
        this.game = game;
        turnArray = new int[game.getWidth()][game.getHeight()];
    }

    public void makeScene(Scene scene, Snake snake, Coin coin) {
        gridCanvas = new Canvas(scene.getWidth(), scene.getHeight());
        initX = scene.getWidth();
        initY = scene.getHeight();
        gc = gridCanvas.getGraphicsContext2D();
        drawGrid(coin, snake, gc);

        gameOverLabel = new Label("GAME OVER");
        gameOverLabel.setId("gameOverLabel");
        String css = "resources/views/styling.css";
        gameOverLabel.getStylesheets().add(css);
        gameOverLabel.setVisible(false);

        gameWonLabel = new Label("YOU WON!");
        gameWonLabel.setId("gameWonLabel");
        gameWonLabel.getStylesheets().add(css);
        gameWonLabel.setVisible(false);

        scoreLabel = new Label("Score: " + game.getScorePoints());
        scoreLabel.setId("scoreLabel");
        scoreLabel.getStylesheets().add(css);
        scoreLabel.setFont(new Font("Arial", 20));
        scoreLabel.setVisible(true);
    }

    public void scaleToFullscreen(boolean fullScreen, Stage primaryStage, Obstacle obstacle, Snake snake, Coin coin) {
        primaryStage.setFullScreen(fullScreen);

        double xScaling = Screen.getPrimary().getVisualBounds().getHeight() / initY;
        double yScaling = Screen.getPrimary().getVisualBounds().getWidth() / initX;

        if (fullScreen && !fullSize) {
            fullScale = Math.min(xScaling, yScaling);
            gridCanvas.setWidth(gridCanvas.getWidth() * fullScale);
            gridCanvas.setHeight(gridCanvas.getHeight() * fullScale);
            fullSize = true;
        } else if (!fullScreen) {
            fullScale = 1;
            gridCanvas.setWidth(initX);
            gridCanvas.setHeight(initY);
            fullSize = false;
        }

        gameOverLabel.setFont(new Font("Arial", 25 * fullScale));
        gameWonLabel.setFont(new Font("Arial", 25 * fullScale));
        drawGrid(coin, snake, obstacle, gc);
    }

    public void drawGrid(Coin coin, Snake snake, Obstacle obstacle, GraphicsContext gc) {
        gc.setFill(game.getColor());
        gc.fillRect(0, 0, gridCanvas.getWidth(), gridCanvas.getHeight());

        gc.drawImage(coin.getImage(),
                (coin.getPos().x * game.getMultiplier()) * fullScale,
                (coin.getPos().y * game.getMultiplier()) * fullScale,
                game.getMultiplier() * fullScale - 3 * fullScale,
                game.getMultiplier() * fullScale - 3 * fullScale);

        int bodyIndex = 0;
        for (Point point : snake.getBody()) {
            drawBody(snake, point, bodyIndex);
            bodyIndex++;
        }

        drawHead(snake);

        gc.setFill(obstacle.getColor());
        for (Point point : obstacle.getObstacles()) {
            gc.fillRect(point.x * game.getMultiplier() * fullScale,
                    point.y * game.getMultiplier() * fullScale,
                    game.getMultiplier() * fullScale,
                    game.getMultiplier() * fullScale);
        }
    }

    private void drawGrid(Coin coin, Snake snake, GraphicsContext gc) {
        gc.setFill(game.getColor());
        gc.fillRect(0, 0, gridCanvas.getWidth(), gridCanvas.getHeight());

        gc.drawImage(coin.getImage(),
                (coin.getPos().x * game.getMultiplier()) * fullScale,
                (coin.getPos().y * game.getMultiplier()) * fullScale,
                game.getMultiplier() * fullScale - 3 * fullScale,
                game.getMultiplier() * fullScale - 3 * fullScale);

        int bodyIndex = 0;
        for (Point point : snake.getBody()) {
            drawBody(snake, point, bodyIndex);
            bodyIndex++;
        }

        drawHead(snake);
    }

    private void drawHead(Snake snake) {
        snake.getImageViewHead().setRotate(snake.getSnakeDir());
        SnapshotParameters params = new SnapshotParameters();
        params.setFill(Color.TRANSPARENT);
        Image rotatedImage = snake.getImageViewHead().snapshot(params, null);
        gc.drawImage(rotatedImage,
                (snake.getHead().x * game.getMultiplier()) * fullScale,
                (snake.getHead().y * game.getMultiplier()) * fullScale,
                game.getMultiplier() * fullScale,       //why two full scale?
                game.getMultiplier() * fullScale );
    }

    private void drawBody(Snake snake, Point point, int index) {
        Image rotatedImage;
        if (snake.getBody().size() <= 1) {
            snake.getImageViewTail().setRotate(snake.getSnakeDir());
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.TRANSPARENT);
            rotatedImage = snake.getImageViewTail().snapshot(params, null);
        } else if (index == 0) {
            int rotateTail = getRotateTail(snake);
            snake.getImageViewTail().setRotate(rotateTail);
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.TRANSPARENT);
            rotatedImage = snake.getImageViewTail().snapshot(params, null);
        } else if (index > 0 && (turnArray[(int) snake.getBody().get(index).getX()][(int) snake.getBody().get(index).getY()] != 0)) {
            snake.getImageViewTurn().setRotate(90 * turnArray[(int) snake.getBody().get(index).getX()][(int) snake.getBody().get(index).getY()]);
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.TRANSPARENT);
            rotatedImage = snake.getImageViewTurn().snapshot(params, null);
        } else {
            snake.getImageViewBody().setRotate(snake.getBodyDir(index));
            SnapshotParameters params = new SnapshotParameters();
            params.setFill(Color.TRANSPARENT);
            rotatedImage = snake.getImageViewBody().snapshot(params, null);
        }

        Point tail = snake.getBody().getFirst();
        turnArray[tail.x][tail.y] = 0;

        gc.drawImage(rotatedImage,
                (point.x * game.getMultiplier()) * fullScale,
                (point.y * game.getMultiplier()) * fullScale,
                game.getMultiplier() * fullScale,
                game.getMultiplier() * fullScale);      //delete 1 full scale
    }

    private int getRotateTail(Snake snake) {
        var body = snake.getBody();
        Point tail = body.getFirst();
        Point next = body.get(1);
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

    public void gameWon() {
        if (game.gameWon() && !gameWonVis) {
            gameWonVis = true;
            gameWonLabel.setVisible(true);
        } else if (!game.gameWon() && gameWonVis) {
            gameWonVis = false;
            gameWonLabel.setVisible(false);
        }
    }

    public void updateScoreLabel() {
        scoreLabel.setText("Score: " + game.getScorePoints());
    }

}
