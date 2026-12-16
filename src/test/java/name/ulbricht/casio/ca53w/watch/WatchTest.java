package name.ulbricht.casio.ca53w.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;

/// The watch, with the worked examples of the operation guides: keys in, display out.
class WatchTest {

    /// A clock that only moves when told.
    private static final class TestClock implements InstantSource {

        private Instant now;

        TestClock(final LocalDateTime start) {
            this.now = start.toInstant(ZoneOffset.UTC);
        }

        @Override
        public Instant instant() {
            return this.now;
        }

        void advance(final Duration duration) {
            this.now = this.now.plus(duration);
        }
    }

    /// Records the sounds.
    private static final class RecordingBuzzer implements Buzzer {

        private final List<String> sounds = new ArrayList<>();

        @Override
        public void click() {
            this.sounds.add("click");
        }

        @Override
        public void signal() {
            this.sounds.add("signal");
        }

        @Override
        public void elapsed() {
            this.sounds.add("elapsed");
        }

        @Override
        public void alarm(final boolean on) {
            this.sounds.add(on ? "alarm on" : "alarm off");
        }

        /// Returns the sounds other than clicks and forgets all.
        List<String> take() {
            final var result = this.sounds.stream().filter(sound -> !sound.equals("click")).toList();
            this.sounds.clear();
            return result;
        }

        /// Counts the clicks and forgets all.
        long clicks() {
            final var result = this.sounds.stream().filter(sound -> sound.equals("click")).count();
            this.sounds.clear();
            return result;
        }
    }

    /// Saturday, 30 June 2018, 10:58:35 in the morning, as in the guide's pictures.
    private static final LocalDateTime START = LocalDateTime.of(2018, 6, 30, 10, 58, 35);

    private final TestClock clock = new TestClock(START);
    private final RecordingBuzzer buzzer = new RecordingBuzzer();
    private Watch watch = new Watch(this.clock, this.buzzer, WatchSettings.initial(ZoneOffset.UTC));

    /// Presses and releases keys one after the other.
    private void press(final Key... keys) {
        for (final var key : keys) {
            this.watch.press(key);
            this.watch.release(key);
        }
    }

    /// Presses and releases digit keys.
    private void type(final String digits) {
        for (final var digit : digits.toCharArray()) {
            press(Key.values()[digit - '0']);
        }
    }

    /// Lets time pass, with a tick every second.
    private void pass(final Duration duration) {
        var left = duration;
        while (left.isPositive()) {
            final var step = left.compareTo(Duration.ofSeconds(1)) < 0 ? left : Duration.ofSeconds(1);
            this.clock.advance(step);
            this.watch.tick();
            left = left.minus(step);
        }
    }

    private void assertDisplay(final String expected) {
        assertEquals(expected, this.watch.display().text());
    }

    /// Checks the blinking cells, given as `x` in a string of eight cells.
    private void assertBlinking(final String expected) {
        final var display = this.watch.display();
        final var actual = new StringBuilder();
        for (var cell = 0; cell < Display.CELLS; cell++) {
            actual.append(display.blinks(cell) ? 'x' : '_');
        }
        assertEquals(expected, actual.toString());
    }

    @Test
    void showsTimeAndDayOfWeek() {
        assertDisplay("AM 10:58  35 SA");
        pass(Duration.ofHours(2));
        assertDisplay("PM 12:58  35 SA");
    }

    @Test
    void modeKeyCyclesThroughTheModes() {
        assertEquals(Mode.TIME, this.watch.mode());
        press(Key.MODE);
        assertEquals(Mode.CALCULATOR, this.watch.mode());
        assertDisplay("0.");
        press(Key.MODE);
        assertEquals(Mode.ALARM, this.watch.mode());
        assertDisplay("AM 7:00 AL");
        press(Key.MODE);
        assertEquals(Mode.DUAL_TIME, this.watch.mode());
        assertDisplay("AM 10:58  35 DT");
        press(Key.MODE);
        assertEquals(Mode.STOPWATCH, this.watch.mode());
        assertDisplay("00:00  00 ST");
        press(Key.MODE);
        assertEquals(Mode.TIME, this.watch.mode());
    }

