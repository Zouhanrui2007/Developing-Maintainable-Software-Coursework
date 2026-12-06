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
    private final String firstControls;
    private final String secondControls;
    private final Skin firstSkin = new Skin(loadSprite("snakehead.png"), loadSprite("snakebody.png"),
            loadSprite("snaketurnleft.png"), loadSprite("snaketail.png"));

    private final Skin secondSkin = new Skin(tint(firstSkin.head()), tint(firstSkin.body()),
            // recolor original sprites for the second player
            tint(firstSkin.corner()), tint(firstSkin.tail()));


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
        root = new StackPane(GameWindow.createLayout(header, board), result);
    }

    Scene createScene(Stage stage) {
        return new GameWindow(stage).createScene(root, board.getWidth(), board.getHeight());
    }

    StackPane getRoot() {   // provide the container where the controller adds the pause menu
        return root;
    }

    void setHighestScore(int score) {
        highestScore.setText("Highest Score: " + score);
    }

    void setResult(String text) {
        result.setText(text);
        result.setVisible(!text.isEmpty());
    }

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
        GameView.drawProps(graphics, props, CELL_SIZE, 2);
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
    private static String scoreText(String name, String controls, VersusMatch.Player player, long now) {
        String score = name + " " + player.getScore() + "  " + controls;
        long hammerTime = player.getHammerSeconds(now);
        int hearts = player.getHearts();
        String hammer = hammerTime > 0 ? "Hammer " + hammerTime + "s" : "";
        String heartCount = hearts > 0 ? "Heart x" + hearts : "";
        String effects = (hammer + "  " + heartCount).strip();
        return effects.isEmpty() ? score : score + "\n" + effects;
    }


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


    private void drawSprite(GraphicsContext graphics, Image image, VersusMatch.Cell cell, int angle) {
        // rotate one sprite around its cell center and restore the canvas settings
        graphics.save();
        graphics.translate((cell.x() + 0.5) * CELL_SIZE, (cell.y() + 0.5) * CELL_SIZE);
        graphics.rotate(angle);
        graphics.drawImage(image, -CELL_SIZE / 2.0, -CELL_SIZE / 2.0, CELL_SIZE, CELL_SIZE);
        graphics.restore();
    }


    private static Image loadSprite(String filename) {
        // load a sprite from the existing game resources
        return new Image("resources/views/res/" + filename);
    }


    private static Image tint(Image original) { // make a tinted copy without changing the original sprite
        ImageView image = new ImageView(original);
        image.setEffect(new ColorAdjust(0.9, 0, 0, 0));
        SnapshotParameters settings = new SnapshotParameters();
        settings.setFill(Color.TRANSPARENT);
        return image.snapshot(settings, null);
    }

    private record Skin(Image head, Image body, Image corner, Image tail) {
        // keep four sprites for one player together
    }
}
