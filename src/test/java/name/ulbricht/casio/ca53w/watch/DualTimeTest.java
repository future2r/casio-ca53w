package name.ulbricht.casio.ca53w.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.Duration;

import org.junit.jupiter.api.Test;

/// The dual time and its independence of the time.
class DualTimeTest extends WatchTestBase {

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
        assertEquals(Duration.ofHours(14).plusMinutes(30), watch().settings().dualOffset());
        pass(Duration.ofSeconds(30));
        assertDisplay("AM 4:29  05 DT");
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
}
