package com.comp2042;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.RadioButton;
import javafx.stage.Stage;

import java.io.IOException;

/**
 * Controller for the versus setup menu.
 */
public class VersusMenuController {
    @FXML
    private RadioButton swappedControls;
    @FXML
    private RadioButton robotOpponent;

    private Stage mainStage;
    private Scene mainMenuScene;

    // load the versus setup screen into the existing main window
    /**
     * Shows the versus setup menu on the given stage.
     *
     * @param mainStage the main window
     */
    static void show(Stage mainStage) {
        FXMLLoader loader = new FXMLLoader(VersusMenuController.class.getResource("/resources/views/VersusMenu.fxml"));
        try {
            Parent view = loader.load();
            VersusMenuController controller = loader.getController();
            controller.mainStage = mainStage;       // save the main menu so the back button can return to it
            controller.mainMenuScene = mainStage.getScene();
            GameAudio audio = Main.getViewManager().getAudio();
            view.addEventFilter(ActionEvent.ACTION, _ -> audio.playClick());
            mainStage.setScene(new Scene(view));
        } catch (IOException exception) {
            throw new IllegalStateException("Could not load the versus menu", exception);
        }
    }

    // open the match window using the keyboard layout selected in the menu
    /**
     * Opens the match window using the selected keyboard layout.
     */
    @FXML
    private void startMatch() {
        ViewManager viewManager = Main.getViewManager();
        GameAudio audio = viewManager.getAudio();
        viewManager.initGameStage();
        Stage matchStage = viewManager.getGameStage();      // pass the selected key layout into the match
        // pass the robot selection along with the keyboard layout
        VersusController controller = new VersusController(swappedControls.isSelected(),
                robotOpponent.isSelected(), matchStage, audio, viewManager.getHighestScores());
        matchStage.setScene(controller.getScene());     // stop the match and open main menu as window closes
        matchStage.setOnHidden(_ -> {
            controller.stop();
            back();
            mainStage.show();
            audio.playMenu();
        });
        audio.leaveMenu();
        matchStage.show();
        mainStage.hide();
        matchStage.getScene().getRoot().requestFocus();
    }

    // restore the main menu so its previous selections are kept
    /**
     * Returns to the main menu.
     */
    @FXML
    private void back() {
        mainStage.setScene(mainMenuScene);
    }
}
