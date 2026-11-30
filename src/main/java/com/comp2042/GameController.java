package com.comp2042;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.media.Media;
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

    private KeyCode key = KeyCode.LEFT;
    private boolean keyPressed = false;

    public GameController(Snake snake, Coin coin, Game game, GameView gameView, Obstacle obstacle, Stage stage) {
        this.snake = snake;
        this.coin = coin;
        this.gameView = gameView;
        this.game = game;
        this.stage = stage;

        this.obstacle = obstacle;
        String coinSoundPath = "/resources/views/res/coinSound.wav";
        var soundUrl = GameController.class.getResource(coinSoundPath);
        if (stage == null || soundUrl == null) {
            coinPlayer = null;
        } else {
            URI source = URI.create(soundUrl.toExternalForm());
            boolean available = !"file".equals(source.getScheme()) || new File(source).isFile();
            coinPlayer = available ? new MediaPlayer(new Media(source.toString())) : null;

            if (coinPlayer != null) {
                stage.setOnHidden(event -> {
                    animation.stop();
                    coinPlayer.dispose();
                });
            }
        }
        animation.setCycleCount(Animation.INDEFINITE);
        animation.setRate(game.getSpeed());
    }

    private final Timeline animation = new Timeline(
            new KeyFrame(Duration.seconds(1), event -> advanceTurn()));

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
            if (coinPlayer != null) {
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
        if (event.getCode().isArrowKey()) {
            if (snake.getDead() || game.gameWon()) {
                return;
            }
            animation.play();
        }

        if (valKey(event.getCode()) && !keyPressed) {
            KeyCode previousKey = key;
            key = event.getCode();
            keyPressed = true;
            gameView.turnDir(snake, previousKey, key);
        }

        if (event.getCode().equals(KeyCode.P)) {
            animation.stop();
        }

        if (event.getCode().equals(KeyCode.TAB)) {
            reset();
            gameView.scoreLabel.setText("Score: " + game.getScorePoints());
        }

        KeyCode code = event.getCode();
        if (code == KeyCode.EQUALS) {       //plus + is not effective
            gameView.scaleToFullscreen(true, stage, obstacle, snake, coin);
            gameView.gameOverLabel.setStyle("-fx-font-size: 50;");      //the snake become so big
            gameView.gameWonLabel.setStyle("-fx-font-size: 50;");
            gameView.scoreLabel.setStyle("-fx-font-size: 35;");
        }

        if (event.getCode().equals(KeyCode.MINUS)) {
            gameView.scaleToFullscreen(false, stage, obstacle, snake, coin);
            gameView.gameOverLabel.setStyle("-fx-font-size: 15;");
            gameView.gameWonLabel.setStyle("-fx-font-size: 15;");
            gameView.scoreLabel.setStyle("-fx-font-size: 15;");
        }

        if (event.getCode().equals(KeyCode.ESCAPE)) {
            MainMenuController mainMenuController = new MainMenuController();
            mainMenuController.getViewManager().getPrimaryStage().show();
            mainMenuController.getViewManager().getGameStage().close();
        }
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

        snake = new Snake(game.getWidth(), game.getHeight(), game.isNoBorder(), obstacle);
        coin = new Coin(game.getWidth(), game.getHeight(), snake, obstacle);

        animation.setRate(game.getSpeed());
        key = KeyCode.LEFT;
        keyPressed = false;
        game.resetScore();
        obstacle.reset();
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
            } else if (ran == 4 && obstacle.getObstacles().isEmpty()) {
                coin = new SilverCoin(game.getWidth(), game.getHeight(), snake, obstacle);
            } else {
                coin = new Coin(game.getWidth(), game.getHeight(), snake, obstacle);
            }
        } else {
            coin = new Coin(game.getWidth(), game.getHeight(), snake, obstacle);
        }
    }
}
