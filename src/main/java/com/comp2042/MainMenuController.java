package com.comp2042;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.geometry.Side;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.MenuItem;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;
import javafx.stage.WindowEvent;

/**
 * Controller for the main menu: difficulty, level and versus selection.
 */
public class MainMenuController {

    private static final int X_VALUE = 20;
    private static final int Y_VALUE = 20;
    private static final boolean POWER_UP = true;

    @FXML
    private Button difficultyButton;
    @FXML
    private Label difficultyValue;
    @FXML
    private Button levelButton;
    @FXML
    private Label levelValue;

            //set normal before the player picks a difficulty
    private char selectedDifficulty = 'N';
    private Level selectedLevel = Level.CLASSIC;

    private Scene gameScene;

    private final ViewManager viewManager = Main.getViewManager();

    /**
     * Populates the level menu.
     */
    @FXML
    private void initialize() {
        for (Level level : Level.values()) {        //save player choose before stat
            MenuItem option = new MenuItem(level.getName());
            option.setOnAction(_ -> {
                viewManager.getAudio().playClick();
                selectedLevel = level;
                levelValue.setText(level.getName());
            });
            levelButton.getContextMenu().getItems().add(option);
        }
    }

    /**
     * Shows the level options.
     */
    @FXML
    private void showLevelOptions() {
        levelButton.getContextMenu().show(levelButton, Side.BOTTOM, 0, 0);
    }

    /**
     * Shows the difficulty options.
     */
    @FXML
    private void showDifficultyOptions() {
        difficultyButton.getContextMenu().show(difficultyButton, Side.BOTTOM, 0, 0);
    }

    /**
     * Records the chosen difficulty.
     *
     * @param event the menu action
     */
    @FXML
    private void selectDifficulty(ActionEvent event) {
        viewManager.getAudio().playClick();
        MenuItem option = (MenuItem) event.getSource();
        // keep the code for the game and show the name in the menu
        selectedDifficulty = ((String) option.getUserData()).charAt(0);
        difficultyValue.setText(option.getText());
    }

    /**
     * Opens the versus setup menu.
     */
    @FXML
    private void showVersusMenu() {
            // open versus menu in the main window
        VersusMenuController.show(viewManager.getPrimaryStage());
    }

    /**
     * Starts a single-player game in a new window.
     */
    public void handleStart() {
        viewManager.initGameStage();

        Stage gameStage = viewManager.getGameStage();
        launchSnake(gameStage);
        gameStage.setScene(gameScene);
        Stage mainStage = viewManager.getPrimaryStage();
        // bring back the menu and its music when the game window closes
        gameStage.addEventHandler(WindowEvent.WINDOW_HIDDEN, _ -> {
            mainStage.show();
            viewManager.getAudio().playMenu();
        });
        viewManager.getAudio().leaveMenu();
        gameStage.show();
        mainStage.hide();
        gameScene.getRoot().requestFocus();
    }

    /**
     * Builds the single-player game on the given stage.
     *
     * @param gameStage the game window
     */
    private void launchSnake(Stage gameStage) {
        Game game = new Game(X_VALUE, Y_VALUE, POWER_UP, selectedDifficulty, selectedLevel);
        Obstacle obstacle = new Obstacle(game.getWidth(), game.getHeight());
        game.getLevel().addObstacles(obstacle);
        Snake snake = new Snake(game.getWidth(), game.getHeight(), game.isNoBorder(), obstacle);
        Coin coin = new Coin(game.getWidth(), game.getHeight(), snake, obstacle);

        GameView gameView = new GameView(game);
        GameAudio audio = viewManager.getAudio();
        GameController controller = new GameController(snake, coin, game, gameView, obstacle, gameStage,
                audio, viewManager.getHighestScores());

        PauseMenuController pauseMenu = PauseMenuController.load();
        pauseMenu.setAudio(audio);
        controller.setPauseMenu(pauseMenu);
        StackPane gamePane = new StackPane();   // let the pause menu above the board in same scene
        StackPane gameRoot = new StackPane(gamePane, pauseMenu.getView());
        gameScene = new GameWindow(gameStage).createScene(gameRoot,
                game.getWidth() * game.getMultiplier(), game.getHeight() * game.getMultiplier());

        gameScene.addEventFilter(KeyEvent.KEY_PRESSED, controller::handle);

        gameView.makeScene(gameScene, snake, coin);
        gameView.drawGrid(coin, snake, obstacle, gameView.gc);
        gamePane.getChildren().addAll(gameView.createLayout(), gameView.gameOverLabel, gameView.gameWinLabel);
    }
}