    @Test
    void calendarWhileDivideIsHeld() {
        this.watch.press(Key.DIVIDE);
        assertDisplay("18   6-30 SA");
        this.watch.release(Key.DIVIDE);
        assertDisplay("AM 10:58  35 SA");
    }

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
        assertFalse(this.watch.isSetting());
        assertDisplay("PM 10:06  40 TH");
        assertEquals(LocalDateTime.of(2018, 11, 8, 22, 6, 40), this.watch.now());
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
    void secondsBelowThirtyAreDropped() {
        this.clock.advance(Duration.ofSeconds(-15));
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
        assertEquals(LocalDateTime.of(2018, 6, 30, 10, 59), this.watch.now());
    }

    @Test
    void resettingTheSecondsKeepsTheEnteredValues() {
        press(Key.ADJUST, Key.MODE, Key.POINT_PM);
        type("1059181231");
        press(Key.DIGIT_0);
        // 35 seconds round up, here to the next hour
        assertDisplay("PM 11:00  00");
        press(Key.ADJUST);
        assertEquals(LocalDateTime.of(2018, 12, 31, 23, 0), this.watch.now());
    }

    @Test
    void minutesPassingWhileSettingAreNotLost() {
        press(Key.ADJUST);
        pass(Duration.ofSeconds(30));
        assertDisplay("AM 10:59  05");
        press(Key.ADD, Key.ADJUST);
        assertEquals(START.plusSeconds(30), this.watch.now());
        press(Key.ADJUST);
        pass(Duration.ofMinutes(3));
        assertFalse(this.watch.isSetting());
        assertEquals(START.plusSeconds(210), this.watch.now());
    }

    @Test
    void minutesPassingBetweenTicksAreNotLost() {
        press(Key.ADJUST);
        this.clock.advance(Duration.ofMinutes(2));
        press(Key.ADJUST);
        assertEquals(START.plusMinutes(2), this.watch.now());
    }

    @Test
    void hourAndDatePassingWhileSettingAreNotLost() {
        this.clock.advance(Duration.ofHours(13).plusMinutes(1));
        press(Key.ADJUST);
        pass(Duration.ofMinutes(1));
        press(Key.ADJUST);
        assertEquals(LocalDateTime.of(2018, 7, 1, 0, 0, 35), this.watch.now());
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
        this.clock.advance(Duration.ofMinutes(-59));
        press(Key.ADJUST, Key.ADD, Key.MODE);
        type("1");
        pass(Duration.ofSeconds(30));
        type("005");
        press(Key.ADJUST);
        assertDisplay("10:05  05 SA");
    }

    @Test
    void hourPassingIsShownBeforeANumberIsEntered() {
        this.clock.advance(Duration.ofMinutes(1));
        press(Key.ADJUST, Key.MODE);
        pass(Duration.ofSeconds(30));
        assertDisplay("AM 11:00  05");
        type("11");
        press(Key.ADJUST);
        assertDisplay("AM 11:00  05 SA");
    }

    @Test
    void midnightPassingIsShownBeforeTheDateIsEntered() {
        this.clock.advance(Duration.ofHours(13).plusMinutes(1));
        press(Key.ADJUST);
        for (var i = 0; i < 5; i++) {
            press(Key.MODE);
        }
        pass(Duration.ofSeconds(30));
        assertDisplay("18  07-01");
        type("180701");
        press(Key.ADJUST);
        assertEquals(LocalDateTime.of(2018, 7, 1, 0, 0, 5), this.watch.now());
    }

    @Test
    void midnightPassingDoesNotDisturbTheDateBeingEntered() {
        setTime("1159181231");
        press(Key.ADJUST, Key.POINT_PM);
        for (var i = 0; i < 5; i++) {
            press(Key.MODE);
        }
        type("18");
        pass(Duration.ofSeconds(30));
        type("1231");
        press(Key.ADJUST);
        // The date entered and the midnight that has passed
        assertEquals(LocalDateTime.of(2019, 1, 1, 0, 0, 5), this.watch.now());
    }

