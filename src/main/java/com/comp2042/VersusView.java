package com.comp2042;

import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.SnapshotParameters;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Label;
import javafx.scene.effect.ColorAdjust;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.TextAlignment;
import javafx.stage.Stage;

import java.awt.Point;
import java.util.List;

/**
 * Renders the versus board: snakes, coins, scores, clock and result.
 */
final class VersusView {
    private static final int CELL_SIZE = 20;
    private static final Color BOARD_COLOR = Color.web("#feffe4");

    private final Canvas board;
    private final StackPane root;
    private final Label firstScore = new Label();
    private final Label secondScore = new Label();
    private final Label clock = new Label();
    private final Label highestScore = new Label();
    private final Label result = GameWindow.resultLabel("");
    private final Label startHint = GameWindow.resultLabel("Space to start");
    private final String firstControls;
    private final String secondControls;
    private final Skin firstSkin = new Skin(loadSprite("snakehead.png"), loadSprite("snakebody.png"),
            loadSprite("snaketurnleft.png"), loadSprite("snaketail.png"));

    private final Skin secondSkin = new Skin(tint(firstSkin.head()), tint(firstSkin.body()),
            // recolor original sprites for the second player
            tint(firstSkin.corner()), tint(firstSkin.tail()));


    /**
     * Creates the versus board and score labels.
     *
     * @param boardSize       the board width and height in cells
     * @param swappedControls whether player one uses the arrow keys
     * @param robotOpponent   whether the second player is the robot
     */
    VersusView(int boardSize, boolean swappedControls, boolean robotOpponent) {
        // build the board and score labels and clock
        firstControls = swappedControls ? "Arrows" : "WASD";
        // show robot instead of keyboard controls when the computer plays second
        secondControls = robotOpponent ? "Robot" : (swappedControls ? "WASD" : "Arrows");

        double boardPixels = boardSize * CELL_SIZE;
        board = new Canvas(boardPixels, boardPixels);
        board.setAccessibleText("Two-player snake board");

        firstScore.setTextFill(Color.DARKGREEN);
        secondScore.setTextFill(Color.web("#4e257c"));
        firstScore.getStyleClass().add("versus-score");
        secondScore.getStyleClass().add("versus-score");
        secondScore.setTextAlignment(TextAlignment.RIGHT);
        clock.getStyleClass().add("versus-clock");
        highestScore.getStyleClass().add("highest-score");

        BorderPane scores = new BorderPane(clock, null, secondScore, null, firstScore);
        scores.setMaxWidth(boardPixels);
        BorderPane.setAlignment(clock, Pos.CENTER);
        BorderPane.setAlignment(firstScore, Pos.CENTER_LEFT);
        BorderPane.setAlignment(secondScore, Pos.CENTER_RIGHT);

        VBox header = new VBox(4, scores, highestScore);
        header.setAlignment(Pos.CENTER);
        startHint.setId("versusStartHint");
        startHint.setStyle("-fx-font-size: 28;");
        root = new StackPane(GameWindow.createLayout(header, board), result, startHint);
    }

    /**
     * Creates the scene for the given stage.
     *
     * @param stage the match window
     * @return the scene
     */
    Scene createScene(Stage stage) {
        return new GameWindow(stage).createScene(root, board.getWidth(), board.getHeight());
    }

    /**
     * Returns the root container that also holds the pause menu.
     *
     * @return the root
     */
    StackPane getRoot() {   // provide the container where the controller adds the pause menu
        return root;
    }

    /**
     * Updates the highest score label.
     *
     * @param score the highest score
     */
    void setHighestScore(int score) {
        highestScore.setText("Highest Score: " + score);
    }

    /**
     * Shows or hides the match result.
     *
     * @param text the result text, empty to hide
     */
    void setResult(String text) {
        result.setText(text);
        result.setVisible(!text.isEmpty());
    }

    /**
     * Shows or hides the space key prompt before the match.
     *
     * @param visible whether the prompt should be visible
     */
    void showStartHint(boolean visible) {
        startHint.setVisible(visible);
    }

    /**
     * Draws the full match state and refreshes the labels.
     *
     * @param match the match state
     */
    void draw(VersusMatch match) {  // draw both snakes and coins and refresh the scores and time
        GraphicsContext graphics = board.getGraphicsContext2D();
        graphics.setFill(BOARD_COLOR);
        graphics.fillRect(0, 0, board.getWidth(), board.getHeight());
        // draw the obstacles before the coins and snakes
        graphics.setFill(Color.BLACK);
        for (Point obstacle : match.getObstacles()) {
            graphics.fillRect(obstacle.x * CELL_SIZE, obstacle.y * CELL_SIZE, CELL_SIZE, CELL_SIZE);
        }
        graphics.setImageSmoothing(true);
        for (var entry : match.getCoins().entrySet()) {
            VersusMatch.Cell cell = entry.getKey();
            // draw the existing sprite for this coin type
            Image image = entry.getValue().getImage();
            graphics.drawImage(image, cell.x() * CELL_SIZE + 2, cell.y() * CELL_SIZE + 2,
                    CELL_SIZE - 4, CELL_SIZE - 4);
        }

        PropManager props = match.getProps();
        GameView.drawProps(graphics, props, CELL_SIZE);
        graphics.setImageSmoothing(false);
        VersusMatch.Player first = match.getFirst();
        VersusMatch.Player second = match.getSecond();
        drawSnake(graphics, first, firstSkin);
        drawSnake(graphics, second, secondSkin);

        long now = props.gameTime();
        firstScore.setText(scoreText("P1", firstControls, first, now));
        secondScore.setText(scoreText("P2", secondControls, second, now));
        int seconds = match.getSecondsLeft();
        clock.setText("%d:%02d".formatted(seconds / 60, seconds % 60));
    }

