package name.ulbricht.casio.ca53w.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.Duration;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;

/// The automatic return to the time after three minutes without input.
class AutoReturnTest extends WatchTestBase {

    @Test
    void calculatorReturnsToTheTimeAfterThreeMinutes() {
        press(Key.MODE);
        press(Key.DIGIT_5);
        pass(Duration.ofMinutes(3).minusSeconds(1));
        assertEquals(Mode.CALCULATOR, watch().mode());
        pass(Duration.ofSeconds(1));
        assertEquals(Mode.TIME, watch().mode());
        // Nothing was done since the return
        press(Key.MODE, Key.MODE, Key.MODE);
        assertEquals(Mode.ALARM, watch().mode());
    }

    @Test
    void everyKeyRestartsTheThreeMinutes() {
        press(Key.MODE);
        pass(Duration.ofMinutes(2));
        press(Key.DIGIT_5);
        pass(Duration.ofMinutes(2));
        assertEquals(Mode.CALCULATOR, watch().mode());
        pass(Duration.ofMinutes(1));
        assertEquals(Mode.TIME, watch().mode());
    }

    @Test
    void alarmModeReturnsToTheTimeAfterThreeMinutes() {
        press(Key.MODE, Key.MODE);
        pass(Duration.ofMinutes(3));
        assertEquals(Mode.TIME, watch().mode());
    }

    @Test
    void settingReturnsToTheTimeAfterThreeMinutes() {
        press(Key.MODE, Key.MODE, Key.MODE, Key.ADJUST);
        type("0158");
        pass(Duration.ofMinutes(3));
        assertEquals(Mode.TIME, watch().mode());
        assertFalse(watch().isSetting());
        // The values entered are dropped
        assertEquals(Duration.ZERO, watch().settings().dualOffset());
    }

    @Test
    void returnFromTheAlarmSettingLeavesTheAlarmOff() {
        press(Key.MODE, Key.MODE, Key.ADJUST);
        type("0830");
        pass(Duration.ofMinutes(3));
        assertEquals(Mode.TIME, watch().mode());
        assertFalse(watch().settings().alarmOn());
        assertEquals(LocalTime.of(7, 0), watch().settings().alarm());
    }

    @Test
    void dualTimeAndStopwatchStay() {
        press(Key.MODE, Key.MODE, Key.MODE);
        pass(Duration.ofMinutes(10));
        assertEquals(Mode.DUAL_TIME, watch().mode());
        press(Key.MODE);
        pass(Duration.ofMinutes(10));
        assertEquals(Mode.STOPWATCH, watch().mode());
    }

    @Test
    void clockSetBackDoesNotPutOffTheReturnToTheTime() {
        press(Key.MODE);
        clock().advance(Duration.ofHours(-1));
        watch().tick();
        pass(Duration.ofMinutes(3));
        assertEquals(Mode.TIME, watch().mode());
    }
}
