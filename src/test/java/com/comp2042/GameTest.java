package com.comp2042;

import org.junit.jupiter.api.Test;

import javafx.application.Platform;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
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
    void emptyBoardWinRequiresSevenCoins() {
        Game game = new Game(3, 3, true, 'N');

        assertFirstWinAfter(game, 7);
    }

    @Test
    void boardWithFourObstaclesWinRequiresTenCoins() {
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

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void lastCoinShowsWinAndFinishesTheRound(boolean silverCoin) throws Exception {
        onFxThread(() -> {
            Game game = new Game(3, 1, silverCoin, 'N');
            Obstacle obstacles = new Obstacle(3, 1);
            Snake snake = new Snake(3, 1, false, obstacles);
            Coin coin = silverCoin ? new SilverCoin(3, 1, snake, obstacles)
                    : new Coin(3, 1, snake, obstacles);

            GameView view = new GameView(game);
            view.makeScene(new Scene(new Group(), 60, 20), snake, coin);
            GameController controller =
                    new GameController(snake, coin, game, view, obstacles, null);

            controller.advanceTurn();

            assertTrue(game.gameWin());
            assertTrue(view.gameWinLabel.isVisible());
            assertEquals("Score: 5", view.scoreLabel.getText());

            controller.advanceTurn();
            assertEquals(new Point(0, 0), snake.getHead());
            assertFalse(snake.getDead());
        });
    }

    @Test
    void numberedLevelsWinAfterCollectingEnoughCoins() throws Exception {
        onFxThread(() -> {
            assertLevelWinAfter(Level.LEVEL_1, 8);
            assertLevelWinAfter(Level.LEVEL_2, 12);
            assertLevelWinAfter(Level.LEVEL_3, 16);
        });
    }

    @Test
    void hammerBreaksWallsUntilExpiryAndHeartRevivesOnce() throws Exception {
        onFxThread(() -> {
            Obstacle obstacles = new Obstacle(5, 5);
            Snake snake = new Snake(5, 5, false, obstacles);
            Point start = snake.getHead();
            Point firstWall = new Point(1, 2);
            Point secondWall = new Point(0, 2);
            assertTrue(obstacles.addObstacle(firstWall));
            assertTrue(obstacles.addObstacle(secondWall));

            Hammer hammer = new Hammer();
            Heart heart = new Heart();
            long pickupTime = TimeUnit.SECONDS.toNanos(2);
            long expiryTime = pickupTime + TimeUnit.SECONDS.toNanos(8);
            hammer.collect(pickupTime);
            heart.collect();

            // move through one wall just before the hammer expires
            snake.move('L', cell -> hammer.breakObstacle(obstacles, cell, expiryTime - 1, false));
            assertFalse(snake.getDead());
            assertEquals(firstWall, snake.getHead());
            assertFalse(obstacles.contains(firstWall));

            // the next wall stays in place once the hammer has expired
            snake.move('L', cell -> hammer.breakObstacle(obstacles, cell, expiryTime, false));
            assertTrue(snake.getDead());
            assertTrue(obstacles.contains(secondWall));
            assertTrue(heart.revive(snake, 2));
            assertFalse(snake.getDead());
            assertEquals(start, snake.getHead());
            assertEquals(0, heart.getLives());

            // hit the remaining wall again after using the only heart
            snake.move('L');
            snake.ateCoin(null);
            snake.move('L');
            assertTrue(snake.getDead());
            assertFalse(heart.revive(snake, 2));
            assertTrue(snake.getDead());
        });
    }

    @Test
    void silverCoinDoesNotPlaceWallsInTheMiddleOfOneRowBoard() throws Exception {
        onFxThread(() -> {
            Game game = new Game(5, 1, true, 'N');
            Obstacle obstacles = new Obstacle(5, 1);
            Snake snake = new Snake(5, 1, false, obstacles);
            SilverCoin silver = new SilverCoin(new Point(0, 0));

            // move far enough left to leave an unoccupied cell in the middle
            snake.move('L');
            assertFalse(snake.ateCoin(silver));
            collectCoin(game, obstacles, snake, 'L', silver);

            // blocking the middle of a one-row board would cut off the far end
            assertFalse(obstacles.contains(new Point(3, 0)));
            assertTrue(obstacles.getObstacles().isEmpty());
            assertFalse(game.gameWin());
        });
    }

    @Test
    void silverObstaclesStillLeaveAWinningRouteOnThreeByThreeBoard() throws Exception {
        onFxThread(() -> {
            Game game = new Game(3, 3, true, 'N');
            Obstacle obstacles = new Obstacle(3, 3);
            Snake snake = new Snake(3, 3, false, obstacles);
            collectCoin(game, obstacles, snake, 'L', new SilverCoin(new Point(0, 1)));

            assertEquals(2, obstacles.getObstacleCount());
            int openRow = obstacles.contains(new Point(0, 0)) ? 2 : 0;
            int otherRow = 2 - openRow;
            char towardOpenRow = openRow == 0 ? 'U' : 'D';
            char towardOtherRow = openRow == 0 ? 'D' : 'U';

            // use the same winning route reflected across the two possible layouts
            collectCoin(game, obstacles, snake, towardOpenRow, new Coin(new Point(0, openRow)));
            Coin across = new Coin(new Point(1, otherRow));
            snake.move('R');
            assertFalse(snake.ateCoin(across));
            snake.move(towardOtherRow);
            assertFalse(snake.ateCoin(across));
            collectCoin(game, obstacles, snake, towardOtherRow, across);
            collectCoin(game, obstacles, snake, 'R', new Coin(new Point(2, otherRow)));

            assertFalse(game.gameWin());
            // let the normal coin generator pick the last free cell
            Coin lastCoin = new Coin(3, 3, snake, obstacles);
            assertEquals(new Point(2, 1), lastCoin.getPos());
            collectCoin(game, obstacles, snake, towardOpenRow, lastCoin);
            assertTrue(game.gameWin());
        });
    }

    @Test
    void repeatedDirectionDoesNotBlockTheNextTurn() throws Exception {
        onFxThread(() -> {
            Game game = new Game(5, 5, false, 'N');
            Obstacle obstacles = new Obstacle(5, 5);
            Snake snake = new Snake(5, 5, false, obstacles);
            Coin coin = new Coin(5, 5, snake, obstacles);
            GameView view = new GameView(game);
            view.makeScene(new Scene(new Group(), 100, 100), snake, coin);
            GameController controller =
                    new GameController(snake, coin, game, view, obstacles, null);

            controller.handle(keyPress(KeyCode.LEFT));
            controller.handle(keyPress(KeyCode.UP));
            controller.advanceTurn();
            controller.handle(keyPress(KeyCode.P));

            assertEquals(new Point(2, 1), snake.getHead());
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
                assertTrue(obstacles.addObstacle(landing));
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

    private static KeyEvent keyPress(KeyCode code) {
        return new KeyEvent(KeyEvent.KEY_PRESSED, "", "", code, false, false, false, false);
    }

    private static void collectCoin(Game game, Obstacle obstacles, Snake snake, char direction, Coin coin) {
        snake.move(direction);
        assertFalse(snake.getDead());
        assertTrue(snake.ateCoin(coin));
        coin.onCollected(snake, game, obstacles);
        game.incScore();
    }

    private static void assertLevelWinAfter(Level level, int expectedCoins) {
        Game game = new Game(20, 20, true, 'N', level);
        Obstacle obstacles = new Obstacle(20, 20);
        level.addObstacles(obstacles);
        Snake snake = new Snake(20, 20, false, obstacles);

        // follow a clear route left to the edge then down and right
        for (int collected = 0; collected < expectedCoins; collected++) {
            assertFalse(game.gameWin(), level + " ended after " + collected + " coins");
            Point head = snake.getHead();
            if (head.y == 11) {
                collectCoin(game, obstacles, snake, 'R', new Coin(new Point(head.x + 1, head.y)));
            } else if (head.x == 0) {
                collectCoin(game, obstacles, snake, 'D', new Coin(new Point(head.x, head.y + 1)));
            } else {
                collectCoin(game, obstacles, snake, 'L', new Coin(new Point(head.x - 1, head.y)));
            }
        }
        assertEquals(expectedCoins, game.getCoinsCollected());
        assertTrue(game.gameWin(), level + " should end after " + expectedCoins + " coins");
    }

    private static void assertFirstWinAfter(Game game, int expectedCoins) {
        for (int collected = 0; collected < expectedCoins; collected++) {   //check number of coins
            assertFalse(game.gameWin(), "end after " + collected + " coins");
            game.incScore();
        }
        assertTrue(game.gameWin(), "win after " + expectedCoins + " coins");
    }
}