    // show the hammer time and saved hearts under each player's score
    /**
     * Builds the score text for one player.
     *
     * @param name     the player label
     * @param controls the controls label
     * @param player   the player
     * @param now      the current game time in nanoseconds
     * @return the score text
     */
    private static String scoreText(String name, String controls, VersusMatch.Player player, long now) {
        String score = name + " " + player.getScore() + "  " + controls;
        long hammerTime = player.getHammerSeconds(now);
        int hearts = player.getHearts();
        String hammer = hammerTime > 0 ? "Hammer " + hammerTime + "s" : "";
        String heartCount = hearts > 0 ? "Heart x" + hearts : "";
        String effects = (hammer + "  " + heartCount).strip();
        return effects.isEmpty() ? score : score + "\n" + effects;
    }


    /**
     * Draws one snake from tail to head.
     *
     * @param graphics the graphics context
     * @param player   the player
     * @param skin     the player's sprites
     */
    private void drawSnake(GraphicsContext graphics, VersusMatch.Player player, Skin skin) {
        // draw one snake from tail to head during  respawn flash
        List<VersusMatch.Cell> cells = player.getBody();
        if (cells.isEmpty()) {
            return;
        }

        graphics.setGlobalAlpha(player.isFlashing() ? 0.35 : 1);
        if (cells.size() > 1) {
            drawSprite(graphics, skin.tail(), cells.getFirst(), direction(cells.getFirst(), cells.get(1)));
            for (int index = 1; index < cells.size() - 1; index++) {
                VersusMatch.Cell cell = cells.get(index);
                drawBody(graphics, skin, cell, cells.get(index - 1), cells.get(index + 1));
            }
        }

        VersusMatch.Cell head = cells.getLast();
        int angle = cells.size() > 1 ? direction(cells.get(cells.size() - 2), head) : 0;
        drawSprite(graphics, skin.head(), head, angle);
        graphics.setGlobalAlpha(1);
    }

        // choose a straight or corner sprite using the cells on either side
    /**
     * Draws a straight or corner body segment.
     *
     * @param graphics the graphics context
     * @param skin     the player's sprites
     * @param cell     the cell to draw
     * @param previous the cell toward the tail
     * @param next     the cell toward the head
     */
    private void drawBody(GraphicsContext graphics, Skin skin, VersusMatch.Cell cell,
                          VersusMatch.Cell previous, VersusMatch.Cell next) {
        int towardTail = direction(cell, previous);
        int towardHead = direction(cell, next);
        if (Math.abs(towardTail - towardHead) == 180) {
            drawSprite(graphics, skin.body(), cell, towardTail % 180);
        } else {
             // rotate the original corner from its south and west connections
            int clockwiseEnd = Math.floorMod(towardTail - towardHead, 360) == 90 ? towardTail : towardHead;
            drawSprite(graphics, skin.corner(), cell, clockwiseEnd - 270);
        }
    }


    /**
     * Returns the rotation angle between two cells.
     *
     * @param from the starting cell
     * @param to   the ending cell
     * @return the angle in degrees
     */
    private int direction(VersusMatch.Cell from, VersusMatch.Cell to) {
        // convert the direction between two cells into a rotation
        int dx = to.x() - from.x();
        // a jump across the board edge points in the opposite direction
        if (dx != 0) {
            return dx == 1 || dx < -1 ? 90 : 270;
        }
        int dy = to.y() - from.y();
        return dy == 1 || dy < -1 ? 180 : 0;
    }


    /**
     * Draws a rotated sprite centred on a cell.
     *
     * @param graphics the graphics context
     * @param image    the sprite
     * @param cell     the cell
     * @param angle    the rotation in degrees
     */
    private void drawSprite(GraphicsContext graphics, Image image, VersusMatch.Cell cell, int angle) {
        // rotate one sprite around its cell center and restore the canvas settings
        graphics.save();
        graphics.translate((cell.x() + 0.5) * CELL_SIZE, (cell.y() + 0.5) * CELL_SIZE);
        graphics.rotate(angle);
        graphics.drawImage(image, -CELL_SIZE / 2.0, -CELL_SIZE / 2.0, CELL_SIZE, CELL_SIZE);
        graphics.restore();
    }


    /**
     * Loads a sprite from the game resources.
     *
     * @param filename the sprite file name
     * @return the sprite image
     */
    private static Image loadSprite(String filename) {
        // load a sprite from the existing game resources
        return new Image("resources/views/res/" + filename);
    }


    /**
     * Returns a tinted copy of a sprite for the second player.
     *
     * @param original the sprite to tint
     * @return the tinted sprite
     */
    private static Image tint(Image original) { // make a tinted copy without changing the original sprite
        ImageView image = new ImageView(original);
        image.setEffect(new ColorAdjust(0.9, 0, 0, 0));
        SnapshotParameters settings = new SnapshotParameters();
        settings.setFill(Color.TRANSPARENT);
        return image.snapshot(settings, null);
    }

    /**
     * The four sprites used to draw one player.
     *
     * @param head   the head sprite
     * @param body   the body sprite
     * @param corner the corner sprite
     * @param tail   the tail sprite
     */
    private record Skin(Image head, Image body, Image corner, Image tail) {
        // keep four sprites for one player together
    }
}
