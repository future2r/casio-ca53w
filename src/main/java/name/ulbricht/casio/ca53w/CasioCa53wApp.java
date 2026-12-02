package name.ulbricht.casio.ca53w;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

/// JavaFX application class of the Casio CA-53W-1 simulation: shows the watch head in a window.
public final class CasioCa53wApp extends Application {

    /// Width of the window content in pixels, in the proportions of the real case (34.4 × 43.2 mm).
    private static final double WIDTH = 344;

    /// Height of the window content in pixels.
    private static final double HEIGHT = 432;

    /// Colour of the black resin case.
    private static final Color CASE = Color.web("#2b2c2e");

    /// Creates the application; called by the JavaFX launcher.
    public CasioCa53wApp() {
    }

    /// Shows the primary stage.
    @Override
    public void start(final Stage primaryStage) {
        final var root = new StackPane();
        final var scene = new Scene(root, WIDTH, HEIGHT, CASE);
        primaryStage.setScene(scene);
        primaryStage.setTitle("Casio CA-53W-1");
        AppIcons.apply(primaryStage);
        primaryStage.show();
    }
}
