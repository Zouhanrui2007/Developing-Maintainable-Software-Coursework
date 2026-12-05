package com.comp2042;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;
import javafx.util.Duration;

import java.util.Random;

public class GameController {
    private Snake snake;
    private Coin coin;
    private final GameView gameView;
    private final Game game;
    private final Stage stage;
    private final GameAudio audio;
    private final Obstacle obstacle;

    private PauseMenuController pauseMenu;

    private KeyCode key = KeyCode.LEFT;
    private boolean keyPressed = false;

    public GameController(Snake snake, Coin coin, Game game, GameView gameView, Obstacle obstacle, Stage stage) {
        this(snake, coin, game, gameView, obstacle, stage, null);
    }

    GameController(Snake snake, Coin coin, Game game, GameView gameView, Obstacle obstacle, Stage stage,
                   GameAudio audio) {
        this.snake = snake;
        this.coin = coin;
        this.gameView = gameView;
        this.game = game;
        this.stage = stage;
        this.obstacle = obstacle;
        this.audio = audio;
        if (stage != null) {
            stage.addEventHandler(WindowEvent.WINDOW_HIDDEN, event -> stopRound());
            stage.fullScreenProperty().addListener((observable, wasFullscreen, fullscreen) ->
                    gameView.updateFullscreenLayout(fullscreen, this.obstacle, this.snake, this.coin));
        }
        animation.setCycleCount(Animation.INDEFINITE);
        animation.setRate(game.getSpeed());
    }

    private final Timeline animation = new Timeline(
            new KeyFrame(Duration.seconds(1), event -> advanceTurn()));

    void setPauseMenu(PauseMenuController pauseMenu) {
        this.pauseMenu = pauseMenu;
        pauseMenu.setActions(this::resumeGame, this::returnToMainMenu);
    }

    void advanceTurn() {
        if (snake.getDead() || game.gameWon()) {
            return;
        }


        //I want change move method to wasd
        if (key.equals(KeyCode.LEFT)) {
            snake.move('L');
        } else if (key.equals(KeyCode.RIGHT)) {
            snake.move('R');
        } else if (key.equals(KeyCode.UP)) {
            snake.move('U');
        } else if (key.equals(KeyCode.DOWN)) {
            snake.move('D');
        }

        if (snake.getDead()) {
            finishRound(false);
        } else if (snake.ateCoin(coin)) {
            powerCoin();
            game.incScore();
            if (game.gameWon()) {
                finishRound(true);
            } else {
                if (audio != null) {
                    audio.playCoin();
                }
                newCoin();
            }
        }

        keyPressed = false;

        if (!snake.getDead() || snake.hitSelf()) {
            gameView.drawGrid(coin, snake, obstacle, gameView.gc);
        }

        gameView.gameWon();
        gameView.gameOver(snake);
        gameView.updateScoreLabel();
    }

    private void finishRound(boolean won) {
        animation.stop();
        if (audio != null) {
            audio.finishRound(won);
        }
    }

    public void handle(KeyEvent event) {
        KeyCode code = event.getCode();     // avoid gameplay shortcuts when pause menu is opened
        if (pauseMenu != null && pauseMenu.isVisible() && code != KeyCode.ESCAPE) {
            return;
        }

        if (code.isArrowKey()) {
            if (snake.getDead() || game.gameWon()) {
                return;
            }
            // start the music on the first arrow press of each round
            if (audio != null && animation.getStatus() == Animation.Status.STOPPED) {
                audio.playGameplay();
            }
            animation.play();
        }

        if (!keyPressed && code != key && valKey(code)) {
            KeyCode previousKey = key;
            key = code;
            keyPressed = true;
            gameView.turnDir(snake, previousKey, key);
        }

        if (code == KeyCode.P && !snake.getDead() && !game.gameWon()) {
            if (audio != null && animation.getStatus() == Animation.Status.RUNNING) {
                audio.pauseGameplay();
            }
            animation.pause();
            if (pauseMenu != null) {
                pauseMenu.show();
            }
            event.consume();
        }

        if (code == KeyCode.TAB) {
            reset();
        }

        if (stage != null && (code == KeyCode.EQUALS || code == KeyCode.MINUS)) {
            stage.setFullScreen(code == KeyCode.EQUALS);
        }

        if (code == KeyCode.ESCAPE && stage != null) {
            returnToMainMenu();
            event.consume();
        }
    }

    private void resumeGame() {     // resume only a paused timer so unstarted round stay
        if (animation.getStatus() == Animation.Status.PAUSED) {
            animation.play();
            if (audio != null) {
                audio.resumeGameplay();
            }
        }
    }

    private void returnToMainMenu() {
        stage.close();
    }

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

        gameView.gameWon();
        gameView.gameOver(snake);
        gameView.updateScoreLabel();

        gameView.drawGrid(coin, snake, obstacle, gameView.gc);
    }

    private void stopRound() {
        animation.stop();
        if (audio != null) {
            audio.stopRound();
        }
    }

    private void powerCoin() {
        animation.setRate(game.getSpeed() + coin.getSpeedBonus());
        snake.ignoreBorders(false);
        coin.onCollected(snake, game, obstacle);
        game.addPoints(coin.getPoints());
    }

    private void newCoin() {
        //I do not want it appear in level because it may lead to the change of obstacle
        boolean allowSilver = game.getLevel() == Level.CLASSIC && obstacle.getObstacleCount() == 0;
        var position = Coin.findFreePosition(game.getWidth(), game.getHeight(), snake, obstacle);
        coin = Coin.spawnAt(position, new Random(), game.isPowerUp(), allowSilver);
    }
}
