package com.comp2042;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.control.Button;
import javafx.scene.layout.StackPane;

import java.io.IOException;

/**
 * Controller for the pause menu overlay shown during a game.
 */
public class PauseMenuController {
    @FXML
    private StackPane pauseMenu;
    @FXML
    private Button continueButton;

    private Runnable onContinue;
    private Runnable onMainMenu;
    private GameAudio audio;

    /**
     * Loads the pause menu from its FXML file.
     *
     * @return the loaded pause menu controller
     */
    static PauseMenuController load() {
        FXMLLoader loader = new FXMLLoader(PauseMenuController.class.getResource("/resources/views/PauseMenu.fxml"));
        try {
            loader.load();
            return loader.getController();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load the pause menu", exception);
        }
    }

    /**
     * Returns the root node of the pause menu.
     *
     * @return the pause menu root
     */
    StackPane getView() {
        return pauseMenu;
    }

    /**
     * Stores the actions to run when the player continues or returns to the menu.
     *
     * @param onContinue action to resume the game
     * @param onMainMenu action to return to the main menu
     */
    void setActions(Runnable onContinue, Runnable onMainMenu) {
        this.onContinue = onContinue;
        this.onMainMenu = onMainMenu;
    }

    /**
     * Sets the audio player used for button clicks.
     *
     * @param audio the shared audio player
     */
    void setAudio(GameAudio audio) {
        this.audio = audio;
    }

    /**
     * Returns whether the pause menu is currently visible.
     *
     * @return true when the pause menu is visible
     */
    boolean isVisible() {
        return pauseMenu.isVisible();
    }

    /**
     * Shows the pause menu and focuses the continue button.
     */
    void show() {
        pauseMenu.setVisible(true);
        continueButton.requestFocus();
    }

    /**
     * Hides the menu and runs the continue action.
     */
    @FXML
    private void resumeGame() {
        playClick();
        pauseMenu.setVisible(false);        // return keyboard focus to the game after close the menu
        pauseMenu.getParent().requestFocus();
        onContinue.run();
    }

    /**
     * Runs the main-menu action.
     */
    @FXML
    private void returnToMainMenu() {
        playClick();
        onMainMenu.run();
    }

    /**
     * Plays the button click sound.
     */
    private void playClick() {
        // use the same button sound as the main menu
        if (audio != null) {
            audio.playClick();
        }
    }
}
