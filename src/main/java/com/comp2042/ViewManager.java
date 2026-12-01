package com.comp2042;

import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.layout.AnchorPane;
import javafx.scene.text.Font;
import javafx.stage.Stage;

import java.io.IOException;

public class ViewManager {

    private final Stage primaryStage;


    private Stage gameStage;

    private final Image snakeLogo = new Image("resources/views/res/SnakeLogoWhite.png");

    public ViewManager(Stage primaryStage) {
        this.primaryStage = primaryStage;
    }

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

        Scene mainScene = new Scene(root);

        primaryStage.setScene(mainScene);
        primaryStage.setResizable(false);
        primaryStage.getIcons().add(snakeLogo);
        primaryStage.setTitle("Snake Game");
        primaryStage.show();
    }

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

    public Stage getPrimaryStage() {
        return primaryStage;
    }

    public void initGameStage() {
        gameStage = new Stage();
        gameStage.setTitle("Snake Game");
        gameStage.getIcons().add(snakeLogo);
        gameStage.setResizable(false);
    }

    public Stage getGameStage() {
        return gameStage;
    }
}
