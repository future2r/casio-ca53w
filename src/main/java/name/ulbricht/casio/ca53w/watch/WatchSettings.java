package name.ulbricht.casio.ca53w.watch;

import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneOffset;

/// The state of the watch that survives a restart.
///
/// @param offset     the watch time minus UTC; the watch keeps its own time and ignores daylight saving
/// @param hour24     whether the 24-hour format is used
/// @param alarm      the alarm time, in minutes
/// @param alarmOn    whether the daily alarm sounds
/// @param signalOn   whether the hourly time signal sounds
/// @param dualOffset the dual time minus the watch time, whole minutes from 0 to 24 hours
/// @param keyTone    whether the keys beep
public record WatchSettings(Duration offset, boolean hour24, LocalTime alarm, boolean alarmOn,
        boolean signalOn, Duration dualOffset, boolean keyTone) {

    /// Checks the components.
    ///
    /// @param offset     the watch time minus UTC
    /// @param hour24     whether the 24-hour format is used
    /// @param alarm      the alarm time
    /// @param alarmOn    whether the daily alarm sounds
    /// @param signalOn   whether the hourly time signal sounds
    /// @param dualOffset the dual time minus the watch time
    /// @param keyTone    whether the keys beep
    /// @throws IllegalArgumentException if the alarm has seconds or the dual offset is out of range
    public WatchSettings {
        if (alarm.getSecond() != 0 || alarm.getNano() != 0) {
            throw new IllegalArgumentException("Alarm with seconds: " + alarm);
        }
        if (dualOffset.isNegative() || dualOffset.compareTo(Duration.ofDays(1)) >= 0
                || dualOffset.toSecondsPart() != 0 || dualOffset.toNanosPart() != 0) {
            throw new IllegalArgumentException("Dual time offset: " + dualOffset);
        }
    }

    /// Returns the settings of a new watch: the time of the given time zone, 12-hour format, alarm
    /// at 7:00 and off, time signal off, dual time equal to the time, key tone on.
    ///
    /// @param zone the offset of the local time zone
    /// @return the settings
    public static WatchSettings initial(final ZoneOffset zone) {
        return new WatchSettings(Duration.ofSeconds(zone.getTotalSeconds()), false, LocalTime.of(7, 0), false,
                false, Duration.ZERO, true);
    }
}
