package name.ulbricht.casio.ca53w.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.Locale;

import org.junit.jupiter.api.Test;

/// The modes, the time display and what applies in every mode.
class WatchTest extends WatchTestBase {

    @Test
    void showsTimeAndDayOfWeek() {
        assertDisplay("AM 10:58  35 SA");
        pass(Duration.ofHours(2));
        assertDisplay("PM 12:58  35 SA");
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
    void calendarWhileDivideIsHeld() {
        watch().press(Key.DIVIDE);
        assertDisplay("18   6-30 SA");
        watch().release(Key.DIVIDE);
        assertDisplay("AM 10:58  35 SA");
    }

    @Test
    void yearBeforeTheCalendarIsShown() {
        final var initial = watch().settings();
        restart(new WatchSettings(Duration.ofDays(-365 * 3000), false,
                initial.alarm(), false, false, Duration.ZERO, true));
        watch().press(Key.DIVIDE);
        assertEquals(Display.CELLS, watch().display().cells().length());
        watch().release(Key.DIVIDE);
        press(Key.ADJUST, Key.ADJUST);
        assertTrue(watch().now().getYear() >= 2000);
    }

    @Test
    void modeKeyCyclesThroughTheModes() {
        assertEquals(Mode.TIME, watch().mode());
        press(Key.MODE);
        assertEquals(Mode.CALCULATOR, watch().mode());
        assertDisplay("0.");
        press(Key.MODE);
        assertEquals(Mode.ALARM, watch().mode());
        assertDisplay("AM 7:00 AL");
        press(Key.MODE);
        assertEquals(Mode.DUAL_TIME, watch().mode());
        assertDisplay("AM 10:58  35 DT");
        press(Key.MODE);
        assertEquals(Mode.STOPWATCH, watch().mode());
        assertDisplay("00:00  00 ST");
        press(Key.MODE);
        assertEquals(Mode.TIME, watch().mode());
    }

    @Test
    void afterOperatingAModeTheKeyReturnsToTheTime() {
        press(Key.MODE, Key.MODE, Key.DIGIT_4, Key.MODE);
        assertEquals(Mode.TIME, watch().mode());
        press(Key.MODE, Key.MODE, Key.MODE);
        assertEquals(Mode.DUAL_TIME, watch().mode());
        press(Key.ADJUST, Key.ADJUST, Key.MODE);
        assertEquals(Mode.TIME, watch().mode());
    }

    @Test
    void switchingTheKeyToneOrCheckingTheSoundCountsAsOperating() {
        press(Key.MODE, Key.ADJUST, Key.MODE);
        assertEquals(Mode.TIME, watch().mode());
        press(Key.MODE, Key.MODE);
        watch().press(Key.DIGIT_0);
        press(Key.ADD);
        watch().release(Key.DIGIT_0);
        press(Key.MODE);
        assertEquals(Mode.TIME, watch().mode());
    }

    @Test
    void settingsSurviveARestart() {
        press(Key.MODE, Key.MODE, Key.DIGIT_4, Key.MULTIPLY);
        press(Key.MODE, Key.ADJUST, Key.ADD, Key.ADJUST);
        final var settings = watch().settings();
        restart(settings);
        assertDisplay("ALARM SIGNAL 10:58  35 SA");
        assertEquals(settings, watch().settings());
    }
}
