package name.ulbricht.casio.ca53w.ui;

import java.util.EnumMap;
import java.util.Map;

import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.SVGPath;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

import name.ulbricht.casio.ca53w.watch.Display;
import name.ulbricht.casio.ca53w.watch.Indicator;

/// The LCD: eight digit cells, two small characters and the symbols, in a box of
/// [#WIDTH] × [#HEIGHT] units. Unlit segments stay faintly visible, as on the real display.
final class LcdView extends Group {

    /// Width of the display in units (tenths of a millimetre).
    static final double WIDTH = 250;

    /// Height of the display in units.
    static final double HEIGHT = 100;

    /// The grey-green background of the display.
    static final Color BACKGROUND = Color.web("#b9bcae");

    private static final Color LIT = Color.web("#1d1f20");
    private static final Color UNLIT = Color.web("#b4b7a9");

    private static final double SLANT = 0.08;
    private static final double CELL_LEFT = 14;
    private static final double CELL_PITCH = 27;
    private static final double CELL_GROUP_GAP = 8;
    private static final double CELL_TOP = 42;
    private static final double CELL_WIDTH = 22;
    private static final double CELL_HEIGHT = 48;
    private static final double CELL_THICKNESS = 5;
    private static final double LABEL_TOP = 10;
    private static final double LABEL_WIDTH = 16;
    private static final double LABEL_HEIGHT = 24;
    private static final double LABEL_THICKNESS = 3;
    private static final double DOT = 4;

    private final Polygon[][] cells = new Polygon[Display.CELLS][Segments.DIGIT_SEGMENTS];
    private final Rectangle[] points = new Rectangle[Display.CELLS];
    private final Polygon[][] label = new Polygon[2][Segments.LABEL_SEGMENTS];
    private final Group colon = new Group();
    private final Rectangle dash;
    private final Map<Indicator, Node> indicators = new EnumMap<>(Indicator.class);

    /// Creates the display, all segments unlit.
    LcdView() {
        getChildren().add(new Rectangle(WIDTH, HEIGHT, BACKGROUND));
        for (var cell = 0; cell < Display.CELLS; cell++) {
            final var x = cellX(cell);
            for (var segment = 0; segment < Segments.DIGIT_SEGMENTS; segment++) {
                this.cells[cell][segment] = segment(Segments.outline(segment, x, CELL_TOP, CELL_WIDTH, CELL_HEIGHT,
                        CELL_THICKNESS, SLANT));
            }
            this.points[cell] = new Rectangle(x + CELL_WIDTH + 1, CELL_TOP + CELL_HEIGHT - DOT, DOT, DOT);
            this.points[cell].setFill(UNLIT);
            getChildren().add(this.points[cell]);
        }
        for (var position = 0; position < 2; position++) {
            final var x = cellX(6 + position) + 2;
            for (var segment = 0; segment < Segments.LABEL_SEGMENTS; segment++) {
                this.label[position][segment] = segment(Segments.outline(segment, x, LABEL_TOP, LABEL_WIDTH,
                        LABEL_HEIGHT, LABEL_THICKNESS, SLANT));
            }
        }
        final var colonX = (cellX(1) + CELL_WIDTH + cellX(2)) / 2 + CELL_HEIGHT / 2 * SLANT;
        this.colon.getChildren().addAll(
                new Rectangle(colonX - DOT / 2 + 0.6, CELL_TOP + CELL_HEIGHT * 0.28, DOT, DOT),
                new Rectangle(colonX - DOT / 2 - 0.6, CELL_TOP + CELL_HEIGHT * 0.68, DOT, DOT));
        getChildren().add(this.colon);
        final var dashX = (cellX(5) + CELL_WIDTH + cellX(6)) / 2 + CELL_HEIGHT / 2 * SLANT;
        this.dash = new Rectangle(dashX - 4, CELL_TOP + CELL_HEIGHT / 2 - 1.5, 8, 3);
        getChildren().add(this.dash);
        createIndicators();
    }