    @Test
    void midnightPassingDoesNotDisturbTheDayBeingEntered() {
        setTime("1159180131");
        press(Key.ADJUST, Key.POINT_PM);
        for (var i = 0; i < 5; i++) {
            press(Key.MODE);
        }
        type("1802");
        pass(Duration.ofSeconds(30));
        type("15");
        press(Key.ADJUST);
        assertEquals(LocalDateTime.of(2018, 2, 16, 0, 0, 5), this.watch.now());
    }

    @Test
    void hourPassingAfterEnteringTheHourIsNotLost() {
        this.clock.advance(Duration.ofMinutes(1));
        press(Key.ADJUST, Key.MODE);
        type("11");
        pass(Duration.ofSeconds(30));
        press(Key.ADJUST);
        assertDisplay("PM 12:00  05 SA");
    }

    @Test
    void clockSetBackWhileSettingIsFollowed() {
        press(Key.ADJUST);
        this.clock.advance(Duration.ofHours(-2));
        press(Key.ADJUST);
        assertEquals(START.minusHours(2), this.watch.now());
    }

    @Test
    void minutesPassingWhileSettingDoNotShiftTheDualTime() {
        press(Key.MODE, Key.MODE, Key.MODE, Key.ADJUST);
        pass(Duration.ofSeconds(30));
        press(Key.ADJUST);
        assertEquals(Duration.ZERO, this.watch.settings().dualOffset());
    }

    @Test
    void minutesPassingWhileSettingDoNotChangeTheAlarm() {
        press(Key.MODE, Key.MODE, Key.ADJUST);
        pass(Duration.ofMinutes(1));
        press(Key.ADJUST);
        assertEquals(LocalTime.of(7, 0), this.watch.settings().alarm());
    }

    @Test
    void endOfSettingDoesNotMissTheAlarm() {
        press(Key.MODE, Key.MODE, Key.ADJUST);
        type("1059");
        press(Key.ADJUST, Key.MODE, Key.ADJUST);
        pass(Duration.ofSeconds(24));
        // Setting ends after the minute has begun, but before the next tick
        this.clock.advance(Duration.ofSeconds(1));
        press(Key.ADJUST);
        this.watch.tick();
        assertEquals(List.of("alarm on"), this.buzzer.take());
    }

