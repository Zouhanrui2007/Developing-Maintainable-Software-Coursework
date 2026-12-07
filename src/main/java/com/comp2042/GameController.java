package com.comp2042;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import javafx.util.Duration;

import java.awt.Point;
import java.util.Random;

/**
 * Coordinates the single-player game loop: snake movement, coin collection,
 * props, pause handling and scoring.
 */
public class GameController {
    private Snake snake;
    private Coin coin;
    private final GameView gameView;
    private final Game game;
    private final Stage stage;
    private final GameAudio audio;
    private final HighestScores highestScores;
    private final Obstacle obstacle;
    private final Random random = new Random();
    private final PropManager props;
    private final PropManager.Inventory inventory = new PropManager.Inventory();

    private PauseMenuController pauseMenu;

    private KeyCode key = KeyCode.LEFT;
    private boolean keyPressed = false;

    /**
     * Creates a controller without audio or high-score support.
     *
     * @param snake     the snake
     * @param coin      the current coin
     * @param game      the game state
     * @param gameView  the view to draw
     * @param obstacle  the board obstacles
     * @param stage     the game window
     */
    public GameController(Snake snake, Coin coin, Game game, GameView gameView, Obstacle obstacle, Stage stage) {
        this(snake, coin, game, gameView, obstacle, stage, null, null);
    }

    /**
     * Creates a controller with audio and high-score support.
     *
     * @param snake         the snake
     * @param coin          the current coin
     * @param game          the game state
     * @param gameView      the view to draw
     * @param obstacle      the board obstacles
     * @param stage         the game window
     * @param audio         the audio player, may be null
     * @param highestScores the high-score store, may be null
     */
    GameController(Snake snake, Coin coin, Game game, GameView gameView, Obstacle obstacle, Stage stage,
                   GameAudio audio, HighestScores highestScores) {
        this.snake = snake;
        this.coin = coin;
        this.gameView = gameView;
        this.game = game;
        this.stage = stage;
        this.obstacle = obstacle;
        this.audio = audio;
        this.highestScores = game.getLevel() == Level.CLASSIC ? highestScores : null;
        if (this.highestScores != null) {
            gameView.setBestScore(this.highestScores.get(Level.CLASSIC.name()));
        }
        props = game.isPowerUp() ? new PropManager(random, System::nanoTime) : null;
        gameView.setPropManager(props, inventory);
        if (stage != null) {
            stage.addEventHandler(WindowEvent.WINDOW_HIDDEN, _ -> stopRound());
        }
        animation.setCycleCount(Animation.INDEFINITE);
        animation.setRate(game.getSpeed());
    }

    @SuppressWarnings("this-escape") // the handler is stored privately and only runs after construction
    private final Timeline animation = new Timeline(
            new KeyFrame(Duration.seconds(1), _ -> advanceTurn()));

    /**
     * Attaches the pause menu and wires up its actions.
     *
     * @param pauseMenu the pause menu controller
     */
    void setPauseMenu(PauseMenuController pauseMenu) {
        this.pauseMenu = pauseMenu;
        pauseMenu.setActions(this::resumeGame, this::returnToMainMenu);
    }

