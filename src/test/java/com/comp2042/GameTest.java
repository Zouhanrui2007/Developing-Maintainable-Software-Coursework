package com.comp2042;

import org.junit.jupiter.api.Test;

import javafx.application.Platform;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.awt.Point;
import java.util.concurrent.FutureTask;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameTest {
    @Test
    void pointsAccumulateAcrossCoins() {
        Game game = new Game(3, 3, true, 'N');  //check points of coins

        game.addPoints(5);
        assertEquals(5, game.getScorePoints());

        game.addPoints(15);
        assertEquals(20, game.getScorePoints());
    }

    @Test
    void emptyBoardIsWonAfterEighteenCoins() {  //check how to win
        Game game = new Game(3, 3, true, 'N');

        assertFirstWinAfter(game, 7);
    }

    @Test
    void boardWithThreeObstaclesIsWonAfterFifteenCoins() {      //how to win with obstacle
        Game game = new Game(4, 4, true, 'N');
        game.decMaxScore(4);

        assertFirstWinAfter(game, 10);
    }

    @Test
    void restartingClearsPointsAndRestoresTheOriginalWinTarget() {      //check data reset
        Game game = new Game(4, 4, true, 'N');
        game.decMaxScore(4);
        game.addPoints(10);
        game.incScore();

        game.resetScore();

        assertEquals(0, game.getScorePoints());
        assertFirstWinAfter(game, 14);
    }

    @BeforeAll
    static void startJavaFx() {
        try {
            Platform.startup(() -> {});
        } catch (IllegalStateException alreadyStarted) {
            // Another test has already started JavaFX.
        }
    }

    private static void onFxThread(Runnable test) throws Exception {
        FutureTask<Void> task = new FutureTask<>(test, null);
        Platform.runLater(task);
        task.get(5, TimeUnit.SECONDS);
    }

    @Test
    void lastCoinShowsWinAndFinishesTheRound() throws Exception {
        onFxThread(() -> {
            Game game = new Game(3, 1, false, 'N');
            Obstacle obstacles = new Obstacle(3, 1);
            Snake snake = new Snake(3, 1, false, obstacles);
            Coin coin = new Coin(3, 1, snake, obstacles);

            GameView view = new GameView(game);
            view.makeScene(new Scene(new Group(), 60, 20), snake, coin);
            GameController controller =
                    new GameController(snake, coin, game, view, obstacles, null);

            KeyCode oldKey = GameController.key;
            try {
                GameController.key = KeyCode.LEFT;
                controller.advanceTurn();

                assertTrue(game.gameWon());
                assertTrue(view.gameWonLabel.isVisible());
                assertEquals("Score: 5", view.scoreLabel.getText());

                controller.advanceTurn();
                assertEquals(new Point(0, 0), snake.getHead());
                assertFalse(snake.getDead());
            } finally {
                GameController.key = oldKey;
            }
        });
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void blueCoinChecksTheLandingCell(boolean blocked) throws Exception {
        onFxThread(() -> {
            Game game = new Game(5, 2, true, 'N');
            Obstacle obstacles = new Obstacle(5, 2);
            Snake snake = new Snake(5, 2, false, obstacles);
            Point landing = new Point(2, 0);

            if (blocked) {
                obstacles.getObstacles().add(landing);
            }

            BlueCoin blue = new BlueCoin(5, 2, snake, obstacles);
            blue.onCollected(snake, game, obstacles);
            snake.move('D');

            if (blocked) {
                assertTrue(snake.getDead());
                assertEquals(new Point(2, 1), snake.getHead());
            } else {
                assertFalse(snake.getDead());
                assertEquals(landing, snake.getHead());
            }
        });
    }

    private static void assertFirstWinAfter(Game game, int expectedCoins) {
        for (int collected = 0; collected < expectedCoins; collected++) {   //check number of coins
            assertFalse(game.gameWon(), "end after " + collected + " coins");
            game.incScore();
        }
        assertTrue(game.gameWon(), "won after " + expectedCoins + " coins");
    }
}
