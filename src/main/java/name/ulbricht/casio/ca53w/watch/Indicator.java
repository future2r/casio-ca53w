package name.ulbricht.casio.ca53w.watch;

/// The fixed symbols of the LCD besides the digits.
public enum Indicator {

    /// `AM` before noon in the 12-hour format.
    AM,

    /// `PM` after noon in the 12-hour format.
    PM,

    /// The alarm-on mark (four bars).
    ALARM,

    /// The bell of the hourly time signal.
    SIGNAL,

    /// `K`: a calculator constant is set.
    CONSTANT,

    /// The sign of a pending addition.
    ADD,

    /// The sign of a pending subtraction.
    SUBTRACT,

    /// The sign of a pending multiplication.
    MULTIPLY,

    /// The sign of a pending division.
    DIVIDE,

    /// `E`: the calculation overflowed.
    ERROR
}
