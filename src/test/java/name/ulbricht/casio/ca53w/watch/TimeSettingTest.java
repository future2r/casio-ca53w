package name.ulbricht.casio.ca53w.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

/// Setting the time and the calendar.
class TimeSettingTest extends WatchTestBase {

    @Test
    void setTimeAndCalendarJapaneseGuide() {
        // 8 November 2018, 10:06 in the evening
        press(Key.ADJUST);
        assertDisplay("AM 10:58  35");
        assertBlinking("______xx");
        press(Key.MODE);
        assertDisplay("AM 10:58  35");
        assertBlinking("x_______");
        press(Key.POINT_PM);
        assertDisplay("PM 10:58  35");
        type("1006");
        // After the minutes the calendar is set
        assertDisplay("18  06-30");
        assertBlinking("x_______");
        type("18");
        assertBlinking("____x___");
        type("1108");
        pass(Duration.ofSeconds(5));
        assertDisplay("PM 10:06  40");
        assertBlinking("______xx");
        press(Key.ADJUST);
        assertFalse(watch().isSetting());
        assertDisplay("PM 10:06  40 TH");
        assertEquals(LocalDateTime.of(2018, 11, 8, 22, 6, 40), watch().now());
    }

    @Test
    void wrongDigitIsCorrectedByMovingBack() {
        press(Key.ADJUST, Key.MODE);
        type("11");
        // Around through the date and the seconds back to the hour tens
        for (var i = 0; i < 9; i++) {
            press(Key.MODE);
        }
        assertBlinking("x_______");
        type("09");
        press(Key.ADJUST);
        assertDisplay("AM 9:58  35 SA");
    }

    @Test
    void meridiemCanFollowTheMinutes() {
        press(Key.ADJUST, Key.MODE);
        type("1058");
        assertDisplay("18  06-30");
        press(Key.POINT_PM, Key.ADJUST);
        assertDisplay("PM 10:58  35 SA");
    }

    @Test
    void secondsBelowThirtyAreDropped() {
        clock().advance(Duration.ofSeconds(-15));
        press(Key.ADJUST, Key.DIGIT_0);
        assertDisplay("AM 10:58  00");
        pass(Duration.ofSeconds(3));
        press(Key.ADJUST);
        assertDisplay("AM 10:58  03 SA");
    }

    @Test
    void secondsFromThirtyRoundUp() {
        press(Key.ADJUST, Key.DIGIT_0);
        assertDisplay("AM 10:59  00");
        press(Key.ADJUST);
        assertEquals(LocalDateTime.of(2018, 6, 30, 10, 59), watch().now());
    }

    @Test
    void resettingTheSecondsKeepsTheEnteredValues() {
        press(Key.ADJUST, Key.MODE, Key.POINT_PM);
        type("1059181231");
        press(Key.DIGIT_0);
        // 35 seconds round up, here to the next hour
        assertDisplay("PM 11:00  00");
        press(Key.ADJUST);
        assertEquals(LocalDateTime.of(2018, 12, 31, 23, 0), watch().now());
    }

    @Test
    void otherDigitsDoNotChangeTheSeconds() {
        press(Key.ADJUST);
        type("5");
        assertDisplay("AM 10:58  35");
        assertBlinking("______xx");
    }

    @Test
    void switchBetween12And24Hours() {
        pass(Duration.ofHours(12));
        press(Key.ADJUST, Key.ADD);
        assertDisplay("22:58  35");
        press(Key.ADJUST);
        assertDisplay("22:58  35 SA");
        assertTrue(watch().settings().hour24());
        press(Key.ADJUST, Key.ADD, Key.ADJUST);
        assertDisplay("PM 10:58  35 SA");
    }

    @Test
    void switchingTheFormatUsesTheHourEntered() {
        pass(Duration.ofHours(12));
        press(Key.ADJUST, Key.ADD, Key.MODE);
        type("0805180630");
        assertDisplay("08:05  35");
        press(Key.ADD);
        assertDisplay("AM 08:05  35");
    }

    @Test
    void hoursInThe24HourFormat() {
        press(Key.ADJUST, Key.ADD, Key.MODE);
        type("0005");
        press(Key.ADJUST);
        assertDisplay("0:05  35 SA");
    }

    @Test
    void invalidTimesAreCorrected() {
        setTime("1375");
        assertDisplay("AM 12:59  35 SA");
        setTime("0030");
        assertDisplay("AM 12:30  35 SA");
        press(Key.ADJUST, Key.ADD, Key.ADJUST);
        setTime("2975");
        assertDisplay("23:59  35 SA");
    }

    @Test
    void invalidDatesAreCorrected() {
        press(Key.ADJUST);
        moveFromSecondsToDate();
        type("240230");
        press(Key.ADJUST);
        assertEquals(LocalDateTime.of(2024, 2, 29, 10, 58, 35), watch().now());
    }

    @Test
    void invalidMonthsAreCorrected() {
        setTime("1058180015");
        assertEquals(LocalDateTime.of(2018, 1, 15, 10, 58, 35), watch().now());
        setTime("1058181315");
        assertEquals(LocalDateTime.of(2018, 12, 15, 10, 58, 35), watch().now());
    }

    @Test
    void calendarEndsIn2099() {
        press(Key.ADJUST);
        moveFromSecondsToDate();
        type("991231");
        press(Key.ADJUST, Key.ADJUST, Key.MODE);
        type("1159");
        press(Key.POINT_PM, Key.ADJUST);
        assertDisplay("PM 11:59  35 TH");
        pass(Duration.ofSeconds(25));
        assertDisplay("AM 12:00  00 FR");
        watch().press(Key.DIVIDE);
        assertDisplay("00   1- 1 FR");
    }
}
