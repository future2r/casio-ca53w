package name.ulbricht.casio.ca53w.ui;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

import javafx.geometry.VPos;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.Paint;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontPosture;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

import name.ulbricht.casio.ca53w.watch.Display;
import name.ulbricht.casio.ca53w.watch.Key;

/// The head of the CA-53W-1 seen from the front: resin case, the glass with the brand, the LCD and
/// the keyboard, and the two buttons on the right side. Everything is drawn in a fixed coordinate
/// system of [#WIDTH] × [#HEIGHT] units (tenths of a millimetre) and scales without loss.
public final class WatchView extends Group {

    /// Width of the drawing in units, the side buttons included.
    public static final double WIDTH = 360;

    /// Height of the drawing in units.
    public static final double HEIGHT = 432;

    private static final Color GLASS = Color.web("#0c0d0e");
    private static final Color WHITE = Color.web("#e8e8e6");
    private static final Color BLUE = Color.web("#3f9be0");
    private static final Color GOLD = Color.web("#d6a548");
    private static final Color RED = Color.web("#e2483b");
    private static final Color KEY = Color.web("#6d6f73");
    private static final Color KEY_PRESSED = Color.web("#46484b");
    private static final Color DIVIDER = Color.web("#5b5d60");

    private static final double GLASS_CORNER = 36;
    private static final double KEYS_LEFT = 36;
    private static final double KEY_PITCH = 70;
    private static final double KEY_ROW_TOP = 236;
    private static final double KEY_ROW_PITCH = 48;
    private static final double KEY_WIDTH = 46;
    private static final double KEY_HEIGHT = 16;

    /// The keys of the keyboard row by row, with their labels.
    private static final Key[][] ROWS = {
        {Key.DIGIT_7, Key.DIGIT_8, Key.DIGIT_9, Key.DIVIDE},
        {Key.DIGIT_4, Key.DIGIT_5, Key.DIGIT_6, Key.MULTIPLY},
        {Key.DIGIT_1, Key.DIGIT_2, Key.DIGIT_3, Key.SUBTRACT},
        {Key.DIGIT_0, Key.POINT_PM, Key.EQUALS, Key.ADD},
    };

    private final LcdView lcd = new LcdView();
    private final Map<Key, Rectangle> keys = new EnumMap<>(Key.class);
    private final Consumer<Key> onPress;
    private final Consumer<Key> onRelease;

    /// Creates the view.
    ///
    /// @param onPress   called when a key is pressed with the mouse
    /// @param onRelease called when it is released
    public WatchView(final Consumer<Key> onPress, final Consumer<Key> onRelease) {
        this.onPress = onPress;
        this.onRelease = onRelease;
        drawCase();
        drawUpperGlass();
        drawKeyboard();
        drawSideButton(Key.MODE, 214);
        drawSideButton(Key.ADJUST, 292);
    }

    /// Shows the contents of the LCD.
    ///
    /// @param display the contents
    /// @param blinkOn whether blinking digits are in their visible phase
    public void show(final Display display, final boolean blinkOn) {
        this.lcd.show(display, blinkOn);
    }

    /// Shows a key pressed or released, for input from the PC keyboard.
    ///
    /// @param key     the key
    /// @param pressed whether it is down
    public void setPressed(final Key key, final boolean pressed) {
        final var shape = this.keys.get(key);
        shape.setFill(pressed ? KEY_PRESSED : keyPaint(key));
        shape.setTranslateY(pressed ? 0.8 : 0);
    }