    /**
     * Advances the game by one tick: move, collect, win or lose.
     */
    void advanceTurn() {
        if (snake.getDead() || roundWin()) {
            return;
        }


        //I want change move method to wasd
        if (key.equals(KeyCode.LEFT)) {
            snake.move('L', this::breakObstacle);
        } else if (key.equals(KeyCode.RIGHT)) {
            snake.move('R', this::breakObstacle);
        } else if (key.equals(KeyCode.UP)) {
            snake.move('U', this::breakObstacle);
        } else if (key.equals(KeyCode.DOWN)) {
            snake.move('D', this::breakObstacle);
        }

        if (props != null && !snake.getDead()) {
            props.collectAt(snake.getHead(), inventory);
        }
        if (snake.getDead()) {
            if (!reviveWithHeart()) {
                finishRound(false);
            }
        } else {
            boolean collected = snake.ateCoin(coin);
            if (collected) {
                powerCoin();
                game.incScore();
                coin = null;
            }
            if (roundWin()) {
                finishRound(true);
            } else {
                if (collected && audio != null) {
                    audio.playCoin();
                }
                // stop spawning coins at the target while the classic snake regrows
                if (coin == null && !game.gameWin()) {
                    newCoin();
                }
                if (collected && props != null) {
                    props.spawnAfterCoin(game, snake, coin, obstacle);
                }
            }
        }

        keyPressed = false;

        if (!snake.getDead() || snake.hitSelf() || props != null) {
            gameView.drawGrid(coin, snake, obstacle, gameView.gc);
        }

        gameView.gameWin(roundWin());
        gameView.gameOver(snake);
        gameView.updateScoreLabel();
    }

    /**
     * Returns whether the current round has been won.
     *
     * @return true when the round is won
     */
    private boolean roundWin() {
        // wait for the snake to fill the board if it is still regrowing after a revive
        return !snake.getDead() && game.gameWin()
                && (game.getLevel() != Level.CLASSIC || snake.getLength() == snake.getTargetLength());
    }

    /**
     * Uses the hammer to break the obstacle at the given cell.
     *
     * @param position the cell to break
     * @return true when an obstacle was broken
     */
    private boolean breakObstacle(Point position) {
        if (props == null) {
            return false;
        }
        boolean classic = game.getLevel() == Level.CLASSIC;
        int before = obstacle.getObstacleCount();
        if (!inventory.hammer().breakObstacle(obstacle, position, props.gameTime(),
                classic && obstacle.needsBalancedCells(game.isNoBorder()))) {
            return false;
        }
        if (classic) {
            // add the reopened cells back to the classic coin target
            game.decMaxScore(obstacle.getObstacleCount() - before);
        }
        return true;
    }

    /**
     * Revives the snake using a saved heart.
     *
     * @return true when the snake was revived
     */
    private boolean reviveWithHeart() {
        int length = game.getLevel() == Level.CLASSIC ? snake.getTargetLength() : 2;
        if (props == null || !inventory.extraLife().revive(snake, length)) {
            return false;
        }
        // reset the controls for the revived snake and keep the current score
        key = KeyCode.LEFT;
        animation.setRate(game.getSpeed());
        gameView.resetTurns();
        if (coin != null && snake.occupies(coin.getPos())) {
            newCoin();
        }
        return true;
    }

    /**
     * Stops the round and records the result.
     *
     * @param win whether the round was won
     */
    private void finishRound(boolean win) {
        animation.stop();
        saveHighestScore();
        resetProps();
        if (audio != null) {
            audio.finishRound(win);
        }
    }

    /**
     * Handles a key press: direction changes, pause and restart.
     *
     * @param event the key event
     */
    public void handle(KeyEvent event) {
        KeyCode code = event.getCode();     // avoid gameplay shortcuts when pause menu is opened
        if (pauseMenu != null && pauseMenu.isVisible()) {
            return;
        }

        if (code.isArrowKey()) {
            if (snake.getDead() || roundWin()) {
                return;
            }
            // start the music on the first arrow press of each round
            if (audio != null && animation.getStatus() == Animation.Status.STOPPED) {
                audio.playGameplay();
            }
            if (props != null) {
                props.resume();
            }
            animation.play();
        }

        if (!keyPressed && code != key && valKey(code)) {
            KeyCode previousKey = key;
            key = code;
            keyPressed = true;
            gameView.turnDir(snake, previousKey, key);
        }

        if (code == KeyCode.P && !snake.getDead() && !roundWin()) {
            if (audio != null && animation.getStatus() == Animation.Status.RUNNING) {
                audio.pauseGameplay();
            }
            animation.pause();
            if (props != null) {
                props.pause();
            }
            if (pauseMenu != null) {
                pauseMenu.show();
            }
            event.consume();
        }

        if (code == KeyCode.TAB) {
            reset();
            event.consume();
        }
    }

