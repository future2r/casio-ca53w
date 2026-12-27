package name.ulbricht.casio.ca53w.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javafx.scene.input.KeyCode;

import org.junit.jupiter.api.Test;

import name.ulbricht.casio.ca53w.watch.Key;

/// The keys of the PC keyboard that operate the watch.
class KeyboardMappingTest {

    @Test
    void everyPcKeyOperatesItsKey() {
        assertKeys(Key.POINT_PM, KeyCode.DECIMAL, KeyCode.COMMA, KeyCode.PERIOD, KeyCode.P);
        assertKeys(Key.ADD, KeyCode.ADD, KeyCode.PLUS);
        assertKeys(Key.SUBTRACT, KeyCode.SUBTRACT, KeyCode.MINUS);
        assertKeys(Key.MULTIPLY, KeyCode.MULTIPLY, KeyCode.ASTERISK, KeyCode.X);
        assertKeys(Key.DIVIDE, KeyCode.DIVIDE, KeyCode.SLASH);
        assertKeys(Key.EQUALS, KeyCode.ENTER, KeyCode.EQUALS);
        assertKeys(Key.MODE, KeyCode.ESCAPE, KeyCode.M);
        assertKeys(Key.ADJUST, KeyCode.SPACE, KeyCode.A);
        for (var digit = 0; digit <= 9; digit++) {
            assertKeys(Key.values()[digit], KeyCode.valueOf("DIGIT" + digit), KeyCode.valueOf("NUMPAD" + digit));
        }
        assertTrue(KeyboardMapping.of(KeyCode.F1).isEmpty());
    }

    private static void assertKeys(final Key expected, final KeyCode... codes) {
        for (final var code : codes) {
            assertEquals(expected, KeyboardMapping.of(code).orElseThrow(), code.name());
        }
    }
}
