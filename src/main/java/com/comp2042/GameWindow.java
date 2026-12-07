package com.comp2042;

import javafx.beans.binding.Bindings;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.canvas.Canvas;
import javafx.scene.control.Label;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

/**
 * Builds the shared game window and scene, and handles fullscreen and escape keys.
 */
final class GameWindow {
    static final String STYLESHEET = loadStylesheet();

    /**
     * Returns the URL of the shared stylesheet.
     *
     * @return the stylesheet URL
     */
    private static String loadStylesheet() {
        var resource = GameWindow.class.getResource("/resources/views/styling.css");
        if (resource == null) {
            throw new IllegalStateException("Missing stylesheet resource /resources/views/styling.css");
        }
        return resource.toExternalForm();
    }

    private static final double HEADER_HEIGHT = 76;
    private static final double VERTICAL_PADDING = 10;
    private static final double HORIZONTAL_PADDING = 16;

    private final Stage stage;
    private Runnable escapeAction;

    /**
     * Creates a window helper for the given stage.
     *
     * @param stage the game window
     */
    GameWindow(Stage stage) {
        this.stage = stage;
    }

    /**
     * Creates the scaled scene for the board.
     *
     * @param content     the board content
     * @param boardWidth  the board width in pixels
     * @param boardHeight the board height in pixels
     * @return the scene
     */
    Scene createScene(StackPane content, double boardWidth, double boardHeight) {
        double width = Math.max(400, boardWidth) + 2 * HORIZONTAL_PADDING;
        double height = boardHeight + HEADER_HEIGHT + 2 * VERTICAL_PADDING;
        content.setMinSize(width, height);
        content.setPrefSize(width, height);
        content.setMaxSize(width, height);
        StackPane viewport = new StackPane(new Group(content));
        viewport.getStyleClass().add("game-window");
        viewport.setMinSize(0, 0);

        // scale the board, text and pause menu together inside the window
        var scale = Bindings.createDoubleBinding(
                () -> Math.min(viewport.getWidth() / width, viewport.getHeight() / height),
                viewport.widthProperty(), viewport.heightProperty());
        content.scaleXProperty().bind(scale);
        content.scaleYProperty().bind(scale);

        Scene scene = new Scene(viewport, width, height);
        scene.getStylesheets().add(STYLESHEET);
        stage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
        stage.setFullScreenExitHint("");
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this::handleWindowKey);
        scene.addEventFilter(KeyEvent.KEY_RELEASED, event -> {
            if (event.getCode() == KeyCode.ESCAPE && escapeAction != null) {
                Runnable action = escapeAction;
                escapeAction = null;
                event.consume();
                action.run();
            }
        });
        stage.focusedProperty().addListener((_, _, focused) -> {
            // forget the pending key if its release may go to another window
            if (!focused) {
                escapeAction = null;
            }
        });
        return scene;
    }

    /**
     * Returns the header-and-board layout.
     *
     * @param header the header region
     * @param board  the board canvas
     * @return the layout
     */
    static VBox createLayout(Region header, Canvas board) {
        header.setMinHeight(HEADER_HEIGHT);
        header.setPrefHeight(HEADER_HEIGHT);
        header.setMaxHeight(HEADER_HEIGHT);

        VBox layout = new VBox(header, board);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(VERTICAL_PADDING, HORIZONTAL_PADDING, VERTICAL_PADDING, HORIZONTAL_PADDING));
        return layout;
    }

    /**
     * Creates a hidden result label used for win and game-over messages.
     *
     * @param text the label text
     * @return the label
     */
    static Label resultLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("game-result");
        label.setMaxSize(Region.USE_PREF_SIZE, Region.USE_PREF_SIZE);
        label.setVisible(false);
        label.managedProperty().bind(label.visibleProperty());
        label.setMouseTransparent(true);
        return label;
    }

    /**
     * Handles the fullscreen and escape keys.
     *
     * @param event the key event
     */
    private void handleWindowKey(KeyEvent event) {
        switch (event.getCode()) {
            case EQUALS -> stage.setFullScreen(true);
            case MINUS -> stage.setFullScreen(false);
            case ESCAPE -> {
                // choose one action per press and run it on release
                if (escapeAction == null) {
                    escapeAction = stage.isFullScreen() ? () -> stage.setFullScreen(false) : stage::close;
                }
            }
            default -> {
                return;
            }
        }
        event.consume();
    }
}
