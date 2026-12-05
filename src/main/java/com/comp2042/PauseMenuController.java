package com.comp2042;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

import java.io.IOException;

public class PauseMenuController {      //build pause menu to improve the game
    @FXML
    private StackPane pauseMenu;
    @FXML
    private Button continueButton;

    private Runnable onContinue;
    private Runnable onMainMenu;
    private GameAudio audio;

    static PauseMenuController load() {
        FXMLLoader loader = new FXMLLoader(PauseMenuController.class.getResource("/resources/views/PauseMenu.fxml"));
        try {
            loader.load();
            return loader.getController();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load the pause menu", exception);
        }
    }

    StackPane getView() {
        return pauseMenu;
    }

    void setActions(Runnable onContinue, Runnable onMainMenu) {
        this.onContinue = onContinue;
        this.onMainMenu = onMainMenu;
    }

    void setAudio(GameAudio audio) {
        this.audio = audio;
    }

    boolean isVisible() {
        return pauseMenu.isVisible();
    }

    void show() {
        pauseMenu.setVisible(true);
        continueButton.requestFocus();
    }

    @FXML
    private void resumeGame() {
        playClick();
        pauseMenu.setVisible(false);        // return keyboard focus to the game after close the menu
        pauseMenu.getParent().requestFocus();
        onContinue.run();
    }

    @FXML
    private void returnToMainMenu() {
        playClick();
        onMainMenu.run();
    }

    private void playClick() {
        // use the same button sound as the main menu
        if (audio != null) {
            audio.playClick();
        }
    }
}
