package name.ulbricht.casio.ca53w;

import java.time.InstantSource;
import java.time.ZoneId;
import java.util.prefs.Preferences;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Screen;
import javafx.stage.Stage;

import name.ulbricht.casio.ca53w.ui.WatchView;
import name.ulbricht.casio.ca53w.watch.Watch;
import name.ulbricht.casio.ca53w.watch.WatchSettings;

/// JavaFX application class of the Casio CA-53W-1 simulation: shows the watch head in a window that
/// scales with its size, and drives the watch with mouse, PC keyboard and a frame timer.
public final class CasioCa53wApp extends Application {

    /// Initial scale of the drawing: pixels per unit (tenth of a millimetre).
    private static final double INITIAL_SCALE = 1.2;

    /// Room for the title bar and the borders of the window in pixels.
    private static final double WINDOW_FRAME = 50;

    /// Background around the watch.
    private static final Color BACKGROUND = Color.web("#1b1b1c");

    /// Blinking digits change their phase after this many nanoseconds.
    private static final long BLINK_NANOS = 500_000_000L;

    private Settings settings;
    private Watch watch;
    private WatchSettings saved;
    private WatchView view;
    private KeyInput keys;

    /// Creates the application; called by the JavaFX launcher.
    public CasioCa53wApp() {
    }

    /// Shows the primary stage.
    @Override
    public void start(final Stage primaryStage) {
        createWatch();
        final var scene = createScene();
        primaryStage.setScene(scene);
        primaryStage.setTitle("Casio CA-53W-1");
        primaryStage.setMinWidth(WatchView.WIDTH / 2);
        primaryStage.setMinHeight(WatchView.HEIGHT / 2);
        AppIcons.apply(primaryStage);
        primaryStage.setOnHidden(event -> this.settings.saveWindow(scene.getWidth(), scene.getHeight()));
        primaryStage.focusedProperty().addListener((property, before, focused) -> {
            if (!focused) {
                this.keys.releaseAll();
            }
        });
        startFrameTimer();
        primaryStage.show();
    }

    /// Creates the watch with its saved state, its view and the input that connects the two.
    private void createWatch() {
        final var clock = InstantSource.system();
        final var zone = ZoneId.systemDefault().getRules().getOffset(clock.instant());
        this.settings = new Settings(Preferences.userRoot().node("name/ulbricht/casio-ca53w"));
        this.watch = new Watch(clock, new Beeper(), this.settings.watch(zone));
        this.saved = this.watch.settings();
        this.keys = new KeyInput(this.watch, (key, pressed) -> this.view.setPressed(key, pressed), System::nanoTime);
        this.view = new WatchView(this.keys::press, this.keys::release);
    }

    private Scene createScene() {
        final var root = new StackPane(this.view);
        // The size may have been stored on a larger screen
        final var screen = Screen.getPrimary().getVisualBounds();
        final var scene = new Scene(root,
                this.settings.width(WatchView.WIDTH * INITIAL_SCALE, screen.getWidth() - WINDOW_FRAME),
                this.settings.height(WatchView.HEIGHT * INITIAL_SCALE, screen.getHeight() - WINDOW_FRAME),
                BACKGROUND);
        bindScale(root, this.view);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, this.keys::keyPressed);
        scene.addEventFilter(KeyEvent.KEY_RELEASED, this.keys::keyReleased);
        return scene;
    }

    private void startFrameTimer() {
        new AnimationTimer() {
            @Override
            public void handle(final long now) {
                update(now);
            }
        }.start();
    }

    /// Keeps the drawing as large as the window allows, in its proportions.
    static void bindScale(final Region root, final Node content) {
        final Runnable rescale = () -> {
            final var scale = Math.min(root.getWidth() / WatchView.WIDTH, root.getHeight() / WatchView.HEIGHT);
            content.setScaleX(scale);
            content.setScaleY(scale);
        };
        root.widthProperty().addListener((property, before, after) -> rescale.run());
        root.heightProperty().addListener((property, before, after) -> rescale.run());
        // The scene has already given the root its size
        rescale.run();
    }

    private void update(final long now) {
        this.keys.repeat();
        this.watch.tick();
        this.view.show(this.watch.display(), now / BLINK_NANOS % 2 == 0);
        final var current = this.watch.settings();
        if (!current.equals(this.saved)) {
            this.settings.saveWatch(current);
            this.saved = current;
        }
    }
}
