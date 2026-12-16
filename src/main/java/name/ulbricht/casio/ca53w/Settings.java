package name.ulbricht.casio.ca53w;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import name.ulbricht.casio.ca53w.watch.WatchSettings;

/// The state of the watch and the window size, stored in a preferences node. The stopwatch is not
/// stored: it is reset at every start.
final class Settings {

    private static final String OFFSET = "time.offset";
    private static final String HOUR24 = "time.hour24";
    private static final String ALARM = "alarm.time";
    private static final String ALARM_ON = "alarm.on";
    private static final String SIGNAL_ON = "signal.on";
    private static final String DUAL_OFFSET = "dualtime.offset";
    private static final String KEY_TONE = "keytone";
    private static final String WIDTH = "window.width";
    private static final String HEIGHT = "window.height";

    private final Preferences node;

    /// Creates the settings on a node.
    ///
    /// @param node the preferences node, `name/ulbricht/casio-ca53w` in the application
    Settings(final Preferences node) {
        this.node = node;
    }

    /// Reads the state of the watch; missing or unreadable values get their initial value.
    ///
    /// @param zone the offset of the local time zone, for the time of a new watch
    /// @return the state
    WatchSettings watch(final ZoneOffset zone) {
        final var initial = WatchSettings.initial(zone);
        return new WatchSettings(
                Duration.ofMillis(this.node.getLong(OFFSET, initial.offset().toMillis())),
                this.node.getBoolean(HOUR24, initial.hour24()),
                alarm(initial.alarm()),
                this.node.getBoolean(ALARM_ON, initial.alarmOn()),
                this.node.getBoolean(SIGNAL_ON, initial.signalOn()),
                dualOffset(initial.dualOffset()),
                this.node.getBoolean(KEY_TONE, initial.keyTone()));
    }

    private LocalTime alarm(final LocalTime initial) {
        try {
            return LocalTime.parse(this.node.get(ALARM, initial.toString())).truncatedTo(ChronoUnit.MINUTES);
        } catch (final DateTimeParseException e) {
            System.err.println("Cannot read setting " + ALARM + ": " + e.getMessage());
            return initial;
        }
    }

    private Duration dualOffset(final Duration initial) {
        final var offset = Duration.ofMinutes(this.node.getInt(DUAL_OFFSET, (int) initial.toMinutes()));
        return offset.isNegative() || offset.compareTo(Duration.ofDays(1)) >= 0 ? initial : offset;
    }

    /// Stores the state of the watch.
    ///
    /// @param settings the state
    void saveWatch(final WatchSettings settings) {
        this.node.putLong(OFFSET, settings.offset().toMillis());
        this.node.putBoolean(HOUR24, settings.hour24());
        this.node.put(ALARM, settings.alarm().toString());
        this.node.putBoolean(ALARM_ON, settings.alarmOn());
        this.node.putBoolean(SIGNAL_ON, settings.signalOn());
        this.node.putInt(DUAL_OFFSET, (int) settings.dualOffset().toMinutes());
        this.node.putBoolean(KEY_TONE, settings.keyTone());
        flush();
    }

    /// Returns the stored width of the window content.
    ///
    /// @param initial the width if none is stored
    /// @param max     the largest width that fits on the screen
    /// @return the width in pixels
    double width(final double initial, final double max) {
        return Math.min(this.node.getDouble(WIDTH, initial), max);
    }

    /// Returns the stored height of the window content.
    ///
    /// @param initial the height if none is stored
    /// @param max     the largest height that fits on the screen
    /// @return the height in pixels
    double height(final double initial, final double max) {
        return Math.min(this.node.getDouble(HEIGHT, initial), max);
    }

    /// Stores the size of the window content.
    ///
    /// @param width  the width in pixels
    /// @param height the height in pixels
    void saveWindow(final double width, final double height) {
        this.node.putDouble(WIDTH, width);
        this.node.putDouble(HEIGHT, height);
        flush();
    }

    private void flush() {
        try {
            this.node.flush();
        } catch (final BackingStoreException e) {
            System.err.println("Cannot write settings " + this.node.absolutePath() + ": " + e);
        }
    }
}
