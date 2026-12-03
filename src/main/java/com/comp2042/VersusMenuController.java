package com.comp2042;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class VersusMenuController {     //I want add another game mode which allow two people play together
    private Stage mainStage;
    private Scene mainMenuScene;

    static void show(Stage mainStage) {
        FXMLLoader loader = new FXMLLoader(VersusMenuController.class.getResource("/resources/views/VersusMenu.fxml"));
        try {
            Parent view = loader.load();
            VersusMenuController controller = loader.getController();
            controller.mainStage = mainStage;       // save the main menu so the back button can return to it
            controller.mainMenuScene = mainStage.getScene();
            mainStage.setScene(new Scene(view));
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load the versus menu", exception);
        }
    }

    @FXML
    private void back() {
        mainStage.setScene(mainMenuScene);
    }
}
