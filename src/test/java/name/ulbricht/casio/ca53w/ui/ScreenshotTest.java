package name.ulbricht.casio.ca53w.ui;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import javax.imageio.ImageIO;

import javafx.application.Platform;
import javafx.scene.SnapshotParameters;
import javafx.scene.paint.Color;
import javafx.scene.transform.Transform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;

import name.ulbricht.casio.ca53w.watch.Buzzer;
import name.ulbricht.casio.ca53w.watch.Key;
import name.ulbricht.casio.ca53w.watch.Watch;
import name.ulbricht.casio.ca53w.watch.WatchSettings;

/// Renders the watch into PNG files without opening a window:
///
/// - `mvnw test -Dtest=ScreenshotTest -Dshots=<dir>`: every mode, for visual checks.
/// - `mvnw test -Dtest=ScreenshotTest -Dscreenshot=docs/screenshot.png`: the picture at the top of
///   `README.md`.
class ScreenshotTest {

    /// Pixels per unit of the pictures.
    private static final double SCALE = 2;

    /// A step of work on the JavaFX application thread that may throw.
    @FunctionalInterface
    private interface FxWork {
        void run() throws Exception;
    }

    private static boolean fxStarted;

    private Instant now = LocalDateTime.of(2018, 6, 30, 22, 58, 50).toInstant(ZoneOffset.UTC);
    private Watch watch;
    private WatchView view;

    @Test
    @EnabledIfSystemProperty(named = "screenshot", matches = ".+")
    void renderReadmeScreenshot() throws Exception {
        final var file = Path.of(System.getProperty("screenshot")).toAbsolutePath();
        Files.createDirectories(file.getParent());
        // Like the product photo: Sunday, 10:58:50 in the evening, alarm and time signal on
        this.now = LocalDateTime.of(2018, 7, 1, 22, 58, 50).toInstant(ZoneOffset.UTC);
        onFxThread(() -> {
            createWatch();
            press(Key.MODE, Key.MODE, Key.DIGIT_4, Key.MULTIPLY, Key.MODE);
            shoot(file, true);
        });
    }

    @Test
    @EnabledIfSystemProperty(named = "shots", matches = ".+")
    void renderModes() throws Exception {
        final var dir = Path.of(System.getProperty("shots"));
        Files.createDirectories(dir);
        onFxThread(() -> shootAll(dir));
    }

    /// Runs work on the JavaFX application thread, starting the toolkit once, and waits for it.
    private static void onFxThread(final FxWork work) throws Exception {
        synchronized (ScreenshotTest.class) {
            if (!fxStarted) {
                final var started = new CompletableFuture<Void>();
                Platform.startup(() -> started.complete(null));
                started.get(10, TimeUnit.SECONDS);
                fxStarted = true;
            }
        }
        final var done = new CompletableFuture<Void>();
        Platform.runLater(() -> {
            try {
                work.run();
                done.complete(null);
            } catch (final Exception e) {
                done.completeExceptionally(e);
            }
        });
        done.get(60, TimeUnit.SECONDS);
    }

    private void createWatch() {
        this.watch = new Watch(() -> this.now, silent(), WatchSettings.initial(ZoneOffset.UTC));
        this.view = new WatchView(key -> { }, key -> { });
    }

    private void shootAll(final Path dir) throws IOException {
        createWatch();
        press(Key.MODE, Key.MODE, Key.DIGIT_4, Key.MULTIPLY, Key.MODE);
        shoot(dir.resolve("time.png"), true);
        this.watch.press(Key.DIVIDE);
        shoot(dir.resolve("calendar.png"), true);
        this.watch.release(Key.DIVIDE);
        press(Key.MODE, Key.DIGIT_4, Key.DIGIT_5, Key.MULTIPLY, Key.MULTIPLY, Key.DIGIT_2, Key.POINT_PM,
                Key.DIGIT_3, Key.EQUALS);
        shoot(dir.resolve("calculator.png"), true);
        // Clear, back to the time, and into the calculator again
        press(Key.MODE, Key.MODE, Key.MODE);
        press(Key.DIGIT_9, Key.DIGIT_9, Key.DIGIT_9, Key.DIGIT_9, Key.DIGIT_9, Key.DIGIT_9, Key.DIGIT_9,
                Key.DIGIT_9, Key.ADD, Key.DIGIT_1, Key.EQUALS);
        shoot(dir.resolve("calculator-error.png"), true);
        // Release the error, clear, back to the time, then on to the alarm
        press(Key.MODE, Key.MODE, Key.MODE, Key.MODE, Key.MODE, Key.ADJUST, Key.DIGIT_0, Key.DIGIT_9);
        shoot(dir.resolve("alarm-setting.png"), true);
        shoot(dir.resolve("alarm-setting-blink.png"), false);
        press(Key.ADJUST, Key.MODE, Key.MODE, Key.MODE, Key.MODE);
        shoot(dir.resolve("dual-time.png"), true);
        press(Key.MODE, Key.ADD);
        this.now = this.now.plus(Duration.ofMinutes(35).plusSeconds(10).plusMillis(480));
        press(Key.DIGIT_0);
        shoot(dir.resolve("stopwatch-lap.png"), true);
    }

    private void press(final Key... keys) {
        for (final var key : keys) {
            this.watch.press(key);
            this.watch.release(key);
        }
    }

    private void shoot(final Path file, final boolean blinkOn) throws IOException {
        this.view.show(this.watch.display(), blinkOn);
        final var params = new SnapshotParameters();
        params.setFill(Color.web("#1b1b1c"));
        params.setTransform(Transform.scale(SCALE, SCALE));
        final var image = this.view.snapshot(params, null);
        final var width = (int) image.getWidth();
        final var height = (int) image.getHeight();
        final var reader = image.getPixelReader();
        final var out = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        for (var y = 0; y < height; y++) {
            for (var x = 0; x < width; x++) {
                out.setRGB(x, y, reader.getArgb(x, y));
            }
        }
        ImageIO.write(out, "png", file.toFile());
    }

    private static Buzzer silent() {
        return new Buzzer() {
            @Override
            public void click() {
            }

            @Override
            public void signal() {
            }

            @Override
            public void elapsed() {
            }

            @Override
            public void alarm(final boolean on) {
            }
        };
    }
}
