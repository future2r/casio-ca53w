package name.ulbricht.casio.ca53w.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/// A watch with a clock that only moves when told, and helpers for the worked examples of the operation
/// guides: keys in, display out.
abstract class WatchTestBase {

    /// Saturday, 30 June 2018, 10:58:35 in the morning, as in the guide's pictures.
    static final LocalDateTime START = LocalDateTime.of(2018, 6, 30, 10, 58, 35);

    private final TestClock clock = new TestClock(START);
    private final RecordingBuzzer buzzer = new RecordingBuzzer();
    private Watch watch = new Watch(this.clock, this.buzzer, WatchSettings.initial(ZoneOffset.UTC));

    TestClock clock() {
        return this.clock;
    }

    RecordingBuzzer buzzer() {
        return this.buzzer;
    }

    Watch watch() {
        return this.watch;
    }

    /// Replaces the watch by a new one with saved settings.
    void restart(final WatchSettings settings) {
        this.watch = new Watch(this.clock, this.buzzer, settings);
    }

    /// Presses and releases keys one after the other.
    void press(final Key... keys) {
        for (final var key : keys) {
            this.watch.press(key);
            this.watch.release(key);
        }
    }

    /// Presses and releases digit keys.
    void type(final String digits) {
        for (final var digit : digits.toCharArray()) {
            press(Key.values()[digit - '0']);
        }
    }

    /// Lets time pass, with a tick every second.
    void pass(final Duration duration) {
        var left = duration;
        while (left.isPositive()) {
            final var step = left.compareTo(Duration.ofSeconds(1)) < 0 ? left : Duration.ofSeconds(1);
            this.clock.advance(step);
            this.watch.tick();
            left = left.minus(step);
        }
    }

    void assertDisplay(final String expected) {
        assertEquals(expected, this.watch.display().text());
    }

    /// Checks the blinking cells, given as `x` in a string of eight cells.
    void assertBlinking(final String expected) {
        final var display = this.watch.display();
        final var actual = new StringBuilder();
        for (var cell = 0; cell < Display.CELLS; cell++) {
            actual.append(display.blinks(cell) ? 'x' : '_');
        }
        assertEquals(expected, actual.toString());
    }

    /// Sets the time, starting in the time mode, with digits for hour and minute and optionally the date.
    void setTime(final String digits) {
        press(Key.ADJUST, Key.MODE);
        type(digits);
        press(Key.ADJUST);
    }

    /// Moves from the seconds, where setting starts, to the first digit of the year.
    void moveFromSecondsToDate() {
        for (var i = 0; i < 5; i++) {
            press(Key.MODE);
        }
    }
}