    private void drawCase() {
        final var edge = new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#45474a")), new Stop(0.5, Color.web("#2a2b2d")),
                new Stop(1, Color.web("#18191a")));
        getChildren().addAll(
                rounded(new Rectangle(4, 0, 344, HEIGHT), 92, edge),
                rounded(new Rectangle(14, 11, 324, 410), 70, Color.web("#2b2c2e")));
    }

    private void drawUpperGlass() {
        getChildren().add(rounded(new Rectangle(26, 24, 300, 172), GLASS_CORNER, GLASS));
        drawBrand();
        drawLcd();
        drawSideButtonLabel();
    }

    private void drawBrand() {
        final var badge = rounded(new Rectangle(262, 41, 46, 25), 8, Color.TRANSPARENT);
        badge.setStroke(GOLD);
        badge.setStrokeWidth(2);
        getChildren().addAll(
                text("CASIO", 46, 64, Font.font("Arial Black", FontWeight.BLACK, 25), WHITE),
                text("WATER RESIST", 150, 52, bold(10), BLUE),
                text("ALARM CHRONO", 150, 65, bold(10), BLUE),
                badge,
                text("WR", 269, 61, Font.font("Arial", FontWeight.BOLD, FontPosture.ITALIC, 18), GOLD));
    }

    private void drawLcd() {
        final var frame = new Rectangle(40, 77, LcdView.WIDTH + 8, LcdView.HEIGHT + 8);
        frame.setFill(Color.web("#2e3031"));
        this.lcd.setLayoutX(44);
        this.lcd.setLayoutY(81);
        getChildren().addAll(frame, this.lcd);
    }

    /// The vertical label at the right edge of the glass that names the side buttons.
    private void drawSideButtonLabel() {
        final var label = text("ADJ ▣ ■ MODE/C", 0, 0, bold(8.5), WHITE);
        label.setTextOrigin(VPos.CENTER);
        label.setLayoutX(312 - label.getLayoutBounds().getWidth() / 2);
        label.setLayoutY(135);
        label.setRotate(-90);
        getChildren().add(label);
    }

    private void drawKeyboard() {
        getChildren().add(rounded(new Rectangle(26, 208, 300, 202), GLASS_CORNER, GLASS));
        final var accent = new Rectangle(34, 214, 284, 2.5);
        accent.setFill(Color.web("#3b6fa6"));
        getChildren().add(accent);
        for (var row = 0; row < ROWS.length; row++) {
            final var centre = KEY_ROW_TOP + row * KEY_ROW_PITCH;
            for (var column = 0; column < ROWS[row].length; column++) {
                drawKey(ROWS[row][column], KEYS_LEFT + column * KEY_PITCH, centre);
            }
            if (row < ROWS.length - 1) {
                drawDividerLine(centre + KEY_ROW_PITCH / 2);
            }
        }
        final var below7 = KEY_ROW_TOP + KEY_ROW_PITCH / 2;
        final var below4 = below7 + KEY_ROW_PITCH;
        final var below1 = below4 + KEY_ROW_PITCH;
        drawLeftDividerLabel("▼ ALM ON·OFF", below7);
        drawRightDividerLabel("DATE/ST·Hour ▲", below7);
        drawRightDividerLabel("SIG ON·OFF ▲", below4);
        drawLeftDividerLabel("▼ LAP·RESET", below1);
        drawRightDividerLabel("START·STOP ▼", below1);
    }

    private void drawDividerLine(final double y) {
        final var line = new Line(34, y, 318, y);
        line.setStroke(DIVIDER);
        line.setStrokeWidth(0.8);
        getChildren().add(line);
    }

    private void drawLeftDividerLabel(final String label, final double y) {
        drawDividerLabel(dividerText(label), 42, y);
    }

    private void drawRightDividerLabel(final String label, final double y) {
        final var text = dividerText(label);
        drawDividerLabel(text, 310 - text.getLayoutBounds().getWidth(), y);
    }

    private static Text dividerText(final String label) {
        final var text = text(label, 0, 0, bold(7), WHITE);
        text.setTextOrigin(VPos.CENTER);
        return text;
    }

    /// Draws a label on a divider line, cut into the line.
    private void drawDividerLabel(final Text text, final double left, final double y) {
        text.setLayoutX(left);
        text.setLayoutY(y);
        final var gap = new Rectangle(left - 3, y - 4, text.getLayoutBounds().getWidth() + 6, 8);
        gap.setFill(GLASS);
        getChildren().addAll(gap, text);
    }

    private void drawKey(final Key key, final double left, final double centre) {
        final var label = key == Key.POINT_PM ? pointPmLabel(left, centre) : symbolLabel(key, left, centre);
        final var shape = rounded(new Rectangle(left + 13, centre - KEY_HEIGHT / 2, KEY_WIDTH, KEY_HEIGHT),
                KEY_HEIGHT, keyPaint(key));
        connect(shape, key);
        this.keys.put(key, shape);
        getChildren().addAll(label, shape);
    }

    private static Node pointPmLabel(final double left, final double centre) {
        final var point = new Rectangle(left + 2.5, centre - 6, 3, 3);
        point.setFill(WHITE);
        return new Group(point, text("PM", left, centre + 5, bold(6.5), WHITE));
    }

    /// The label of a digit, or the larger red sign of an operator.
    private static Node symbolLabel(final Key key, final double left, final double centre) {
        final var symbol = switch (key) {
            case DIVIDE -> "÷";
            case MULTIPLY -> "×";
            case SUBTRACT -> "−";
            case ADD -> "+";
            case EQUALS -> "=";
            default -> Integer.toString(key.digit());
        };
        final var operator = key.digit() < 0;
        final var text = text(symbol, left, centre, bold(operator ? 17 : 14), operator ? RED : WHITE);
        text.setTextOrigin(VPos.CENTER);
        return text;
    }

    private void drawSideButton(final Key key, final double top) {
        final var shape = rounded(new Rectangle(345, top, 12, 30), 4, keyPaint(key));
        connect(shape, key);
        this.keys.put(key, shape);
        // Behind the case
        getChildren().addFirst(shape);
    }

    private static Paint keyPaint(final Key key) {
        if (key == Key.MODE || key == Key.ADJUST) {
            return new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE, new Stop(0, Color.web("#1c1d1e")),
                    new Stop(0.6, Color.web("#3e4043")), new Stop(1, Color.web("#2a2b2d")));
        }
        return new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE, new Stop(0, Color.web("#8a8c90")),
                new Stop(0.5, KEY), new Stop(1, Color.web("#505255")));
    }

    private void connect(final Node shape, final Key key) {
        shape.setOnMousePressed(event -> {
            setPressed(key, true);
            this.onPress.accept(key);
        });
        shape.setOnMouseReleased(event -> {
            setPressed(key, false);
            this.onRelease.accept(key);
        });
    }

    /// Rounds the corners of a rectangle and fills it.
    private static Rectangle rounded(final Rectangle rectangle, final double corner, final Paint fill) {
        rectangle.setArcWidth(corner);
        rectangle.setArcHeight(corner);
        rectangle.setFill(fill);
        return rectangle;
    }

    private static Font bold(final double size) {
        return Font.font("Arial", FontWeight.BOLD, size);
    }

    private static Text text(final String content, final double x, final double y, final Font font,
            final Color color) {
        final var text = new Text(x, y, content);
        text.setFont(font);
        text.setFill(color);
        return text;
    }
}