    /**
     * Resumes a paused round.
     */
    private void resumeGame() {     // resume only a paused timer so unstarted round stay
        if (animation.getStatus() == Animation.Status.PAUSED) {
            if (props != null) {
                props.resume();
            }
            animation.play();
            if (audio != null) {
                audio.resumeGameplay();
            }
        }
    }

    /**
     * Closes the game window to return to the main menu.
     */
    private void returnToMainMenu() {
        stage.close();
    }

    /**
     * Returns whether the given key is a valid, non-reversing direction.
     *
     * @param key the candidate direction key
     * @return true when the key is valid
     */
    private boolean valKey(KeyCode key) {
        if (!key.isArrowKey()) {
            return false;
        }
        else {
            if (key.equals(KeyCode.LEFT)) if (!this.key.equals(KeyCode.RIGHT)) return true;
            if (key.equals(KeyCode.RIGHT)) if (!this.key.equals(KeyCode.LEFT)) return true;
            if (key.equals(KeyCode.DOWN)) if (!this.key.equals(KeyCode.UP)) return true;  //snake cannot go down when it is up
            if (key.equals(KeyCode.UP)) return !this.key.equals(KeyCode.DOWN);
        }
        return false;
    }

    /**
     * Resets the round with a fresh snake, coin and score.
     */
    private void reset() {

        animation.jumpTo(Duration.ZERO);
        stopRound();

        obstacle.reset();       // put the obstacle in levels back before choosing a new coin position
        game.getLevel().addObstacles(obstacle);
        snake = new Snake(game.getWidth(), game.getHeight(), game.isNoBorder(), obstacle);
        coin = new Coin(game.getWidth(), game.getHeight(), snake, obstacle);

        animation.setRate(game.getSpeed());
        key = KeyCode.LEFT;
        keyPressed = false;
        game.resetScore();
        gameView.resetTurns();

        gameView.gameWin(roundWin());
        gameView.gameOver(snake);
        gameView.updateScoreLabel();

        gameView.drawGrid(coin, snake, obstacle, gameView.gc);
    }

    /**
     * Stops the round timer and saves the score.
     */
    private void stopRound() {
        animation.stop();
        saveHighestScore();
        resetProps();
        if (audio != null) {
            audio.stopRound();
        }
    }

    /**
     * Records the current score as the highest score.
     */
    private void saveHighestScore() {
        if (highestScores != null) {
            gameView.setBestScore(highestScores.record(Level.CLASSIC.name(), game.getScorePoints()));
        }
    }

    /**
     * Clears the props on the board and in the inventory.
     */
    private void resetProps() {
        if (props != null) {
            // clear both the props on the board and the ones the player picked up
            props.reset();
            inventory.reset();
        }
    }

    /**
     * Applies the collected coin's effect and awards its points.
     */
    private void powerCoin() {
        animation.setRate(game.getSpeed() + coin.getSpeedBonus());
        snake.ignoreBorders(false);
        coin.onCollected(snake, game, obstacle, props == null ? _ -> false : props::hasDropAt);
        game.addPoints(coin.getPoints());
    }

    /**
     * Spawns a new coin on a free cell.
     */
    private void newCoin() {
        //I do not want it appear in level because it may lead to the change of obstacle
        boolean allowSilver = game.getLevel() == Level.CLASSIC && obstacle.getObstacleCount() == 0;
        Point position = props == null ? Coin.findFreePosition(game.getWidth(), game.getHeight(), snake, obstacle)
                : props.findCoinPosition(game, snake, obstacle);
        coin = Coin.spawnAt(position, random, game.isPowerUp(), allowSilver);
    }
}
