package name.ulbricht.casio.ca53w.watch;

/// The keys of the watch: the sixteen keys on the front and the two buttons on the right side.
///
/// The labels between the key rows name the functions outside the calculator mode: `4` switches the
/// alarm on and off, `÷` shows the calendar and the stopwatch hours while it is held, `×` switches the
/// hourly time signal, `0` takes lap times and resets the stopwatch, `+` starts and stops it.
public enum Key {

    /// Digit 0; stopwatch lap and reset, seconds reset while setting the time.
    DIGIT_0,

    /// Digit 1.
    DIGIT_1,

    /// Digit 2.
    DIGIT_2,

    /// Digit 3.
    DIGIT_3,

    /// Digit 4; switches the alarm on and off in the alarm mode.
    DIGIT_4,

    /// Digit 5.
    DIGIT_5,

    /// Digit 6.
    DIGIT_6,

    /// Digit 7.
    DIGIT_7,

    /// Digit 8.
    DIGIT_8,

    /// Digit 9.
    DIGIT_9,

    /// Decimal point in the calculator, PM while setting a time; labelled `■ PM`.
    POINT_PM,

    /// `=`.
    EQUALS,

    /// `+`; starts and stops the stopwatch, switches between 12- and 24-hour format while setting.
    ADD,

    /// `−`.
    SUBTRACT,

    /// `×`; switches the hourly time signal on and off in the alarm mode.
    MULTIPLY,

    /// `÷`; shows the calendar or the stopwatch hours while held.
    DIVIDE,

    /// Upper side button `MODE/C` (A in the Japanese guide, C in the English one): next mode,
    /// next digit while setting, clear in the calculator.
    MODE,

    /// Lower side button `ADJ` (B): starts and ends setting, switches the key tone in the calculator.
    ADJUST;

    /// Returns the digit of a digit key.
    ///
    /// @return the digit 0 to 9, or -1 for the other keys
    public int digit() {
        return ordinal() <= DIGIT_9.ordinal() ? ordinal() : -1;
    }
}
