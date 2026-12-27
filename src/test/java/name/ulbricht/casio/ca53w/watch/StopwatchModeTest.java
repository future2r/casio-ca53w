package name.ulbricht.casio.ca53w.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;

/// The stopwatch mode.
class StopwatchModeTest extends WatchTestBase {

    /// Switches to the stopwatch and forgets the sounds so far.
    private void toStopwatch() {
        while (watch().mode() != Mode.STOPWATCH) {
            press(Key.MODE);
        }
        buzzer().take();
    }

    @Test
    void normalStopwatchMeasurement() {
        toStopwatch();
        press(Key.ADD);
        pass(Duration.ofHours(2).plusMinutes(35).plusSeconds(10).plusMillis(480));
        assertDisplay("35:10  48 ST");
        watch().press(Key.DIVIDE);
        assertDisplay("02");
        watch().release(Key.DIVIDE);
        press(Key.ADD);
        pass(Duration.ofSeconds(5));
        assertDisplay("35:10  48 ST");
        press(Key.ADD);
        pass(Duration.ofSeconds(1));
        assertDisplay("35:11  48 ST");
        press(Key.ADD, Key.DIGIT_0);
        assertDisplay("00:00  00 ST");
    }

    @Test
    void lapTime() {
        toStopwatch();
        press(Key.ADD);
        pass(Duration.ofSeconds(10));
        press(Key.DIGIT_0);
        pass(Duration.ofSeconds(5));
        assertDisplay("00:10  00 LA");
        press(Key.DIGIT_0);
        assertDisplay("00:15  00 ST");
        press(Key.ADD, Key.DIGIT_0);
        assertDisplay("00:00  00 ST");
    }

    @Test
    void twoFinishes() {
        toStopwatch();
        press(Key.ADD);
        pass(Duration.ofSeconds(10));
        press(Key.DIGIT_0);
        pass(Duration.ofSeconds(2));
        press(Key.ADD);
        assertDisplay("00:10  00 LA");
        press(Key.DIGIT_0);
        assertDisplay("00:12  00 ST");
        press(Key.DIGIT_0);
        assertDisplay("00:00  00 ST");
    }

    @Test
    void leavingTheStopwatchReleasesTheLap() {
        toStopwatch();
        press(Key.ADD, Key.DIGIT_0);
        assertDisplay("00:00  00 LA");
        press(Key.MODE);
        toStopwatch();
        assertDisplay("00:00  00 ST");
    }

    @Test
    void stopwatchRunsInOtherModes() {
        toStopwatch();
        press(Key.ADD, Key.MODE);
        pass(Duration.ofMinutes(1));
        press(Key.MODE, Key.MODE, Key.MODE, Key.MODE);
        assertDisplay("01:00  00 ST");
    }

    @Test
    void stopwatchStartsAgainAfter24Hours() {
        toStopwatch();
        press(Key.ADD);
        clock().advance(Duration.ofDays(1).minusMillis(10));
        assertDisplay("59:59  99 ST");
        watch().press(Key.DIVIDE);
        assertDisplay("23");
        clock().advance(Duration.ofMillis(10));
        assertDisplay("00");
        watch().release(Key.DIVIDE);
        assertDisplay("00:00  00 ST");
    }

    @Test
    void stopwatchIsNeverNegativeWhenTheClockIsSetBack() {
        toStopwatch();
        press(Key.ADD);
        clock().advance(Duration.ofSeconds(-3670));
        assertDisplay("00:00  00 ST");
        press(Key.ADD);
        assertDisplay("00:00  00 ST");
    }

    @Test
    void stopwatchKeysAlwaysBeep() {
        press(Key.MODE, Key.ADJUST);
        assertFalse(watch().settings().keyTone());
        toStopwatch();
        press(Key.ADD, Key.DIGIT_0, Key.ADD, Key.DIGIT_0, Key.MODE);
        assertEquals(4, buzzer().clicks());
    }

    @Test
    void stopwatchBeepsEveryTenMinutes() {
        toStopwatch();
        press(Key.ADD);
        pass(Duration.ofMinutes(10).minusSeconds(1));
        assertEquals(List.of(), buzzer().take());
        pass(Duration.ofSeconds(1));
        assertEquals(List.of("elapsed"), buzzer().take());
    }

    @Test
    void noStopwatchBeepInOtherModes() {
        toStopwatch();
        press(Key.ADD, Key.MODE);
        pass(Duration.ofMinutes(11));
        assertEquals(List.of(), buzzer().take());
    }

    @Test
    void noStopwatchBeepForSkippedTime() {
        toStopwatch();
        press(Key.ADD);
        watch().tick();
        clock().advance(Duration.ofMinutes(30));
        watch().tick();
        assertEquals(List.of(), buzzer().take());
        assertDisplay("30:00  00 ST");
    }
}
