package name.ulbricht.casio.ca53w.ui;

import java.util.Optional;

import javafx.scene.input.KeyCode;

import name.ulbricht.casio.ca53w.watch.Key;

/// The keys of the PC keyboard that operate the watch. The numeric keypad matches the watch best;
/// `Esc` or `M` is `MODE/C`, the space bar or `A` is `ADJ`.
public final class KeyboardMapping {

    private KeyboardMapping() {
    }

    /// Returns the watch key for a PC key.
    ///
    /// @param code the code of the PC key
    /// @return the watch key, or nothing if the PC key has no function
    public static Optional<Key> of(final KeyCode code) {
        return Optional.ofNullable(switch (code) {
            case DIGIT0, NUMPAD0 -> Key.DIGIT_0;
            case DIGIT1, NUMPAD1 -> Key.DIGIT_1;
            case DIGIT2, NUMPAD2 -> Key.DIGIT_2;
            case DIGIT3, NUMPAD3 -> Key.DIGIT_3;
            case DIGIT4, NUMPAD4 -> Key.DIGIT_4;
            case DIGIT5, NUMPAD5 -> Key.DIGIT_5;
            case DIGIT6, NUMPAD6 -> Key.DIGIT_6;
            case DIGIT7, NUMPAD7 -> Key.DIGIT_7;
            case DIGIT8, NUMPAD8 -> Key.DIGIT_8;
            case DIGIT9, NUMPAD9 -> Key.DIGIT_9;
            case DECIMAL, PERIOD, COMMA, P -> Key.POINT_PM;
            case ENTER, EQUALS -> Key.EQUALS;
            case ADD, PLUS -> Key.ADD;
            case SUBTRACT, MINUS -> Key.SUBTRACT;
            case MULTIPLY, ASTERISK, X -> Key.MULTIPLY;
            case DIVIDE, SLASH -> Key.DIVIDE;
            case ESCAPE, M -> Key.MODE;
            case SPACE, A -> Key.ADJUST;
            default -> null;
        });
    }
}
