package name.ulbricht.casio.ca53w.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;

import org.junit.jupiter.api.Test;

/// The characters of the LCD.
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
}
