package name.ulbricht.casio.ca53w.watch;

/// The electronic buzzer: the watch reports the sounds, an implementation plays them.
public interface Buzzer {

    /// A short confirmation beep of a key.
    void click();

    /// The hourly time signal, two short beeps.
    void signal();

    /// The stopwatch beep after every ten minutes of measuring.
    void elapsed();

    /// Starts or stops the alarm sound, which goes on until it is stopped.
    ///
    /// @param on `true` to start, `false` to stop
    void alarm(boolean on);
}
