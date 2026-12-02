package com.comp2042;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.media.Media;
import javafx.scene.media.MediaException;
import javafx.scene.media.MediaPlayer;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;
import java.net.URI;
import java.util.Random;

public class GameController {
    private Snake snake;
    private Coin coin;
    private final GameView gameView;
    private final Game game;
    private final Stage stage;
    private final MediaPlayer coinPlayer;
    private final Obstacle obstacle;

    private PauseMenuController pauseMenu;

    private KeyCode key = KeyCode.LEFT;
    private boolean keyPressed = false;

    public GameController(Snake snake, Coin coin, Game game, GameView gameView, Obstacle obstacle, Stage stage) {
        this.snake = snake;
        this.coin = coin;
        this.gameView = gameView;
        this.game = game;
        this.stage = stage;

        this.obstacle = obstacle;
        coinPlayer = stage == null ? null : loadCoinPlayer();
        if (stage != null) {
            stage.setOnHidden(event -> {
                animation.stop();
                if (coinPlayer != null) {
                    coinPlayer.dispose();
                }
            });
            stage.fullScreenProperty().addListener((observable, wasFullscreen, fullscreen) ->
                    gameView.updateFullscreenLayout(fullscreen, this.obstacle, this.snake, this.coin));
        }
        animation.setCycleCount(Animation.INDEFINITE);
        animation.setRate(game.getSpeed());
    }

    private static MediaPlayer loadCoinPlayer() {
        String coinSoundPath = "/resources/views/res/coinSound.wav";
        var soundUrl = GameController.class.getResource(coinSoundPath);
        if (soundUrl == null) {
            return null;
        }
        try {
            URI source = URI.create(soundUrl.toExternalForm());
            boolean available = !"file".equals(source.getScheme()) || new File(source).isFile();
            return available ? new MediaPlayer(new Media(source.toString())) : null;
        } catch (MediaException exception) {
            System.getLogger(GameController.class.getName()).log(
                    System.Logger.Level.WARNING, "Could not load the coin sound", exception);
            return null;
        }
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
            animation.stop();
        } else if (snake.ateCoin(coin)) {
            powerCoin();
            game.incScore();
            if (coinPlayer != null && coinPlayer.getError() == null) {
                coinPlayer.seek(Duration.ZERO);
                coinPlayer.play();
            }
            if (game.gameWon()) {
                animation.stop();    //stop future turns and let turn display the final score
            } else {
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

    public void handle(KeyEvent event) {
        KeyCode code = event.getCode();     // avoid gameplay shortcuts when pause menu is opened
        if (pauseMenu != null && pauseMenu.isVisible() && code != KeyCode.ESCAPE) {
            return;
        }

        if (code.isArrowKey()) {
            if (snake.getDead() || game.gameWon()) {
                return;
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
        }
    }

    private void returnToMainMenu() {
        Main.getViewManager().getPrimaryStage().show();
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
        animation.stop();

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

    private void powerCoin() {
        animation.setRate(game.getSpeed() + coin.getSpeedBonus());
        snake.ignoreBorders(false);
        coin.onCollected(snake, game, obstacle);
        game.addPoints(coin.getPoints());
    }

    private void newCoin() {
        if (game.isPowerUp()) {
            Random rnd = new Random();
            int ran = rnd.nextInt(12);
            if (ran == 1) {
                coin = new GoldCoin(game.getWidth(), game.getHeight(), snake, obstacle);
            } else if (ran == 2) {      //2 ran==1? the rainbow coin will not appear
                coin = new RainbowCoin(game.getWidth(), game.getHeight(), snake, obstacle);
            } else if (ran == 3) {
                coin = new BlueCoin(game.getWidth(), game.getHeight(), snake, obstacle);
            } else if (ran == 4 && game.getLevel() == Level.CLASSIC && obstacle.getObstacles().isEmpty()) {
                //I do not want it appear in level because it may lead to the change of obstacle
                coin = new SilverCoin(game.getWidth(), game.getHeight(), snake, obstacle);
            } else {
                coin = new Coin(game.getWidth(), game.getHeight(), snake, obstacle);
            }
        } else {
            coin = new Coin(game.getWidth(), game.getHeight(), snake, obstacle);
        }
    }
}
