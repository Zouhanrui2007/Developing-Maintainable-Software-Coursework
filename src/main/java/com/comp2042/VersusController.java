package com.comp2042;

import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.Scene;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.util.Duration;

final class VersusController {
    private final boolean swappedControls;
    private final boolean robotOpponent;
    private final Runnable leaveMatch;
    private final VersusView view;
    private final Scene scene;
    private final PauseMenuController pauseMenu = PauseMenuController.load();
    private final Timeline timer = new Timeline(
            new KeyFrame(Duration.millis(VersusMatch.TURN_MILLIS), event -> advanceTurn()));
    private VersusMatch match;


    VersusController(boolean swappedControls, boolean robotOpponent, Runnable leaveMatch) {
        // load the versus setup screen into the existing main window
        this.swappedControls = swappedControls;
        this.robotOpponent = robotOpponent;
        this.leaveMatch = leaveMatch;
        view = new VersusView(VersusMatch.BOARD_SIZE, swappedControls, robotOpponent);
        view.getRoot().getChildren().add(pauseMenu.getView());
        scene = new Scene(view.getRoot());
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::handle);
        pauseMenu.setActions(this::resume, leaveMatch);
        timer.setCycleCount(Animation.INDEFINITE);
        reset();
    }

    Scene getScene() {
        return scene;
    }

        // stop future turns when the match ends or the window closes
    void stop() {
        timer.stop();
    }


    private void reset() { // prepare a fresh match and wait for the players to press space
        stop();
        // keep the selected opponent when the players restart
        match = new VersusMatch(robotOpponent);
        view.draw(match);
        view.setStatus("Space to start");
    }


    private void handle(KeyEvent event) {
        // handle match shortcuts and send movement keys to the correct player
        KeyCode code = event.getCode();
        if (code == KeyCode.ESCAPE) {
            event.consume();
            leaveMatch.run();
            return;
        }
        if (pauseMenu.isVisible()) {
            return;
        }

        switch (code) {
            case TAB -> reset();
            case SPACE -> {
                if (!match.isFinished()) {
                    timer.play();
                    view.setStatus("P to pause  /  Tab to restart");
                }
            }
            case P -> {
                if (!match.isFinished()) {
                    // pause movement and both countdowns together
                    timer.pause();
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
        }
    }


    private void advanceTurn() {
        // run one turn, redraw the board and show the result when the match ends
        match.advanceTurn();
        view.draw(match);
        if (match.isFinished()) {   // end the match and compare the scores when time runs out
            stop();
            int firstScore = match.getFirst().getScore();
            int secondScore = match.getSecond().getScore();
            String result = "Draw";
            if (firstScore != secondScore) {
                result = firstScore > secondScore ? "P1 wins!" : "P2 wins!";
            }
            view.setStatus(result + "  /  Tab to restart");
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