    /// Shows the contents of the display.
    ///
    /// @param display  the contents
    /// @param blinkOn  whether blinking cells are in their visible phase
    void show(final Display display, final boolean blinkOn) {
        for (var cell = 0; cell < Display.CELLS; cell++) {
            final var visible = blinkOn || !display.blinks(cell);
            final var lit = visible ? Segments.digit(display.cells().charAt(cell)) : 0;
            for (var segment = 0; segment < Segments.DIGIT_SEGMENTS; segment++) {
                this.cells[cell][segment].setFill((lit & 1 << segment) != 0 ? LIT : UNLIT);
            }
            this.points[cell].setFill(visible && display.point(cell) ? LIT : UNLIT);
        }
        for (var position = 0; position < 2; position++) {
            final var lit = Segments.label(display.label().charAt(position));
            for (var segment = 0; segment < Segments.LABEL_SEGMENTS; segment++) {
                this.label[position][segment].setFill((lit & 1 << segment) != 0 ? LIT : UNLIT);
            }
        }
        for (final var dot : this.colon.getChildren()) {
            ((Rectangle) dot).setFill(display.colon() ? LIT : UNLIT);
        }
        this.dash.setFill(display.dash() ? LIT : UNLIT);
        this.indicators.forEach((indicator, node) -> node.setVisible(display.indicators().contains(indicator)));
    }

    private static double cellX(final int cell) {
        var x = CELL_LEFT + cell * CELL_PITCH;
        if (cell >= 2) {
            x += CELL_GROUP_GAP;
        }
        if (cell >= 6) {
            x += CELL_GROUP_GAP;
        }
        return x;
    }

    private Polygon segment(final double[] outline) {
        final var polygon = new Polygon(outline);
        polygon.setFill(UNLIT);
        getChildren().add(polygon);
        return polygon;
    }

    private void createIndicators() {
        this.indicators.put(Indicator.AM, text("AM", 14, 36, 10));
        this.indicators.put(Indicator.PM, text("PM", 14, 36, 10));
        final var bars = new Group();
        for (var bar = 0; bar < 4; bar++) {
            final var height = bar == 0 ? 7 : 10;
            bars.getChildren().add(new Rectangle(34 + bar * 4.5, 22 - height, 3, height));
        }
        bars.getChildren().forEach(node -> ((Rectangle) node).setFill(LIT));
        this.indicators.put(Indicator.ALARM, bars);
        final var bell = new SVGPath();
        bell.setContent("M 59 22 L 71 22 L 69 19 L 69 15 Q 69 10 65 10 Q 61 10 61 15 L 61 19 Z "
                + "M 63.5 23 L 66.5 23 L 65 25 Z M 64.3 8.5 L 65.7 8.5 L 65.7 10.5 L 64.3 10.5 Z");
        bell.setFill(LIT);
        this.indicators.put(Indicator.SIGNAL, bell);
        this.indicators.put(Indicator.CONSTANT, text("K", 90, 30, 13));
        this.indicators.put(Indicator.ADD, operatorBox("M 4 7 H 12 M 8 3 V 11"));
        this.indicators.put(Indicator.SUBTRACT, operatorBox("M 4 7 H 12"));
        this.indicators.put(Indicator.MULTIPLY, operatorBox("M 5 4 L 11 10 M 11 4 L 5 10"));
        this.indicators.put(Indicator.DIVIDE, operatorBox("M 4 7 H 12 M 8 3.5 V 4.5 M 8 9.5 V 10.5"));
        this.indicators.put(Indicator.ERROR, text("E", 228, 30, 13));
        for (final var node : this.indicators.values()) {
            node.setVisible(false);
            getChildren().add(node);
        }
    }

    private static Text text(final String content, final double x, final double y, final double size) {
        final var text = new Text(x, y, content);
        text.setFont(Font.font("Arial", FontWeight.BOLD, size));
        text.setFill(LIT);
        return text;
    }

    /// The sign of an operation: a dark box with the sign cut out, as on the LCD.
    private static Node operatorBox(final String sign) {
        final var box = new Rectangle(0, 0, 16, 14);
        box.setFill(LIT);
        final var path = new SVGPath();
        path.setContent(sign);
        path.setStroke(BACKGROUND);
        path.setStrokeWidth(2);
        final var group = new Group(box, path);
        group.setLayoutX(150);
        group.setLayoutY(14);
        return group;
    }
}
