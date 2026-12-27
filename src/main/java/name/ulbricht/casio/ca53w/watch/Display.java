package name.ulbricht.casio.ca53w.watch;

import java.util.Set;
import java.util.StringJoiner;

/// The contents of the LCD at one moment.
///
/// The main line has eight digit cells. The time uses cells 0 and 1 for the hour, 2 and 3 for the
/// minutes and 6 and 7 for the seconds, with the colon between cells 1 and 2; the calendar shows the
/// year in cells 0 and 1, the month in 4 and 5 and the day in 6 and 7, with the dash between cells 5
/// and 6; the calculator uses all cells, right-aligned. Above the seconds are two small characters
/// for the day of the week or the mode mark.
///
/// @param cells      the eight cells of the main line: digits, `-` for a minus sign, `E` for an
///                   error or a blank
/// @param points     the cells followed by a decimal point, as bit mask (bit 0 is cell 0)
/// @param colon      whether the colon between cell 1 and cell 2 is shown
/// @param dash       whether the dash between cell 5 and cell 6 is shown
/// @param label      the two small characters, for example `SA`, `AL` or blanks
/// @param indicators the symbols shown
/// @param blinking   the cells that blink while setting, as bit mask
public record Display(String cells, int points, boolean colon, boolean dash, String label,
        Set<Indicator> indicators, int blinking) {

    /// Number of digit cells of the main line.
    public static final int CELLS = 8;

    /// Checks and copies the components.
    ///
    /// @param cells      the eight cells of the main line
    /// @param points     the cells followed by a decimal point
    /// @param colon      whether the colon is shown
    /// @param dash       whether the dash is shown
    /// @param label      the two small characters
    /// @param indicators the symbols shown
    /// @param blinking   the blinking cells
    /// @throws IllegalArgumentException if the main line has not eight cells or the label not two
    public Display {
        if (cells.length() != CELLS || label.length() != 2) {
            throw new IllegalArgumentException("Cells \"" + cells + "\", label \"" + label + "\"");
        }
        indicators = Set.copyOf(indicators);
    }

    /// Tells whether a cell is followed by a decimal point.
    ///
    /// @param cell the cell, 0 to 7
    /// @return whether the point is shown
    public boolean point(final int cell) {
        return (this.points & 1 << cell) != 0;
    }

    /// Tells whether a cell blinks.
    ///
    /// @param cell the cell, 0 to 7
    /// @return whether the cell blinks
    public boolean blinks(final int cell) {
        return (this.blinking & 1 << cell) != 0;
    }

    /// Returns a readable text of the display, for tests and logging: the indicators, the main line
    /// with colon, dash and decimal points, and the label, separated by blanks. Examples:
    /// `AM ALARM 10:58  35 SA`, `K ADD 17.`.
    ///
    /// @return the text
    public String text() {
        final var joiner = new StringJoiner(" ");
        for (final var indicator : Indicator.values()) {
            if (this.indicators.contains(indicator)) {
                joiner.add(indicator == Indicator.CONSTANT ? "K" : indicator.name());
            }
        }
        final var line = mainLine();
        if (!line.isBlank()) {
            joiner.add(line.strip());
        }
        if (!this.label.isBlank()) {
            joiner.add(this.label);
        }
        return joiner.toString();
    }

    /// The main line with colon, dash and decimal points.
    private String mainLine() {
        final var line = new StringBuilder();
        for (var cell = 0; cell < CELLS; cell++) {
            line.append(this.cells.charAt(cell));
            if (point(cell)) {
                line.append('.');
            }
            if (cell == 1 && this.colon) {
                line.append(':');
            }
            if (cell == 5 && this.dash) {
                line.append('-');
            }
        }
        return line.toString();
    }
}
