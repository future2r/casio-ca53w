package name.ulbricht.casio.ca53w.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;

import javafx.scene.input.KeyCode;

import org.junit.jupiter.api.Test;

import name.ulbricht.casio.ca53w.watch.Key;

/// The characters of the LCD and the PC keyboard mapping.
class SegmentsTest {

    @Test
    void digitsAreDistinct() {
        final var masks = new HashSet<Integer>();
        for (final var c : "0123456789-E".toCharArray()) {
            assertTrue(masks.add(Segments.digit(c)), () -> "digit " + c);
        }
        assertEquals(0, Segments.digit(' '));
        assertEquals(0b111_1111, Segments.digit('8'));
        assertThrows(IllegalArgumentException.class, () -> Segments.digit('X'));
    }

    @Test
    void lettersAreDistinct() {
        final var masks = new HashSet<Integer>();
        for (final var c : "ADEFHLMORSTUW ".toCharArray()) {
            assertTrue(masks.add(Segments.label(c)), () -> "letter " + c);
        }
    }

    @Test
    void everyLabelOfTheWatchCanBeShown() {
        for (final var label : List.of("SU", "MO", "TU", "WE", "TH", "FR", "SA", "AL", "DT", "ST", "LA", "  ")) {
            for (final var c : label.toCharArray()) {
                if (c != ' ') {
                    assertNotEquals(0, Segments.label(c), () -> "letter " + c);
                }
            }
        }
        assertThrows(IllegalArgumentException.class, () -> Segments.label('Z'));
    }

    @Test
    void segmentsAreHexagonsInsideTheCell() {
        for (var segment = 0; segment < Segments.LABEL_SEGMENTS; segment++) {
            final var outline = Segments.outline(segment, 10, 20, 22, 48, 5, 0);
            assertEquals(12, outline.length);
            for (var i = 0; i < outline.length; i += 2) {
                assertTrue(outline[i] >= 10 && outline[i] <= 32, "x in cell");
                assertTrue(outline[i + 1] >= 20 && outline[i + 1] <= 68, "y in cell");
            }
        }
    }

    @Test
    void slantShiftsTheTopToTheRight() {
        final var upright = Segments.outline(Segments.A, 0, 0, 20, 40, 4, 0);
        final var slanted = Segments.outline(Segments.A, 0, 0, 20, 40, 4, 0.1);
        assertTrue(slanted[0] > upright[0]);
        assertEquals(upright[1], slanted[1]);
    }

    @Test
    void pcKeyboard() {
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
