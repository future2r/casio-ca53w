package name.ulbricht.casio.ca53w.watch;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/// The calculator on the display of the watch, and the key tone switched in its mode.
class CalculatorModeTest extends WatchTestBase {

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
        assertEquals(Mode.CALCULATOR, watch().mode());
        press(Key.MODE);
        assertEquals(Mode.TIME, watch().mode());
    }

    @Test
    void calculatorShowsTheError() {
        press(Key.MODE);
        type("99999999");
        press(Key.ADD, Key.DIGIT_1, Key.EQUALS);
        assertDisplay("1.000000E");
        press(Key.MODE);
        assertEquals("       1", watch().display().cells());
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
        assertEquals("      0E", watch().display().cells());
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
    void keyToneIsSwitchedInTheCalculator() {
        press(Key.MODE);
        buzzer().clicks();
        press(Key.ADJUST);
        assertEquals(0, buzzer().clicks());
        type("12");
        assertEquals(0, buzzer().clicks());
        press(Key.ADJUST);
        assertEquals(1, buzzer().clicks());
        type("3");
        assertEquals(1, buzzer().clicks());
    }
}
