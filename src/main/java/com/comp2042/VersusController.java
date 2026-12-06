package com.comp2042;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.stage.Stage;
import javafx.util.Duration;

final class VersusController {
    private final boolean swappedControls;
    private final boolean robotOpponent;
    private final GameAudio audio;
    private final HighestScores highestScores;
    private final String scoreMode;
    private final VersusView view;
    private final Scene scene;
    private final PauseMenuController pauseMenu = PauseMenuController.load();
    private final Timeline timer = new Timeline(
            new KeyFrame(Duration.millis(VersusMatch.TURN_MILLIS), event -> advanceTurn()));
    private VersusMatch match;


    VersusController(boolean swappedControls, boolean robotOpponent, Stage stage, GameAudio audio,
                     HighestScores highestScores) {
        // load the versus setup screen into the existing main window
        this.swappedControls = swappedControls;
        this.robotOpponent = robotOpponent;
        this.audio = audio;
        this.highestScores = highestScores;
        scoreMode = robotOpponent ? "versus-robot" : "versus-local";
        view = new VersusView(VersusMatch.BOARD_SIZE, swappedControls, robotOpponent);
        view.getRoot().getChildren().add(pauseMenu.getView());
        scene = view.createScene(stage);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::handle);
        pauseMenu.setActions(this::resume, stage::close);
        pauseMenu.setAudio(audio);
        timer.setCycleCount(Animation.INDEFINITE);
        reset();
    }

    Scene getScene() {
        return scene;
    }

    void stop() {
        // stop the timer and clear the round sounds on restart or exit
        timer.stop();
        audio.stopRound();
    }


    private void reset() { // prepare a fresh match and wait for the players to press space
        stop();
        // keep the selected opponent when the players restart
        match = new VersusMatch(robotOpponent);
        view.draw(match);
        view.setHighestScore(highestScores.get(scoreMode));
        view.setResult("");
    }


    private void handle(KeyEvent event) {
        // handle match shortcuts and send movement keys to the correct player
        KeyCode code = event.getCode();
        if (pauseMenu.isVisible()) {
            return;
        }

        switch (code) {
            case TAB -> reset();
            case SPACE -> {
                if (!match.isFinished() && timer.getStatus() == Animation.Status.STOPPED) {
                    timer.play();
                    audio.playGameplay();
                }
            }
            case P -> {
                if (!match.isFinished()) {
                    // pause movement and both countdowns together
                    if (timer.getStatus() == Animation.Status.RUNNING) {
                        timer.pause();
                        audio.pauseGameplay();
                    }
                    pauseMenu.show();
                }
            }
            case W, A, S, D, UP, LEFT, DOWN, RIGHT -> {
                if (timer.getStatus() == Animation.Status.RUNNING) {
                    boolean firstPlayer = code.isArrowKey() ? swappedControls : !swappedControls;
                    // only the human player's keys work in robot mode
                    if (firstPlayer || !robotOpponent) {
                        VersusMatch.Player player = firstPlayer ? match.getFirst() : match.getSecond();
                        player.turn(directionFor(code));
                    }
                }
            }
            default -> {
                return;
            }
        }
        event.consume();
    }


    private void resume() {  // continue the timer only if a started match was paused
        if (timer.getStatus() == Animation.Status.PAUSED) {
            timer.play();
            audio.resumeGameplay();
        }
    }


    private void advanceTurn() {
        // run one turn, redraw the board and show the result when the match ends
        if (match.isFinished()) {
            return;
        }
        boolean coinCollected = match.advanceTurn();
        view.draw(match);
        if (match.isFinished()) {   // end the match and compare the scores when time runs out
            timer.stop();
            int firstScore = match.getFirst().getScore();
            int secondScore = match.getSecond().getScore();
            // save the human score in robot mode and the higher score in local versus
            int score = robotOpponent ? firstScore : Math.max(firstScore, secondScore);
            view.setHighestScore(highestScores.record(scoreMode, score));
            String result;
            if (firstScore == secondScore) {
                result = "DRAW";
                audio.stopRound();
            } else {
                boolean firstWins = firstScore > secondScore;
                if (firstWins) {
                    result = "P1 WINS!";
                } else {
                    result = robotOpponent ? "ROBOT WINS!" : "P2 WINS!";
                }
                // play the victory sound for either local winner
                // use the human player's result against the robot
                audio.finishRound(!robotOpponent || firstWins);
            }
            view.setResult(result);
        } else if (coinCollected) {
            audio.playCoin();
        }
    }

    // translate wasd and arrow keys into the same four directions
    private static VersusMatch.Direction directionFor(KeyCode code) {
        return switch (code) {
            case W, UP -> VersusMatch.Direction.UP;
            case S, DOWN -> VersusMatch.Direction.DOWN;
            case A, LEFT -> VersusMatch.Direction.LEFT;
            case D, RIGHT -> VersusMatch.Direction.RIGHT;
            default -> throw new IllegalArgumentException("Not a movement key: " + code);
        };
    }
}
