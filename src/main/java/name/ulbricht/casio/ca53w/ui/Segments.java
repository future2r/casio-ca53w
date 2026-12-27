package name.ulbricht.casio.ca53w.ui;

/// The segments of the LCD characters and their outlines.
///
/// A digit cell has seven segments, numbered as usual: a (top), b (upper right), c (lower right),
/// d (bottom), e (lower left), f (upper left) and g (middle). The two small characters of the upper
/// line have two more: h (upper half of the middle vertical) and i (its lower half), enough for the
/// days of the week and the mode marks.
final class Segments {

    /// Segment a, top.
    static final int A = 0;
    /// Segment b, upper right.
    static final int B = 1;
    /// Segment c, lower right.
    static final int C = 2;
    /// Segment d, bottom.
    static final int D = 3;
    /// Segment e, lower left.
    static final int E = 4;
    /// Segment f, upper left.
    static final int F = 5;
    /// Segment g, middle.
    static final int G = 6;
    /// Segment h, upper middle vertical (small characters only).
    static final int H = 7;
    /// Segment i, lower middle vertical (small characters only).
    static final int I = 8;

    /// Number of segments of a digit cell.
    static final int DIGIT_SEGMENTS = 7;

    /// Number of segments of a small character.
    static final int LABEL_SEGMENTS = 9;

    private Segments() {
    }

    /// Returns the segments of a character of the main line.
    ///
    /// @param c a digit, `-`, `E` or a blank
    /// @return the bit mask of the lit segments
    /// @throws IllegalArgumentException for other characters
    static int digit(final char c) {
        return switch (c) {
            case '0' -> bits(A, B, C, D, E, F);
            case '1' -> bits(B, C);
            case '2' -> bits(A, B, G, E, D);
            case '3' -> bits(A, B, G, C, D);
            case '4' -> bits(F, G, B, C);
            case '5' -> bits(A, F, G, C, D);
            case '6' -> bits(A, F, G, E, C, D);
            case '7' -> bits(F, A, B, C);
            case '8' -> bits(A, B, C, D, E, F, G);
            case '9' -> bits(A, B, C, D, F, G);
            case '-' -> bits(G);
            case 'E' -> bits(A, D, E, F, G);
            case ' ' -> 0;
            default -> throw new IllegalArgumentException("No LCD digit: '" + c + "'");
        };
    }

    /// Returns the segments of a small character of the upper line.
    ///
    /// @param c one of the letters of the days of the week and mode marks, or a blank
    /// @return the bit mask of the lit segments
    /// @throws IllegalArgumentException for other characters
    static int label(final char c) {
        return switch (c) {
            case 'A' -> bits(A, B, C, E, F, G);
            case 'D' -> bits(B, C, D, E, G);
            case 'E' -> bits(A, D, E, F, G);
            case 'F' -> bits(A, E, F, G);
            case 'H' -> bits(B, C, E, F, G);
            case 'L' -> bits(D, E, F);
            case 'M' -> bits(A, B, C, E, F, H);
            case 'O' -> bits(A, B, C, D, E, F);
            case 'R' -> bits(A, B, E, F, G, I);
            case 'S' -> bits(A, F, G, C, D);
            case 'T' -> bits(A, H, I);
            case 'U' -> bits(B, C, D, E, F);
            case 'W' -> bits(B, C, D, E, F, I);
            case ' ' -> 0;
            default -> throw new IllegalArgumentException("No LCD letter: '" + c + "'");
        };
    }

    /// Returns the outline of a segment in a cell, as x and y coordinates alternating.
    ///
    /// @param segment   the segment, [#A] to [#I]
    /// @param x         left edge of the cell
    /// @param y         top edge of the cell
    /// @param width     width of the cell
    /// @param height    height of the cell
    /// @param thickness thickness of the segments
    /// @param slant     horizontal shift per unit of height, positive leans to the right
    /// @return the corners of the polygon
    static double[] outline(final int segment, final double x, final double y, final double width,
            final double height, final double thickness, final double slant) {
        final var half = thickness / 2;
        final var gap = thickness * 0.15;
        final var middle = y + height / 2;
        final var right = x + width;
        final var bottom = y + height;
        final var centre = x + width / 2;
        final var centreThickness = thickness * 0.8;
        final var points = switch (segment) {
            case A -> horizontal(x + gap, right - gap, y + half, thickness);
            case G -> horizontal(x + gap, right - gap, middle, thickness);
            case D -> horizontal(x + gap, right - gap, bottom - half, thickness);
            case F -> vertical(x + half, y + gap, middle - gap, thickness);
            case E -> vertical(x + half, middle + gap, bottom - gap, thickness);
            case B -> vertical(right - half, y + gap, middle - gap, thickness);
            case C -> vertical(right - half, middle + gap, bottom - gap, thickness);
            case H -> vertical(centre, y + thickness + gap, middle - half - gap, centreThickness);
            case I -> vertical(centre, middle + half + gap, bottom - thickness - gap, centreThickness);
            default -> throw new IllegalArgumentException("No segment " + segment);
        };
        // Lean every corner to the right by its height above the bottom
        for (var i = 0; i < points.length; i += 2) {
            points[i] += (bottom - points[i + 1]) * slant;
        }
        return points;
    }

    /// A horizontal segment with pointed ends.
    private static double[] horizontal(final double left, final double right, final double y,
            final double thickness) {
        final var half = thickness / 2;
        return new double[] {
            left, y,
            left + half, y - half,
            right - half, y - half,
            right, y,
            right - half, y + half,
            left + half, y + half,
        };
    }

    /// A vertical segment with pointed ends.
    private static double[] vertical(final double x, final double top, final double bottom,
            final double thickness) {
        final var half = thickness / 2;
        return new double[] {
            x, top,
            x + half, top + half,
            x + half, bottom - half,
            x, bottom,
            x - half, bottom - half,
            x - half, top + half,
        };
    }

    private static int bits(final int... segments) {
        var mask = 0;
        for (final var segment : segments) {
            mask |= 1 << segment;
        }
        return mask;
    }
}
