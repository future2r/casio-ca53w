package name.ulbricht.casio.ca53w.watch;

/// The modes in the order in which `MODE/C` switches through them.
public enum Mode {

    /// Time and calendar.
    TIME,

    /// Calculator.
    CALCULATOR,

    /// Daily alarm and hourly time signal.
    ALARM,

    /// Second time zone.
    DUAL_TIME,

    /// Stopwatch.
    STOPWATCH;

    /// Returns the mode that follows this one.
    ///
    /// @return the next mode; after the stopwatch the time
    public Mode next() {
        final var modes = values();
        return modes[(ordinal() + 1) % modes.length];
    }
}
