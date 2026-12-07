package com.comp2042;

import javafx.fxml.FXMLLoader;
import javafx.event.ActionEvent;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.layout.AnchorPane;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Owns the primary stage and shared audio and high-score resources, and
 * switches between the menu and the game windows.
 */
public class ViewManager {

    private final Stage primaryStage;
    private final GameAudio audio = new GameAudio();
    private final HighestScores highestScores = new HighestScores(
            Path.of(System.getProperty("user.home"), ".comp2042-snake", "high-scores.properties"));


    private Stage gameStage;

    private final Image snakeLogo = new Image("resources/views/res/SnakeLogoWhite.png");

    /**
     * Creates the view manager for the primary stage.
     *
     * @param primaryStage the main window
     */
    public ViewManager(Stage primaryStage) {
        this.primaryStage = primaryStage;
    }

    /**
     * Loads the fonts and shows the main menu.
     */
    public void initializeMainMenu() {
        loadFont("SFPixelate.ttf");
        loadFont("SFPixelateShaded-Bold.ttf");

        AnchorPane root;
        try {
            FXMLLoader loader = new FXMLLoader();
            loader.setLocation(Main.class.getResource("/resources/views/MainMenu.fxml"));
            root = loader.load();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load the main menu", exception);
        }

        // play the button sound before a menu action can change the scene
        root.addEventFilter(ActionEvent.ACTION, _ -> audio.playClick());
        Scene mainScene = new Scene(root);

        primaryStage.setScene(mainScene);
        primaryStage.setResizable(false);
        primaryStage.getIcons().add(snakeLogo);
        primaryStage.setTitle("Snake Game");
        primaryStage.show();
        audio.playMenu();
    }

    /**
     * Loads a font from the resources.
     *
     * @param file the font file name
     */
    private void loadFont(String file) {
        try (var stream = ViewManager.class.getResourceAsStream("/resources/views/res/" + file)) {
            if (stream != null) {
                Font.loadFont(stream, 12);
            }
        } catch (IOException exception) {
            System.getLogger(ViewManager.class.getName())
                    .log(System.Logger.Level.WARNING, "Could not load font " + file, exception);
        }
    }

    /**
     * Returns the primary stage.
     *
     * @return the primary stage
     */
    public Stage getPrimaryStage() {
        return primaryStage;
    }

    /**
     * Returns the shared audio player.
     *
     * @return the audio player
     */
    GameAudio getAudio() {
        return audio;
    }

    /**
     * Returns the shared high-score store.
     *
     * @return the high-score store
     */
    HighestScores getHighestScores() {
        return highestScores;
    }

    /**
     * Creates a new game window.
     */
    public void initGameStage() {
        gameStage = new Stage();
        gameStage.setTitle("Snake Game");
        gameStage.getIcons().add(snakeLogo);
        gameStage.setResizable(false);
    }

    /**
     * Returns the current game window.
     *
     * @return the game window
     */
    public Stage getGameStage() {
        return gameStage;
    }
}
