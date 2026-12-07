package com.comp2042;

import javafx.application.Application;
import javafx.stage.Stage;

/**
 * Application entry point that launches the JavaFX application and exposes the
 * shared {@link ViewManager} to the rest of the game.
 */
public class Main {

    private static ViewManager viewManager;

    /**
     * Launches the JavaFX application.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {
        Application.launch(SnakeApplication.class, args);
    }

    /**
     * Returns the shared view manager.
     *
     * @return the view manager
     */
    public static ViewManager getViewManager() {
        return viewManager;
    }

    /**
     * The JavaFX application that owns the main window.
     */
    public static class SnakeApplication extends Application {
        /**
         * Creates the view manager and shows the main menu.
         *
         * @param primaryStage the main window stage
         */
        @Override
        public void start(Stage primaryStage) {
            viewManager = new ViewManager(primaryStage);
            viewManager.initializeMainMenu();
        }

        /**
         * Closes the audio resources when the application exits.
         */
        @Override
        public void stop() {
            if (viewManager != null) {
                viewManager.getAudio().close();
            }
        }
    }
}
