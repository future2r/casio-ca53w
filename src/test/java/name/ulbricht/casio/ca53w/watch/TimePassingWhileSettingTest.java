package name.ulbricht.casio.ca53w.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;

/// The time goes on while it is set.
class TimePassingWhileSettingTest extends WatchTestBase {

    @Test
    void minutesPassingWhileSettingAreNotLost() {
        press(Key.ADJUST);
        pass(Duration.ofSeconds(30));
        assertDisplay("AM 10:59  05");
        press(Key.ADD, Key.ADJUST);
        assertEquals(START.plusSeconds(30), watch().now());
        press(Key.ADJUST);
        pass(Duration.ofMinutes(3));
        assertFalse(watch().isSetting());
        assertEquals(START.plusSeconds(210), watch().now());
    }

    @Test
    void minutesPassingBetweenTicksAreNotLost() {
        press(Key.ADJUST);
        clock().advance(Duration.ofMinutes(2));
        press(Key.ADJUST);
        assertEquals(START.plusMinutes(2), watch().now());
    }

    @Test
    void hourAndDatePassingWhileSettingAreNotLost() {
        clock().advance(Duration.ofHours(13).plusMinutes(1));
        press(Key.ADJUST);
        pass(Duration.ofMinutes(1));
        press(Key.ADJUST);
        assertEquals(LocalDateTime.of(2018, 7, 1, 0, 0, 35), watch().now());
    }

    @Test
    void minutesPassingLeaveAHalfEnteredHourAlone() {
        press(Key.ADJUST, Key.MODE, Key.DIGIT_0);
        pass(Duration.ofSeconds(30));
        assertDisplay("AM 00:59  05");
        press(Key.DIGIT_5, Key.ADJUST);
        assertDisplay("AM 5:59  05 SA");
    }

    @Test
    void hourPassingDoesNotDisturbTheMinutesBeingEntered() {
        press(Key.ADJUST, Key.MODE);
        type("105");
        pass(Duration.ofSeconds(30));
        type("5");
        press(Key.ADJUST);
        assertDisplay("AM 10:55  05 SA");
    }

    @Test
    void hourPassingDoesNotDisturbTheHourBeingEntered() {
        clock().advance(Duration.ofMinutes(-59));
        press(Key.ADJUST, Key.ADD, Key.MODE);
        type("1");
        pass(Duration.ofSeconds(30));
        type("005");
        press(Key.ADJUST);
        assertDisplay("10:05  05 SA");
    }

    @Test
    void hourPassingIsShownBeforeANumberIsEntered() {
        clock().advance(Duration.ofMinutes(1));
        press(Key.ADJUST, Key.MODE);
        pass(Duration.ofSeconds(30));
        assertDisplay("AM 11:00  05");
        type("11");
        press(Key.ADJUST);
        assertDisplay("AM 11:00  05 SA");
    }

    @Test
    void hourPassingAfterEnteringTheHourIsNotLost() {
        clock().advance(Duration.ofMinutes(1));
        press(Key.ADJUST, Key.MODE);
        type("11");
        pass(Duration.ofSeconds(30));
        press(Key.ADJUST);
        assertDisplay("PM 12:00  05 SA");
    }

    @Test
    void midnightPassingIsShownBeforeTheDateIsEntered() {
        clock().advance(Duration.ofHours(13).plusMinutes(1));
        press(Key.ADJUST);
        moveFromSecondsToDate();
        pass(Duration.ofSeconds(30));
        assertDisplay("18  07-01");
        type("180701");
        press(Key.ADJUST);
        assertEquals(LocalDateTime.of(2018, 7, 1, 0, 0, 5), watch().now());
    }

    @Test
    void midnightPassingDoesNotDisturbTheDateBeingEntered() {
        setTime("1159181231");
        press(Key.ADJUST, Key.POINT_PM);
        moveFromSecondsToDate();
        type("18");
        pass(Duration.ofSeconds(30));
        type("1231");
        press(Key.ADJUST);
        // The date entered and the midnight that has passed
        assertEquals(LocalDateTime.of(2019, 1, 1, 0, 0, 5), watch().now());
    }

    @Test
    void midnightPassingDoesNotDisturbTheDayBeingEntered() {
        setTime("1159180131");
        press(Key.ADJUST, Key.POINT_PM);
        moveFromSecondsToDate();
        type("1802");
        pass(Duration.ofSeconds(30));
        type("15");
        press(Key.ADJUST);
        assertEquals(LocalDateTime.of(2018, 2, 16, 0, 0, 5), watch().now());
    }

    @Test
    void clockSetBackWhileSettingIsFollowed() {
        press(Key.ADJUST);
        clock().advance(Duration.ofHours(-2));
        press(Key.ADJUST);
        assertEquals(START.minusHours(2), watch().now());
    }

    @Test
    void minutesPassingWhileSettingDoNotShiftTheDualTime() {
        press(Key.MODE, Key.MODE, Key.MODE, Key.ADJUST);
        pass(Duration.ofSeconds(30));
        press(Key.ADJUST);
        assertEquals(Duration.ZERO, watch().settings().dualOffset());
    }

    @Test
    void minutesPassingWhileSettingDoNotChangeTheAlarm() {
        press(Key.MODE, Key.MODE, Key.ADJUST);
        pass(Duration.ofMinutes(1));
        press(Key.ADJUST);
        assertEquals(LocalTime.of(7, 0), watch().settings().alarm());
    }
}
