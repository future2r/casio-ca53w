package name.ulbricht.casio.ca53w.watch;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;

/// The stopwatch: 1/100 second, up to 23:59'59.99, then it starts again at zero.
///
/// `+` starts and stops; `0` takes a lap time while running, releases a shown lap time, and resets
/// when stopped. Stopping while a lap time is shown records the time of the second runner.
final class Stopwatch {

    private static final Duration RANGE = Duration.ofDays(1);

    private final InstantSource clock;
    private Duration accumulated = Duration.ZERO;
    private Instant started;
    private Duration lap;

    /// Creates a reset stopwatch.
    ///
    /// @param clock the time source
    Stopwatch(final InstantSource clock) {
        this.clock = clock;
    }

    /// `+`: starts or stops.
    void startStop() {
        if (this.started == null) {
            this.started = this.clock.instant();
        } else {
            this.accumulated = total();
            this.started = null;
        }
    }

    /// `0`: lap, lap release or reset.
    void lapReset() {
        if (this.lap != null) {
            this.lap = null;
        } else if (this.started != null) {
            this.lap = elapsed();
        } else {
            this.accumulated = Duration.ZERO;
        }
    }

    /// Releases a shown lap time, when leaving the mode.
    void releaseLap() {
        this.lap = null;
    }

    /// Returns the measured time.
    ///
    /// @return the time, below 24 hours
    Duration elapsed() {
        return Duration.ofNanos(total().toNanos() % RANGE.toNanos());
    }

    /// The measured time without the limit of 24 hours. A clock set back to before the start counts as
    /// no time, so that the result is never negative.
    private Duration total() {
        if (this.started == null) {
            return this.accumulated;
        }
        final var running = Duration.between(this.started, this.clock.instant());
        return running.isNegative() ? this.accumulated : this.accumulated.plus(running);
    }

    /// Returns the time on the display: the lap time while one is shown, otherwise the measured time.
    ///
    /// @return the shown time
    Duration shown() {
        return this.lap != null ? this.lap : elapsed();
    }

    /// Tells whether the stopwatch runs.
    ///
    /// @return whether it measures
    boolean running() {
        return this.started != null;
    }

    /// Tells whether a lap time is shown (`LA`).
    ///
    /// @return whether a lap time is shown
    boolean lapShown() {
        return this.lap != null;
    }
}
