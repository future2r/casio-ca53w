package name.ulbricht.casio.ca53w;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import javafx.event.EventType;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;

import org.junit.jupiter.api.Test;

import name.ulbricht.casio.ca53w.watch.Buzzer;
import name.ulbricht.casio.ca53w.watch.Key;
import name.ulbricht.casio.ca53w.watch.Mode;
import name.ulbricht.casio.ca53w.watch.Watch;
import name.ulbricht.casio.ca53w.watch.WatchSettings;

/// Keys of the mouse and the PC keyboard on their way to the watch.
class KeyInputTest {

    /// Records when the alarm sound is switched.
    private static final class AlarmRecorder implements Buzzer {

        private final List<Boolean> alarms = new ArrayList<>();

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
            this.alarms.add(on);
        }
    }

    private final AlarmRecorder buzzer = new AlarmRecorder();
    private Instant now = Instant.parse("2018-06-30T10:58:35Z");
    private Watch watch = new Watch(() -> this.now, this.buzzer, WatchSettings.initial(ZoneOffset.UTC));
    private final EnumSet<Key> shown = EnumSet.noneOf(Key.class);
    /// Negative, as [System#nanoTime()] may be.
    private long nanos = -5_000_000_000L;
    private KeyInput input = new KeyInput(this.watch, this::show, () -> this.nanos);

    private void show(final Key key, final boolean pressed) {
        if (pressed) {
            this.shown.add(key);
        } else {
            this.shown.remove(key);
        }
    }

    private static KeyEvent event(final EventType<KeyEvent> type, final KeyCode code) {
        return new KeyEvent(type, "", "", code, false, false, false, false);
    }

    private void down(final KeyCode code) {
        this.input.keyPressed(event(KeyEvent.KEY_PRESSED, code));
    }

    private void up(final KeyCode code) {
        this.input.keyReleased(event(KeyEvent.KEY_RELEASED, code));
    }

    @Test
    void repeatedPcKeyPressesTheKeyOnce() {
        down(KeyCode.M);
        down(KeyCode.M);
        assertEquals(Mode.CALCULATOR, this.watch.mode());
        assertEquals(EnumSet.of(Key.MODE), this.shown);
        up(KeyCode.M);
        assertTrue(this.shown.isEmpty());
        down(KeyCode.M);
        assertEquals(Mode.ALARM, this.watch.mode());
    }

    @Test
    void keyCombinationsAreLeftToTheSystem() {
        for (final var modifier : List.of(KeyCode.CONTROL, KeyCode.ALT, KeyCode.META)) {
            final var event = new KeyEvent(KeyEvent.KEY_PRESSED, "", "", KeyCode.SPACE, false,
                    modifier == KeyCode.CONTROL, modifier == KeyCode.ALT, modifier == KeyCode.META);
            this.input.keyPressed(event);
            assertFalse(this.watch.isSetting());
            assertFalse(event.isConsumed());
        }
    }

    @Test
    void releaseAllEndsTheSoundCheck() {
        for (var i = 0; i < 2; i++) {
            down(KeyCode.M);
            up(KeyCode.M);
        }
        down(KeyCode.NUMPAD0);
        down(KeyCode.ADD);
        assertEquals(List.of(true), this.buzzer.alarms);
        this.input.releaseAll();
        assertEquals(List.of(true, false), this.buzzer.alarms);
        assertTrue(this.shown.isEmpty());
        // The next press works again
        down(KeyCode.ADD);
        assertEquals(EnumSet.of(Key.ADD), this.shown);
    }

    @Test
    void heldModeKeyRepeatsWhileSetting() {
        this.input.press(Key.ADJUST);
        this.input.release(Key.ADJUST);
        this.input.press(Key.MODE);
        assertEquals(0b0000_0001, this.watch.display().blinking());
        this.nanos += KeyInput.REPEAT_DELAY_NANOS - 1;
        this.input.repeat();
        assertEquals(0b0000_0001, this.watch.display().blinking());
        this.nanos++;
        this.input.repeat();
        assertEquals(0b0000_0010, this.watch.display().blinking());
        this.input.repeat();
        assertEquals(0b0000_0010, this.watch.display().blinking());
        this.nanos += KeyInput.REPEAT_INTERVAL_NANOS;
        this.input.repeat();
        assertEquals(0b0000_0100, this.watch.display().blinking());
        this.input.release(Key.MODE);
        this.nanos += KeyInput.REPEAT_DELAY_NANOS;
        this.input.repeat();
        assertEquals(0b0000_0100, this.watch.display().blinking());
    }

    @Test
    void heldModeKeyDoesNotStopTheAlarm() {
        this.watch = new Watch(() -> this.now, this.buzzer, new WatchSettings(Duration.ZERO, false,
                LocalTime.of(10, 59), true, false, Duration.ZERO, true));
        this.input = new KeyInput(this.watch, this::show, () -> this.nanos);
        this.input.press(Key.ADJUST);
        this.input.press(Key.MODE);
        this.watch.tick();
        this.now = this.now.plusSeconds(24);
        this.watch.tick();
        this.now = this.now.plusSeconds(1);
        this.watch.tick();
        this.nanos += KeyInput.REPEAT_DELAY_NANOS;
        this.input.repeat();
        assertTrue(this.watch.isAlarmSounding());
        assertEquals(List.of(true), this.buzzer.alarms);
        // A new press stops the alarm and nothing else, however long it lasts
        this.input.release(Key.MODE);
        this.input.press(Key.MODE);
        assertFalse(this.watch.isAlarmSounding());
        this.nanos += KeyInput.REPEAT_DELAY_NANOS;
        this.input.repeat();
        assertEquals(0b0000_0001, this.watch.display().blinking());
    }

    @Test
    void heldModeKeyDoesNotRepeatOtherwise() {
        this.input.press(Key.MODE);
        this.nanos += KeyInput.REPEAT_DELAY_NANOS;
        this.input.repeat();
        assertEquals(Mode.CALCULATOR, this.watch.mode());
    }
}
