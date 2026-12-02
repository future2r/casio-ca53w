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
import javafx.scene.text.TextAlignment;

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
        final var outer = new Rectangle(4, 0, 344, HEIGHT);
        outer.setArcWidth(92);
        outer.setArcHeight(92);
        outer.setFill(new LinearGradient(0, 0, 1, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#45474a")), new Stop(0.5, Color.web("#2a2b2d")),
                new Stop(1, Color.web("#18191a"))));
        final var inner = new Rectangle(14, 11, 324, 410);
        inner.setArcWidth(70);
        inner.setArcHeight(70);
        inner.setFill(Color.web("#2b2c2e"));
        getChildren().addAll(outer, inner);
    }

    private void drawUpperGlass() {
        getChildren().add(panel(26, 24, 300, 172));
        getChildren().add(text("CASIO", 46, 64, Font.font("Arial Black", FontWeight.BLACK, 25), WHITE));
        final var small = Font.font("Arial", FontWeight.BOLD, 10);
        getChildren().add(text("WATER RESIST", 150, 52, small, BLUE));
        getChildren().add(text("ALARM CHRONO", 150, 65, small, BLUE));
        final var badge = new Rectangle(262, 41, 46, 25);
        badge.setArcWidth(8);
        badge.setArcHeight(8);
        badge.setFill(Color.TRANSPARENT);
        badge.setStroke(GOLD);
        badge.setStrokeWidth(2);
        getChildren().addAll(badge,
                text("WR", 269, 61, Font.font("Arial", FontWeight.BOLD, FontPosture.ITALIC, 18), GOLD));
        final var frame = new Rectangle(40, 77, LcdView.WIDTH + 8, LcdView.HEIGHT + 8);
        frame.setFill(Color.web("#2e3031"));
        getChildren().add(frame);
        this.lcd.setLayoutX(44);
        this.lcd.setLayoutY(81);
        getChildren().add(this.lcd);
        final var side = text("ADJ ▣ ■ MODE/C", 0, 0, Font.font("Arial", FontWeight.BOLD, 8.5), WHITE);
        side.setTextOrigin(VPos.CENTER);
        side.setLayoutX(312 - side.getLayoutBounds().getWidth() / 2);
        side.setLayoutY(135);
        side.setRotate(-90);
        getChildren().add(side);
    }

    private void drawKeyboard() {
        getChildren().add(panel(26, 208, 300, 202));
        final var accent = new Rectangle(34, 214, 284, 2.5);
        accent.setFill(Color.web("#3b6fa6"));
        getChildren().add(accent);
        for (var row = 0; row < ROWS.length; row++) {
            final var centre = KEY_ROW_TOP + row * KEY_ROW_PITCH;
            for (var column = 0; column < ROWS[row].length; column++) {
                drawKey(ROWS[row][column], KEYS_LEFT + column * KEY_PITCH, centre);
            }
            if (row < ROWS.length - 1) {
                final var y = centre + KEY_ROW_PITCH / 2;
                final var line = new Line(34, y, 318, y);
                line.setStroke(DIVIDER);
                line.setStrokeWidth(0.8);
                getChildren().add(line);
            }
        }
        final var below7 = KEY_ROW_TOP + KEY_ROW_PITCH / 2;
        divider("▼ ALM ON·OFF", 42, below7, false);
        divider("DATE/ST·Hour ▲", 310, below7, true);
        divider("SIG ON·OFF ▲", 310, below7 + KEY_ROW_PITCH, true);
        divider("▼ LAP·RESET", 42, below7 + 2 * KEY_ROW_PITCH, false);
        divider("START·STOP ▼", 310, below7 + 2 * KEY_ROW_PITCH, true);
    }

    /// A label on a divider line, cut into the line.
    private void divider(final String label, final double x, final double y, final boolean alignRight) {
        final var text = text(label, 0, 0, Font.font("Arial", FontWeight.BOLD, 7), WHITE);
        text.setTextOrigin(VPos.CENTER);
        final var width = text.getLayoutBounds().getWidth();
        final var left = alignRight ? x - width : x;
        text.setLayoutX(left);
        text.setLayoutY(y);
        final var gap = new Rectangle(left - 3, y - 4, width + 6, 8);
        gap.setFill(GLASS);
        getChildren().addAll(gap, text);
    }

    private void drawKey(final Key key, final double left, final double centre) {
        final Node label;
        if (key == Key.POINT_PM) {
            final var dot = new Rectangle(left + 2.5, centre - 6, 3, 3);
            dot.setFill(WHITE);
            final var pm = text("PM", left, centre + 5, Font.font("Arial", FontWeight.BOLD, 6.5), WHITE);
            label = new Group(dot, pm);
        } else {
            final var symbol = switch (key) {
                case DIVIDE -> "÷";
                case MULTIPLY -> "×";
                case SUBTRACT -> "−";
                case ADD -> "+";
                case EQUALS -> "=";
                default -> Integer.toString(key.digit());
            };
            final var operator = key.digit() < 0;
            final var text = text(symbol, left, centre, Font.font("Arial", FontWeight.BOLD, operator ? 17 : 14),
                    operator ? RED : WHITE);
            text.setTextOrigin(VPos.CENTER);
            label = text;
        }
        final var shape = new Rectangle(left + 13, centre - KEY_HEIGHT / 2, KEY_WIDTH, KEY_HEIGHT);
        shape.setArcWidth(KEY_HEIGHT);
        shape.setArcHeight(KEY_HEIGHT);
        shape.setFill(keyPaint(key));
        connect(shape, key);
        this.keys.put(key, shape);
        getChildren().addAll(label, shape);
    }

    private void drawSideButton(final Key key, final double top) {
        final var shape = new Rectangle(345, top, 12, 30);
        shape.setArcWidth(4);
        shape.setArcHeight(4);
        shape.setFill(keyPaint(key));
        connect(shape, key);
        this.keys.put(key, shape);
        getChildren().add(0, shape);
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

    private static Rectangle panel(final double x, final double y, final double width, final double height) {
        final var panel = new Rectangle(x, y, width, height);
        panel.setArcWidth(36);
        panel.setArcHeight(36);
        panel.setFill(GLASS);
        return panel;
    }

    private static Text text(final String content, final double x, final double y, final Font font,
            final Color color) {
        final var text = new Text(x, y, content);
        text.setFont(font);
        text.setFill(color);
        text.setTextAlignment(TextAlignment.LEFT);
        return text;
    }
}
