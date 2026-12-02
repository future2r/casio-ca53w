package name.ulbricht.casio.ca53w;

import java.time.InstantSource;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.prefs.Preferences;

import javafx.animation.AnimationTimer;
import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.stage.Stage;

import name.ulbricht.casio.ca53w.ui.KeyboardMapping;
import name.ulbricht.casio.ca53w.ui.WatchView;
import name.ulbricht.casio.ca53w.watch.Key;
import name.ulbricht.casio.ca53w.watch.Watch;
import name.ulbricht.casio.ca53w.watch.WatchSettings;

/// JavaFX application class of the Casio CA-53W-1 simulation: shows the watch head in a window that
/// scales with its size, and drives the watch with mouse, PC keyboard and a frame timer.
public final class CasioCa53wApp extends Application {

    /// Initial scale of the drawing: pixels per unit (tenth of a millimetre).
    private static final double INITIAL_SCALE = 1.2;

    /// Background around the watch.
    private static final Color BACKGROUND = Color.web("#1b1b1c");

    /// Blinking digits change their phase after this many nanoseconds.
    private static final long BLINK_NANOS = 500_000_000L;

    /// Holding `MODE/C` while setting repeats it after this delay ...
    private static final long REPEAT_DELAY_NANOS = 600_000_000L;

    /// ... at this interval.
    private static final long REPEAT_INTERVAL_NANOS = 120_000_000L;

    private Settings settings;
    private Watch watch;
    private WatchSettings saved;
    private WatchView view;
    private final EnumSet<Key> keysDown = EnumSet.noneOf(Key.class);
    private long modeDownSince = -1;
    private long nextRepeat;

    /// Creates the application; called by the JavaFX launcher.
    public CasioCa53wApp() {
    }

    /// Shows the primary stage.
    @Override
    public void start(final Stage primaryStage) {
        final var clock = InstantSource.system();
        final var zone = ZoneId.systemDefault().getRules().getOffset(clock.instant());
        this.settings = new Settings(Preferences.userRoot().node("name/ulbricht/casio-ca53w"));
        this.watch = new Watch(clock, new Beeper(), this.settings.watch(zone));
        this.saved = this.watch.settings();
        this.view = new WatchView(this::press, this::release);

        final var root = new StackPane(this.view);
        final var scene = new Scene(root, this.settings.width(WatchView.WIDTH * INITIAL_SCALE),
                this.settings.height(WatchView.HEIGHT * INITIAL_SCALE), BACKGROUND);
        primaryStage.setOnHidden(event -> this.settings.saveWindow(scene.getWidth(), scene.getHeight()));
        bindScale(root);
        scene.addEventFilter(KeyEvent.KEY_PRESSED, event -> KeyboardMapping.of(event.getCode()).ifPresent(key -> {
            event.consume();
            if (!this.keysDown.contains(key)) {
                this.view.setPressed(key, true);
                press(key);
            }
        }));
        scene.addEventFilter(KeyEvent.KEY_RELEASED, event -> KeyboardMapping.of(event.getCode()).ifPresent(key -> {
            event.consume();
            this.view.setPressed(key, false);
            release(key);
        }));

        primaryStage.setScene(scene);
        primaryStage.setTitle("Casio CA-53W-1");
        primaryStage.setMinWidth(WatchView.WIDTH / 2);
        primaryStage.setMinHeight(WatchView.HEIGHT / 2);
        AppIcons.apply(primaryStage);
        new AnimationTimer() {
            @Override
            public void handle(final long now) {
                update(now);
            }
        }.start();
        primaryStage.show();
    }

    /// Keeps the drawing as large as the window allows, in its proportions.
    private void bindScale(final StackPane root) {
        final Runnable rescale = () -> {
            final var scale = Math.min(root.getWidth() / WatchView.WIDTH, root.getHeight() / WatchView.HEIGHT);
            this.view.setScaleX(scale);
            this.view.setScaleY(scale);
        };
        root.widthProperty().addListener((property, before, after) -> rescale.run());
        root.heightProperty().addListener((property, before, after) -> rescale.run());
    }

    private void press(final Key key) {
        this.keysDown.add(key);
        if (key == Key.MODE) {
            this.modeDownSince = System.nanoTime();
            this.nextRepeat = this.modeDownSince + REPEAT_DELAY_NANOS;
        }
        this.watch.press(key);
    }

    private void release(final Key key) {
        this.keysDown.remove(key);
        if (key == Key.MODE) {
            this.modeDownSince = -1;
        }
        this.watch.release(key);
    }

    private void update(final long now) {
        if (this.modeDownSince >= 0 && this.watch.isSetting() && now >= this.nextRepeat) {
            this.watch.press(Key.MODE);
            this.nextRepeat = now + REPEAT_INTERVAL_NANOS;
        }
        this.watch.tick();
        this.view.show(this.watch.display(), now / BLINK_NANOS % 2 == 0);
        final var current = this.watch.settings();
        if (!current.equals(this.saved)) {
            this.settings.saveWatch(current);
            this.saved = current;
        }
    }
}
