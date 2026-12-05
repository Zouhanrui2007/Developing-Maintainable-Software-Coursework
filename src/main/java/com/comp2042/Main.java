package com.comp2042;

import javafx.application.Application;
import javafx.stage.Stage;

public class Main {

    private static ViewManager viewManager;

    public static void main(String[] args) {
        Application.launch(SnakeApplication.class, args);
    }

    public static ViewManager getViewManager() {
        return viewManager;
    }

    public static class SnakeApplication extends Application {
        @Override
        public void start(Stage primaryStage) {
            viewManager = new ViewManager(primaryStage);
            viewManager.initializeMainMenu();
        }

        @Override
        public void stop() {
            if (viewManager != null) {
                viewManager.getAudio().close();
            }
        }
    }
}
