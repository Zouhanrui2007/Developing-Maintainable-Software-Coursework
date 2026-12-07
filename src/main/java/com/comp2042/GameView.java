package com.comp2042;

import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.VBox;
import javafx.scene.text.TextAlignment;

import java.awt.*;
import java.util.Arrays;
import java.util.List;

/**
 * Renders the single-player board: background, coins, snake, obstacles, props
 * and the score labels.
 */
public class GameView {
    private static final Image HAMMER_IMAGE = new Image("resources/props/hammer.png");
    private static final Image HEART_IMAGE = new Image("resources/props/heart.png");
    private static final double PROP_INSET = 2;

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

    /**
     * Creates the view for the given game.
     *
     * @param game the game state
     */
    public GameView(Game game) {
        this.game = game;
        turnArray = new int[game.getWidth()][game.getHeight()];
    }

    /**
     * Builds the canvas and labels on the given scene.
     *
     * @param scene the scene to populate
     * @param snake the snake to draw
     * @param coin  the current coin
     */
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

    /**
     * Returns the layout containing the header and the board.
     *
     * @return the game layout
     */
    VBox createLayout() {
        VBox header = new VBox(4, scoreLabel);
        if (highestScoreLabel != null) {
            header.getChildren().add(highestScoreLabel);
        }
        header.setAlignment(Pos.CENTER);
        return GameWindow.createLayout(header, gridCanvas);
    }

    /**
     * Draws the board, obstacles and props.
     *
     * @param coin     the current coin
     * @param snake    the snake
     * @param obstacle the board obstacles
     * @param gc       the graphics context
     */
    public void drawGrid(Coin coin, Snake snake, Obstacle obstacle, GraphicsContext gc) {
        drawGrid(coin, snake, gc);

        double cellSize = game.getMultiplier();
        gc.setFill(obstacle.getColor());
        for (Point point : obstacle.getObstacles()) {
            gc.fillRect(point.x * cellSize, point.y * cellSize, cellSize, cellSize);
        }
        drawProps(gc, props, cellSize);
    }

    /**
     * Sets the prop manager and inventory used for drawing and the score label.
     *
     * @param props     the prop manager, may be null
     * @param inventory the player's inventory
     */
    void setPropManager(PropManager props, PropManager.Inventory inventory) {
        this.props = props;
        this.inventory = inventory;
    }

    // share the prop sprites and flashing effect between both boards
    /**
     * Draws the active props on the given graphics context.
     *
     * @param gc       the graphics context
     * @param props    the prop manager, may be null
     * @param cellSize the pixel size of one cell
     */
    static void drawProps(GraphicsContext gc, PropManager props, double cellSize) {
        if (props == null) {
            return;
        }
        double imageSize = cellSize - 2 * PROP_INSET;
        long now = props.gameTime();
        gc.save();
        gc.setImageSmoothing(false);
        for (PropManager.Drop drop : props.getActiveDrops(now)) {
            Image image = drop.type() == PropManager.Type.HAMMER ? HAMMER_IMAGE : HEART_IMAGE;
            gc.setGlobalAlpha(drop.opacity(now));
            gc.drawImage(image, drop.x() * cellSize + PROP_INSET, drop.y() * cellSize + PROP_INSET,
                    imageSize, imageSize);
        }
        gc.restore();
    }

    /**
     * Draws the background, coin and snake.
     *
     * @param coin  the current coin
     * @param snake the snake
     * @param gc    the graphics context
     */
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

    /**
     * Draws the rotated head sprite.
     *
     * @param snake the snake
     */
    private void drawHead(Snake snake) {
        drawSprite(snake.getImageViewHead().getImage(), snake.getHead(), snake.getSnakeDir());
    }

    /**
     * Draws one body segment.
     *
     * @param snake the snake
     * @param body  the body cells
     * @param index the segment index
     */
    private void drawBody(Snake snake, List<Point> body, int index) {
        Point point = body.get(index);
        if (body.size() == 1) {
            drawSprite(snake.getImageViewTail().getImage(), point, snake.getSnakeDir());
        } else if (index == 0) {
            drawSprite(snake.getImageViewTail().getImage(), point, getRotateTail(point, body.get(1)));
        } else if (turnArray[point.x][point.y] != 0) {
            drawSprite(snake.getImageViewTurn().getImage(), point, 90 * turnArray[point.x][point.y]);
        } else {
            drawSprite(snake.getImageViewBody().getImage(), point, snake.getBodyDir(index));
        }
    }

    /**
     * Draws a rotated snake sprite centred on its cell.
     *
     * @param image the sprite image
     * @param point the board cell
     * @param angle the rotation in degrees
     */
    private void drawSprite(Image image, Point point, int angle) {
        // rotate the canvas so each segment can reuse the original sprite
        double cellSize = game.getMultiplier();
        double halfCell = cellSize / 2;
        gc.save();
        gc.translate(point.x * cellSize + halfCell, point.y * cellSize + halfCell);
        gc.rotate(angle);
        gc.drawImage(image, -halfCell, -halfCell, cellSize, cellSize);
        gc.restore();
    }

    /**
     * Returns the rotation for the tail segment.
     *
     * @param tail the tail cell
     * @param next the cell after the tail
     * @return the rotation in degrees
     */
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

    /**
     * Clears all recorded turns.
     */
    void resetTurns() {
        for (int[] column : turnArray) {
            Arrays.fill(column, 0);
        }
    }

    /**
     * Records a turn at the snake's head for later corner rendering.
     *
     * @param snake      the snake
     * @param previousKey the previous direction key
     * @param currentKey the new direction key
     */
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

    /**
     * Shows or hides the game-over label.
     *
     * @param snake the snake
     */
    public void gameOver(Snake snake) {
        if (snake.getDead() && !gameOverVis) {
            gameOverVis = true;
            gameOverLabel.setVisible(true);
        } else if (!snake.getDead() && gameOverVis) {
            gameOverLabel.setVisible(false);
            gameOverVis = false;
        }
    }

    /**
     * Shows or hides the win label.
     *
     * @param win whether the round is won
     */
    public void gameWin(boolean win) {
        if (win && !gameWinVis) {
            gameWinVis = true;
            gameWinLabel.setVisible(true);
        } else if (!win && gameWinVis) {
            gameWinVis = false;
            gameWinLabel.setVisible(false);
        }
    }

    /**
     * Sets the best score shown in the header.
     *
     * @param bestScore the best score
     */
    void setBestScore(int bestScore) {
        this.bestScore = bestScore;
    }

    /**
     * Refreshes the score, coin and prop labels.
     */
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
