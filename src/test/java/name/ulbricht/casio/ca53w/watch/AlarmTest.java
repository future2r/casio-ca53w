package name.ulbricht.casio.ca53w.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.Test;

/// The daily alarm, its sound check and the hourly time signal.
class AlarmTest extends WatchTestBase {

    /// Sets the alarm, starting in the time mode; the watch stays in the alarm mode.
    private void setAlarm(final String digits) {
        press(Key.MODE, Key.MODE, Key.ADJUST);
        type(digits);
        press(Key.ADJUST);
    }

    private void roundUpToElevenOClock() {
        pass(Duration.ofSeconds(80));
        clock().advance(Duration.ofMillis(10));
        press(Key.ADJUST, Key.DIGIT_0);
        clock().advance(Duration.ofMillis(10));
        watch().tick();
        assertEquals(LocalTime.of(11, 0, 0, 10_000_000), watch().now().toLocalTime());
        assertEquals(List.of(), buzzer().take());
    }

    @Test
    void setAlarmJapaneseGuide() {
        // 9:05 in the evening
        press(Key.MODE, Key.MODE);
        assertDisplay("AM 7:00 AL");
        press(Key.ADJUST);
        assertDisplay("AM 07:00 AL");
        assertBlinking("x_______");
        type("0905");
        assertDisplay("AM 09:05 AL");
        assertBlinking("x_______");
        press(Key.POINT_PM);
        assertDisplay("PM 09:05 AL");
        press(Key.ADJUST);
        assertDisplay("PM ALARM 9:05 AL");
        assertEquals(LocalTime.of(21, 5), watch().settings().alarm());
    }

    @Test
    void alarmAndTimeSignalAreSwitched() {
        press(Key.MODE, Key.MODE, Key.DIGIT_4);
        assertDisplay("AM ALARM 7:00 AL");
        press(Key.MULTIPLY);
        assertDisplay("AM ALARM SIGNAL 7:00 AL");
        press(Key.DIGIT_4, Key.MULTIPLY);
        assertDisplay("AM 7:00 AL");
    }

    @Test
    void alarmSoundsTwentySeconds() {
        setAlarm("1059");
        pass(Duration.ofSeconds(24));
        assertEquals(List.of(), buzzer().take());
        pass(Duration.ofSeconds(1));
        assertEquals(List.of("alarm on"), buzzer().take());
        pass(Duration.ofSeconds(19));
        assertEquals(List.of(), buzzer().take());
        pass(Duration.ofSeconds(1));
        assertEquals(List.of("alarm off"), buzzer().take());
    }

    @Test
    void anyKeyStopsTheAlarm() {
        setAlarm("1059");
        pass(Duration.ofSeconds(30));
        buzzer().take();
        press(Key.MODE);
        assertEquals(List.of("alarm off"), buzzer().take());
        assertEquals(Mode.ALARM, watch().mode());
    }

    @Test
    void keyThatStopsTheAlarmDoesNothingWhileHeld() {
        setAlarm("1059");
        press(Key.MODE);
        pass(Duration.ofSeconds(30));
        watch().press(Key.DIVIDE);
        assertDisplay("AM ALARM 10:59  05 SA");
    }

    @Test
    void endOfSettingDoesNotMissTheAlarm() {
        setAlarm("1059");
        press(Key.MODE, Key.ADJUST);
        pass(Duration.ofSeconds(24));
        // Setting ends after the minute has begun, but before the next tick
        clock().advance(Duration.ofSeconds(1));
        press(Key.ADJUST);
        watch().tick();
        assertEquals(List.of("alarm on"), buzzer().take());
    }

    @Test
    void noAlarmForSkippedTime() {
        setAlarm("1100");
        watch().tick();
        clock().advance(Duration.ofSeconds(100));
        watch().tick();
        assertEquals(List.of(), buzzer().take());
    }

    @Test
    void roundingUpTheSecondsTriggersNoAlarm() {
        setAlarm("1100");
        press(Key.MODE);
        roundUpToElevenOClock();
    }

    @Test
    void clockSetBackEndsTheAlarm() {
        setAlarm("1059");
        pass(Duration.ofSeconds(26));
        buzzer().take();
        clock().advance(Duration.ofHours(-1));
        watch().tick();
        assertEquals(List.of("alarm off"), buzzer().take());
    }

    @Test
    void monitorAlarmWhileZeroAndPlusAreHeld() {
        press(Key.MODE, Key.MODE);
        buzzer().take();
        watch().press(Key.DIGIT_0);
        watch().press(Key.ADD);
        assertEquals(List.of("alarm on"), buzzer().take());
        watch().release(Key.ADD);
        assertEquals(List.of("alarm off"), buzzer().take());
        watch().release(Key.DIGIT_0);
    }

    @Test
    void noSoundCheckWhileSetting() {
        press(Key.MODE, Key.MODE, Key.ADJUST);
        watch().press(Key.DIGIT_0);
        watch().press(Key.ADD);
        assertEquals(List.of(), buzzer().take());
    }

    @Test
    void endOfTheSoundCheckEndsAStartedAlarm() {
        setAlarm("1059");
        watch().press(Key.DIGIT_0);
        watch().press(Key.ADD);
        pass(Duration.ofSeconds(26));
        watch().release(Key.ADD);
        watch().release(Key.DIGIT_0);
        press(Key.MODE);
        assertEquals(Mode.TIME, watch().mode());
    }

    @Test
    void hourlyTimeSignal() {
        press(Key.MODE, Key.MODE, Key.MULTIPLY);
        pass(Duration.ofMinutes(1));
        assertEquals(List.of(), buzzer().take());
        pass(Duration.ofMinutes(1));
        assertEquals(List.of("signal"), buzzer().take());
    }

    @Test
    void noSignalForSkippedTime() {
        press(Key.MODE, Key.MODE, Key.MULTIPLY);
        watch().tick();
        // Into the minute of the full hour
        clock().advance(Duration.ofSeconds(100));
        watch().tick();
        assertEquals(List.of(), buzzer().take());
    }

    @Test
    void roundingUpTheSecondsTriggersNoSignal() {
        press(Key.MODE, Key.MODE, Key.MULTIPLY, Key.MODE);
        roundUpToElevenOClock();
    }

    @Test
    void alarmReplacesTheTimeSignal() {
        press(Key.MODE, Key.MODE, Key.MULTIPLY, Key.ADJUST);
        type("1100");
        press(Key.ADJUST);
        pass(Duration.ofSeconds(90));
        assertEquals(List.of("alarm on"), buzzer().take());
    }
}
