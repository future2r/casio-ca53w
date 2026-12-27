package name.ulbricht.casio.ca53w.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.shape.Shape;

import org.junit.jupiter.api.Test;

import name.ulbricht.casio.ca53w.watch.Display;
import name.ulbricht.casio.ca53w.watch.Indicator;
import name.ulbricht.casio.ca53w.watch.Key;

/// The drawn keys and the LCD, without a window.
class WatchViewTest {

    private static final Color LIT = Color.web("#1d1f20");

    private final List<Key> pressed = new ArrayList<>();
    private final List<Key> released = new ArrayList<>();
    private final WatchView view = new WatchView(this.pressed::add, this.released::add);
    private final LcdView lcd = new LcdView();

    /// Returns the shapes of the keys row by row, the side buttons last.
    private List<Rectangle> keyShapes() {
        return this.view.getChildren().stream()
                .filter(node -> node.getOnMousePressed() != null)
                .map(Rectangle.class::cast)
                .sorted(Comparator.comparing((final Rectangle shape) -> shape.getX() > 340)
                        .thenComparing(Rectangle::getY).thenComparing(Rectangle::getX))
                .toList();
    }

    private void show(final String cells, final int points, final Set<Indicator> indicators) {
        this.lcd.show(new Display(cells, points, false, false, "  ", indicators, 0), true);
    }

    private void showBlinking(final String cells, final int blinking, final boolean blinkOn) {
        this.lcd.show(new Display(cells, 0, false, false, "  ", Set.of(), blinking), blinkOn);
    }

    private long lit(final Class<? extends Shape> type) {
        return this.lcd.getChildren().stream().filter(type::isInstance).map(type::cast)
                .filter(shape -> LIT.equals(shape.getFill())).count();
    }

    private List<Node> visible() {
        return this.lcd.getChildren().stream().filter(Node::isVisible).toList();
    }

    @Test
    void everyShapeOperatesItsKey() {
        final var expected = List.of(Key.DIGIT_7, Key.DIGIT_8, Key.DIGIT_9, Key.DIVIDE,
                Key.DIGIT_4, Key.DIGIT_5, Key.DIGIT_6, Key.MULTIPLY,
                Key.DIGIT_1, Key.DIGIT_2, Key.DIGIT_3, Key.SUBTRACT,
                Key.DIGIT_0, Key.POINT_PM, Key.EQUALS, Key.ADD,
                Key.MODE, Key.ADJUST);
        for (final var shape : keyShapes()) {
            shape.getOnMousePressed().handle(null);
        }
        assertEquals(expected, this.pressed);
        assertEquals(List.of(), this.released);
        for (final var shape : keyShapes()) {
            shape.getOnMouseReleased().handle(null);
        }
        assertEquals(expected, this.released);
    }

    @Test
    void everyKeyIsShownPressed() {
        for (final var key : Key.values()) {
            final var before = keyShapes().stream().map(Shape::getFill).toList();
            this.view.setPressed(key, true);
            assertNotEquals(before, keyShapes().stream().map(Shape::getFill).toList(), key.name());
            this.view.setPressed(key, false);
            assertEquals(before, keyShapes().stream().map(Shape::getFill).toList(), key.name());
        }
    }

    @Test
    void blinkingCellsDisappearInTheDarkPhase() {
        showBlinking("8      1", 0b0000_0001, true);
        assertEquals(9, lit(Polygon.class));
        showBlinking("8      1", 0b0000_0001, false);
        assertEquals(2, lit(Polygon.class));
    }

    @Test
    void decimalPointFollowsItsCell() {
        show("      15", 0, Set.of());
        assertEquals(0, lit(Rectangle.class));
        show("      15", 0b0100_0000, Set.of());
        assertEquals(1, lit(Rectangle.class));
    }

    @Test
    void everyIndicatorHasItsSymbol() {
        show("        ", 0, Set.of());
        final var always = visible();
        final var symbols = new ArrayList<Node>();
        for (final var indicator : Indicator.values()) {
            show("        ", 0, Set.of(indicator));
            final var shown = new ArrayList<>(visible());
            shown.removeAll(always);
            assertEquals(1, shown.size(), indicator.name());
            symbols.add(shown.getFirst());
        }
        assertEquals(Indicator.values().length, Set.copyOf(symbols).size());
        // The operator signs from left to right as in the guide
        final var signs = List.of(Indicator.DIVIDE, Indicator.MULTIPLY, Indicator.SUBTRACT, Indicator.ADD);
        final var positions = signs.stream().map(sign -> symbols.get(sign.ordinal()).getLayoutX()).toList();
        assertEquals(positions.stream().distinct().sorted().toList(), positions);
    }
}
