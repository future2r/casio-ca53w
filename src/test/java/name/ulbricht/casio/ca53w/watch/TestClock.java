package name.ulbricht.casio.ca53w.watch;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

/// A clock that only moves when told.
final class TestClock implements InstantSource {

    private Instant now;

    TestClock(final LocalDateTime start) {
        this.now = start.toInstant(ZoneOffset.UTC);
    }

    @Override
    public Instant instant() {
        return this.now;
    }

    void advance(final Duration duration) {
        this.now = this.now.plus(duration);
    }
}