    @Test
    void yearBeforeTheCalendarIsShown() {
        final var initial = this.watch.settings();
        this.watch = new Watch(this.clock, this.buzzer, new WatchSettings(Duration.ofDays(-365 * 3000), false,
                initial.alarm(), false, false, Duration.ZERO, true));
        this.watch.press(Key.DIVIDE);
        assertEquals(Display.CELLS, this.watch.display().cells().length());
        this.watch.release(Key.DIVIDE);
        press(Key.ADJUST, Key.ADJUST);
        assertTrue(this.watch.now().getYear() >= 2000);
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
        assertTrue(this.watch.settings().hour24());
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
    void invalidDatesAreCorrected() {
        press(Key.ADJUST);
        for (var i = 0; i < 5; i++) {
            press(Key.MODE);
        }
        type("240230");
        press(Key.ADJUST);
        assertEquals(LocalDateTime.of(2024, 2, 29, 10, 58, 35), this.watch.now());
    }

    /// Sets the time with the given digits for hour and minute.
    private void setTime(final String digits) {
        press(Key.ADJUST, Key.MODE);
        type(digits);
        press(Key.ADJUST);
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
    void invalidMonthsAreCorrected() {
        setTime("1058180015");
        assertEquals(LocalDateTime.of(2018, 1, 15, 10, 58, 35), this.watch.now());
        setTime("1058181315");
        assertEquals(LocalDateTime.of(2018, 12, 15, 10, 58, 35), this.watch.now());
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
    void settingTheTimeDoesNotChangeTheDualTime() {
        press(Key.MODE, Key.MODE, Key.MODE, Key.ADJUST);
        type("0428");
        press(Key.ADJUST, Key.MODE);
        setTime("0858180701");
        press(Key.MODE, Key.MODE, Key.MODE);
        assertDisplay("AM 4:28  35 DT");
    }

    @Test
    void roundingUpTheSecondsMovesBothTimes() {
        press(Key.ADJUST, Key.DIGIT_0, Key.ADJUST);
        press(Key.MODE, Key.MODE, Key.MODE);
        assertDisplay("AM 10:59  00 DT");
    }

    @Test
    void calendarEndsIn2099() {
        press(Key.ADJUST);
        for (var i = 0; i < 5; i++) {
            press(Key.MODE);
        }
        type("991231");
        press(Key.ADJUST, Key.ADJUST, Key.MODE);
        type("1159");
        press(Key.POINT_PM, Key.ADJUST);
        assertDisplay("PM 11:59  35 TH");
        pass(Duration.ofSeconds(25));
        assertDisplay("AM 12:00  00 FR");
        this.watch.press(Key.DIVIDE);
        assertDisplay("00   1- 1 FR");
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
        assertEquals(LocalTime.of(21, 5), this.watch.settings().alarm());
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
        press(Key.MODE, Key.MODE, Key.ADJUST);
        type("1059");
        press(Key.ADJUST);
        pass(Duration.ofSeconds(24));
        assertEquals(List.of(), this.buzzer.take());
        pass(Duration.ofSeconds(1));
        assertEquals(List.of("alarm on"), this.buzzer.take());
        pass(Duration.ofSeconds(19));
        assertEquals(List.of(), this.buzzer.take());
        pass(Duration.ofSeconds(1));
        assertEquals(List.of("alarm off"), this.buzzer.take());
    }

    @Test
    void anyKeyStopsTheAlarm() {
        press(Key.MODE, Key.MODE, Key.ADJUST);
        type("1059");
        press(Key.ADJUST);
        pass(Duration.ofSeconds(30));
        this.buzzer.take();
        press(Key.MODE);
        assertEquals(List.of("alarm off"), this.buzzer.take());
        assertEquals(Mode.ALARM, this.watch.mode());
    }

    @Test
    void keyThatStopsTheAlarmDoesNothingWhileHeld() {
        press(Key.MODE, Key.MODE, Key.ADJUST);
        type("1059");
        press(Key.ADJUST, Key.MODE);
        pass(Duration.ofSeconds(30));
        this.watch.press(Key.DIVIDE);
        assertDisplay("AM ALARM 10:59  05 SA");
    }

    @Test
    void noSoundCheckWhileSetting() {
        press(Key.MODE, Key.MODE, Key.ADJUST);
        this.watch.press(Key.DIGIT_0);
        this.watch.press(Key.ADD);
        assertEquals(List.of(), this.buzzer.take());
    }

    @Test
    void hourlyTimeSignal() {
        press(Key.MODE, Key.MODE, Key.MULTIPLY);
        pass(Duration.ofMinutes(1));
        assertEquals(List.of(), this.buzzer.take());
        pass(Duration.ofMinutes(1));
        assertEquals(List.of("signal"), this.buzzer.take());
    }

    @Test
    void noSignalForSkippedTime() {
        press(Key.MODE, Key.MODE, Key.MULTIPLY);
        this.watch.tick();
        // Into the minute of the full hour
        this.clock.advance(Duration.ofSeconds(100));
        this.watch.tick();
        assertEquals(List.of(), this.buzzer.take());
    }

    @Test
    void noAlarmForSkippedTime() {
        press(Key.MODE, Key.MODE, Key.ADJUST);
        type("1100");
        press(Key.ADJUST);
        this.watch.tick();
        this.clock.advance(Duration.ofSeconds(100));
        this.watch.tick();
        assertEquals(List.of(), this.buzzer.take());
    }

    @Test
    void roundingUpTheSecondsTriggersNoSignal() {
        press(Key.MODE, Key.MODE, Key.MULTIPLY, Key.MODE);
        roundUpToElevenOClock();
    }

    @Test
    void roundingUpTheSecondsTriggersNoAlarm() {
        press(Key.MODE, Key.MODE, Key.ADJUST);
        type("1100");
        press(Key.ADJUST, Key.MODE);
        roundUpToElevenOClock();
    }

    private void roundUpToElevenOClock() {
        pass(Duration.ofSeconds(80));
        this.clock.advance(Duration.ofMillis(10));
        press(Key.ADJUST, Key.DIGIT_0);
        this.clock.advance(Duration.ofMillis(10));
        this.watch.tick();
        assertEquals(LocalTime.of(11, 0, 0, 10_000_000), this.watch.now().toLocalTime());
        assertEquals(List.of(), this.buzzer.take());
    }

    @Test
    void clockSetBackEndsTheAlarm() {
        press(Key.MODE, Key.MODE, Key.ADJUST);
        type("1059");
        press(Key.ADJUST);
        pass(Duration.ofSeconds(26));
        this.buzzer.take();
        this.clock.advance(Duration.ofHours(-1));
        this.watch.tick();
        assertEquals(List.of("alarm off"), this.buzzer.take());
    }

    @Test
    void clockSetBackDoesNotPutOffTheReturnToTheTime() {
        press(Key.MODE);
        this.clock.advance(Duration.ofHours(-1));
        this.watch.tick();
        pass(Duration.ofMinutes(3));
        assertEquals(Mode.TIME, this.watch.mode());
    }

    @Test
    void monitorAlarmWhileZeroAndPlusAreHeld() {
        press(Key.MODE, Key.MODE);
        this.buzzer.take();
        this.watch.press(Key.DIGIT_0);
        this.watch.press(Key.ADD);
        assertEquals(List.of("alarm on"), this.buzzer.take());
        this.watch.release(Key.ADD);
        assertEquals(List.of("alarm off"), this.buzzer.take());
        this.watch.release(Key.DIGIT_0);
    }

    @Test
    void endOfTheSoundCheckEndsAStartedAlarm() {
        press(Key.MODE, Key.MODE, Key.ADJUST);
        type("1059");
        press(Key.ADJUST);
        this.watch.press(Key.DIGIT_0);
        this.watch.press(Key.ADD);
        pass(Duration.ofSeconds(26));
        this.watch.release(Key.ADD);
        this.watch.release(Key.DIGIT_0);
        press(Key.MODE);
        assertEquals(Mode.TIME, this.watch.mode());
    }

    @Test
    void alarmReplacesTheTimeSignal() {
        press(Key.MODE, Key.MODE, Key.MULTIPLY, Key.ADJUST);
        type("1100");
        press(Key.ADJUST);
        pass(Duration.ofSeconds(90));
        assertEquals(List.of("alarm on"), this.buzzer.take());
    }

    @Test
    void setDualTimeJapaneseGuide() {
        // 4:28 in the morning, while the time is 1:58 in the afternoon
        pass(Duration.ofHours(3));
        press(Key.MODE, Key.MODE, Key.MODE);
        assertDisplay("PM 1:58  35 DT");
        press(Key.ADJUST);
        assertBlinking("x_______");
        type("0428");
        assertDisplay("PM 04:28  35 DT");
        press(Key.POINT_PM);
        assertDisplay("AM 04:28  35 DT");
        press(Key.ADJUST);
        assertDisplay("AM 4:28  35 DT");
        assertEquals(Duration.ofHours(14).plusMinutes(30), this.watch.settings().dualOffset());
        pass(Duration.ofSeconds(30));
        assertDisplay("AM 4:29  05 DT");
    }

    @Test
    void normalStopwatchMeasurement() {
        toStopwatch();
        press(Key.ADD);
        pass(Duration.ofHours(2).plusMinutes(35).plusSeconds(10).plusMillis(480));
        assertDisplay("35:10  48 ST");
        this.watch.press(Key.DIVIDE);
        assertDisplay("02");
        this.watch.release(Key.DIVIDE);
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
    void stopwatchKeysAlwaysBeep() {
        press(Key.MODE, Key.ADJUST);
        assertFalse(this.watch.settings().keyTone());
        toStopwatch();
        press(Key.ADD, Key.DIGIT_0, Key.ADD, Key.DIGIT_0, Key.MODE);
        assertEquals(4, this.buzzer.clicks());
    }

    @Test
    void keyToneIsSwitchedInTheCalculator() {
        press(Key.MODE);
        this.buzzer.clicks();
        press(Key.ADJUST);
        assertEquals(0, this.buzzer.clicks());
        type("12");
        assertEquals(0, this.buzzer.clicks());
        press(Key.ADJUST);
        assertEquals(1, this.buzzer.clicks());
        type("3");
        assertEquals(1, this.buzzer.clicks());
    }

    @Test
    void stopwatchBeepsEveryTenMinutes() {
        toStopwatch();
        press(Key.ADD);
        pass(Duration.ofMinutes(10).minusSeconds(1));
        assertEquals(List.of(), this.buzzer.take());
        pass(Duration.ofSeconds(1));
        assertEquals(List.of("elapsed"), this.buzzer.take());
    }

    @Test
    void noStopwatchBeepInOtherModes() {
        toStopwatch();
        press(Key.ADD, Key.MODE);
        pass(Duration.ofMinutes(11));
        assertEquals(List.of(), this.buzzer.take());
    }

    @Test
    void noStopwatchBeepForSkippedTime() {
        toStopwatch();
        press(Key.ADD);
        this.watch.tick();
        this.clock.advance(Duration.ofMinutes(30));
        this.watch.tick();
        assertEquals(List.of(), this.buzzer.take());
        assertDisplay("30:00  00 ST");
    }

    @Test
    void stopwatchStartsAgainAfter24Hours() {
        toStopwatch();
        press(Key.ADD);
        this.clock.advance(Duration.ofDays(1).minusMillis(10));
        assertDisplay("59:59  99 ST");
        this.watch.press(Key.DIVIDE);
        assertDisplay("23");
        this.clock.advance(Duration.ofMillis(10));
        assertDisplay("00");
        this.watch.release(Key.DIVIDE);
        assertDisplay("00:00  00 ST");
    }

    @Test
    void stopwatchIsNeverNegativeWhenTheClockIsSetBack() {
        toStopwatch();
        press(Key.ADD);
        this.clock.advance(Duration.ofSeconds(-3670));
        assertDisplay("00:00  00 ST");
        press(Key.ADD);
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
    void leavingTheStopwatchReleasesTheLap() {
        toStopwatch();
        press(Key.ADD, Key.DIGIT_0);
        assertDisplay("00:00  00 LA");
        press(Key.MODE);
        toStopwatch();
        assertDisplay("00:00  00 ST");
    }

    @Test
    void afterOperatingAModeTheKeyReturnsToTheTime() {
        press(Key.MODE, Key.MODE, Key.DIGIT_4, Key.MODE);
        assertEquals(Mode.TIME, this.watch.mode());
        press(Key.MODE, Key.MODE, Key.MODE);
        assertEquals(Mode.DUAL_TIME, this.watch.mode());
        press(Key.ADJUST, Key.ADJUST, Key.MODE);
        assertEquals(Mode.TIME, this.watch.mode());
    }

    @Test
    void switchingTheKeyToneOrCheckingTheSoundCountsAsOperating() {
        press(Key.MODE, Key.ADJUST, Key.MODE);
        assertEquals(Mode.TIME, this.watch.mode());
        press(Key.MODE, Key.MODE);
        this.watch.press(Key.DIGIT_0);
        press(Key.ADD);
        this.watch.release(Key.DIGIT_0);
        press(Key.MODE);
        assertEquals(Mode.TIME, this.watch.mode());
    }

    @Test
    void digitsDoNotDependOnTheLocale() {
        final var locale = Locale.getDefault();
        Locale.setDefault(Locale.forLanguageTag("ar-EG-u-nu-arab"));
        try {
            assertDisplay("AM 10:58  35 SA");
        } finally {
            Locale.setDefault(locale);
        }
    }

    @Test
    void calculatorInTheWatch() {
        press(Key.MODE);
        type("12");
        press(Key.POINT_PM, Key.DIGIT_3, Key.ADD);
        type("74");
        press(Key.SUBTRACT);
        type("90");
        press(Key.EQUALS);
        assertDisplay("-3.7");
        press(Key.DIGIT_7, Key.ADD, Key.ADD);
        assertDisplay("K ADD 7.");
        type("10");
        press(Key.EQUALS);
        assertDisplay("K ADD 17.");
        press(Key.MODE);
        assertDisplay("0.");
        assertEquals(Mode.CALCULATOR, this.watch.mode());
        press(Key.MODE);
        assertEquals(Mode.TIME, this.watch.mode());
    }

    @Test
    void calculatorShowsTheError() {
        press(Key.MODE);
        type("99999999");
        press(Key.ADD, Key.DIGIT_1, Key.EQUALS);
        assertDisplay("1.000000E");
        press(Key.MODE);
        assertEquals("       1", this.watch.display().cells());
    }

    @Test
    void errorSignCoversTheLowestDigit() {
        press(Key.MODE);
        type("99999999");
        press(Key.MULTIPLY);
        type("99999999");
        press(Key.EQUALS);
        assertDisplay("9999999E.");
        press(Key.MODE);
        assertDisplay("99999998.");
        press(Key.MODE, Key.DIGIT_5, Key.DIVIDE, Key.DIGIT_0, Key.EQUALS);
        assertEquals("      0E", this.watch.display().cells());
        assertDisplay("0.E");
    }

    @Test
    void calculatorDoesNotShowTheMarks() {
        press(Key.MODE, Key.MODE, Key.DIGIT_4, Key.MULTIPLY, Key.MODE);
        assertDisplay("AM ALARM SIGNAL 10:58  35 SA");
        press(Key.MODE);
        assertDisplay("0.");
    }

    @Test
    void calculatorReturnsToTheTimeAfterThreeMinutes() {
        press(Key.MODE);
        press(Key.DIGIT_5);
        pass(Duration.ofMinutes(3).minusSeconds(1));
        assertEquals(Mode.CALCULATOR, this.watch.mode());
        pass(Duration.ofSeconds(1));
        assertEquals(Mode.TIME, this.watch.mode());
        // Nothing was done since the return
        press(Key.MODE, Key.MODE, Key.MODE);
        assertEquals(Mode.ALARM, this.watch.mode());
    }

    @Test
    void everyKeyRestartsTheThreeMinutes() {
        press(Key.MODE);
        pass(Duration.ofMinutes(2));
        press(Key.DIGIT_5);
        pass(Duration.ofMinutes(2));
        assertEquals(Mode.CALCULATOR, this.watch.mode());
        pass(Duration.ofMinutes(1));
        assertEquals(Mode.TIME, this.watch.mode());
    }

    @Test
    void alarmModeReturnsToTheTimeAfterThreeMinutes() {
        press(Key.MODE, Key.MODE);
        pass(Duration.ofMinutes(3));
        assertEquals(Mode.TIME, this.watch.mode());
    }

    @Test
    void settingReturnsToTheTimeAfterThreeMinutes() {
        press(Key.MODE, Key.MODE, Key.MODE, Key.ADJUST);
        type("0158");
        pass(Duration.ofMinutes(3));
        assertEquals(Mode.TIME, this.watch.mode());
        assertFalse(this.watch.isSetting());
        // The values entered are dropped
        assertEquals(Duration.ZERO, this.watch.settings().dualOffset());
    }

    @Test
    void returnFromTheAlarmSettingLeavesTheAlarmOff() {
        press(Key.MODE, Key.MODE, Key.ADJUST);
        type("0830");
        pass(Duration.ofMinutes(3));
        assertEquals(Mode.TIME, this.watch.mode());
        assertFalse(this.watch.settings().alarmOn());
        assertEquals(LocalTime.of(7, 0), this.watch.settings().alarm());
    }

    @Test
    void dualTimeAndStopwatchStay() {
        press(Key.MODE, Key.MODE, Key.MODE);
        pass(Duration.ofMinutes(10));
        assertEquals(Mode.DUAL_TIME, this.watch.mode());
        press(Key.MODE);
        pass(Duration.ofMinutes(10));
        assertEquals(Mode.STOPWATCH, this.watch.mode());
    }

    @Test
    void settingsSurviveARestart() {
        press(Key.MODE, Key.MODE, Key.DIGIT_4, Key.MULTIPLY);
        press(Key.MODE, Key.ADJUST, Key.ADD, Key.ADJUST);
        final var settings = this.watch.settings();
        this.watch = new Watch(this.clock, this.buzzer, settings);
        assertDisplay("ALARM SIGNAL 10:58  35 SA");
        assertEquals(settings, this.watch.settings());
    }

    private void toStopwatch() {
        while (this.watch.mode() != Mode.STOPWATCH) {
            press(Key.MODE);
        }
        this.buzzer.take();
    }
}
