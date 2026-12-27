package name.ulbricht.casio.ca53w.watch;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.Set;

import name.ulbricht.casio.ca53w.calc.Calculator;
import name.ulbricht.casio.ca53w.calc.Operator;

/// The watch: modes, keys, time keeping and the contents of the LCD.
///
/// The watch is driven from outside: [#press(Key)] and [#release(Key)] for the keys, [#tick()] at
/// short intervals for the alarm, the time signals and the automatic return to the time. All times
/// come from the injected [InstantSource]; the watch keeps its own time as an offset to it.
public final class Watch {

    /// Without input the calculator, the alarm mode and every setting return to the time after this.
    static final Duration AUTO_RETURN = Duration.ofMinutes(3);

    /// Length of the alarm sound.
    static final Duration ALARM_LENGTH = Duration.ofSeconds(20);

    /// The stopwatch beeps after every such interval.
    private static final Duration ELAPSED_SIGNAL = Duration.ofMinutes(10);

    /// Longer gaps between two ticks (a suspended computer) do not trigger alarms or signals.
    private static final Duration MAX_TICK_GAP = Duration.ofSeconds(5);

    private static final int MINUTES_PER_DAY = 1440;

    private final InstantSource clock;
    private final Buzzer buzzer;
    private final Calculator calculator = new Calculator();
    private final Stopwatch stopwatch;
    private final EnumSet<Key> held = EnumSet.noneOf(Key.class);

    private Duration offset;
    private HourFormat hourFormat;
    private LocalTime alarm;
    private boolean alarmOn;
    private boolean signalOn;
    private Duration dualOffset;
    private boolean keyTone;

    private Mode mode = Mode.TIME;
    /// Whether the mode has been used; then `MODE/C` returns to the time instead of going on to the next mode.
    private boolean operated;
    /// The time being set, or `null`.
    private Setting setting;
    private Instant lastInput;
    private Instant lastTick;
    private Duration lastElapsed = Duration.ZERO;
    /// The end of the sounding alarm, or `null`.
    private Instant alarmUntil;
    private boolean soundCheck;

    /// Creates a watch in the time mode.
    ///
    /// @param clock    the time source, the system clock in the application
    /// @param buzzer   plays the sounds
    /// @param settings the saved state
    public Watch(final InstantSource clock, final Buzzer buzzer, final WatchSettings settings) {
        this.clock = clock;
        this.buzzer = buzzer;
        this.stopwatch = new Stopwatch(clock);
        this.offset = settings.offset();
        this.hourFormat = settings.hour24() ? HourFormat.TWENTY_FOUR_HOURS : HourFormat.TWELVE_HOURS;
        this.alarm = settings.alarm();
        this.alarmOn = settings.alarmOn();
        this.signalOn = settings.signalOn();
        this.dualOffset = settings.dualOffset();
        this.keyTone = settings.keyTone();
        this.lastInput = clock.instant();
        this.lastTick = this.lastInput;
    }

    /// Returns the state that survives a restart.
    ///
    /// @return the current settings
    public WatchSettings settings() {
        return new WatchSettings(this.offset, this.hourFormat == HourFormat.TWENTY_FOUR_HOURS, this.alarm,
                this.alarmOn, this.signalOn, this.dualOffset, this.keyTone);
    }

    /// Returns the current mode.
    ///
    /// @return the mode
    public Mode mode() {
        return this.mode;
    }

    /// Tells whether a time is being set; then holding `MODE/C` moves the blinking digit quickly.
    ///
    /// @return whether digits blink
    public boolean isSetting() {
        return this.setting != null;
    }

    /// Tells whether the alarm sounds; then the next key only stops it.
    ///
    /// @return whether the alarm sounds
    public boolean isAlarmSounding() {
        return this.alarmUntil != null;
    }

    /// Returns the time of the watch.
    ///
    /// @return the date and time shown in the time mode
    public LocalDateTime now() {
        return timeAt(this.clock.instant());
    }

    private LocalDateTime timeAt(final Instant instant) {
        return LocalDateTime.ofInstant(instant.plus(this.offset), ZoneOffset.UTC);
    }

    /// Presses a key. While the alarm sounds, any key only stops it.
    ///
    /// @param key the key
    public void press(final Key key) {
        this.lastInput = this.clock.instant();
        if (isAlarmSounding()) {
            stopAlarm();
            return;
        }
        this.held.add(key);
        if (startsSoundCheck(key)) {
            this.soundCheck = true;
            this.operated = true;
            this.buzzer.alarm(true);
            return;
        }
        if (isConfirmed(key)) {
            this.buzzer.click();
        }
        if (this.setting != null) {
            pressWhileSetting(key);
        } else {
            pressInMode(key);
        }
    }

    /// Releases a key.
    ///
    /// @param key the key
    public void release(final Key key) {
        this.held.remove(key);
        if (this.soundCheck && (key == Key.DIGIT_0 || key == Key.ADD)) {
            this.soundCheck = false;
            stopAlarm();
        }
    }

    /// Tells whether a key completes `0` and `+` held together in the alarm mode, which plays the alarm sound.
    private boolean startsSoundCheck(final Key key) {
        return this.mode == Mode.ALARM && this.setting == null
                && (key == Key.DIGIT_0 || key == Key.ADD)
                && this.held.contains(Key.DIGIT_0) && this.held.contains(Key.ADD);
    }

    /// Tells whether a click confirms the key: with the key tone switched on, except for the key that
    /// switches it, and always for the keys that operate the stopwatch.
    private boolean isConfirmed(final Key key) {
        final var operatesStopwatch = this.mode == Mode.STOPWATCH && (key == Key.ADD || key == Key.DIGIT_0);
        final var switchesKeyTone = this.mode == Mode.CALCULATOR && key == Key.ADJUST;
        return operatesStopwatch || this.keyTone && !switchesKeyTone;
    }

    private void pressInMode(final Key key) {
        switch (this.mode) {
            case TIME -> pressTime(key);
            case CALCULATOR -> pressCalculator(key);
            case ALARM -> pressAlarm(key);
            case DUAL_TIME -> pressDualTime(key);
            case STOPWATCH -> pressStopwatch(key);
            default -> throw new IllegalStateException(this.mode.name());
        }
    }

    private void pressTime(final Key key) {
        switch (key) {
            case MODE -> nextMode();
            case ADJUST -> this.setting = Setting.ofTimeAndDate(runningMinute(), now(), this.hourFormat);
            default -> {
                // ÷ shows the calendar while held; the other keys have no function here
            }
        }
    }

    private void pressCalculator(final Key key) {
        switch (key) {
            case MODE -> {
                if (!this.calculator.clear()) {
                    nextMode();
                }
            }
            case ADJUST -> {
                this.keyTone = !this.keyTone;
                if (this.keyTone) {
                    this.buzzer.click();
                }
            }
            case POINT_PM -> this.calculator.point();
            case EQUALS -> this.calculator.equals();
            case ADD -> this.calculator.operator(Operator.ADD);
            case SUBTRACT -> this.calculator.operator(Operator.SUBTRACT);
            case MULTIPLY -> this.calculator.operator(Operator.MULTIPLY);
            case DIVIDE -> this.calculator.operator(Operator.DIVIDE);
            default -> this.calculator.digit(key.digit());
        }
        if (key != Key.MODE) {
            this.operated = true;
        }
    }

    private void pressAlarm(final Key key) {
        switch (key) {
            case MODE -> nextMode();
            case ADJUST -> this.setting = Setting.ofTime(runningMinute(), this.alarm, this.hourFormat);
            case DIGIT_4 -> {
                this.alarmOn = !this.alarmOn;
                this.operated = true;
            }
            case MULTIPLY -> {
                this.signalOn = !this.signalOn;
                this.operated = true;
            }
            default -> {
                // no function
            }
        }
    }

    private void pressDualTime(final Key key) {
        switch (key) {
            case MODE -> nextMode();
            case ADJUST -> this.setting = Setting.ofTime(runningMinute(), dualTime(), this.hourFormat);
            default -> {
                // no function
            }
        }
    }

    private void pressStopwatch(final Key key) {
        switch (key) {
            case MODE -> nextMode();
            case ADD -> this.stopwatch.startStop();
            case DIGIT_0 -> this.stopwatch.lapReset();
            default -> {
                // ÷ shows the hours while held; the other keys have no function here
            }
        }
    }

    private void pressWhileSetting(final Key key) {
        carryMinutes();
        final var onSeconds = this.setting.field() == Setting.Field.SECONDS;
        switch (key) {
            case MODE -> this.setting.nextField();
            case ADJUST -> finishSetting();
            case POINT_PM -> this.setting.toggleMeridiem();
            case ADD -> {
                if (onSeconds) {
                    this.hourFormat = this.hourFormat.other();
                    this.setting.changeHourFormat(this.hourFormat);
                }
            }
            case DIGIT_0, DIGIT_1, DIGIT_2, DIGIT_3, DIGIT_4, DIGIT_5, DIGIT_6, DIGIT_7, DIGIT_8, DIGIT_9 -> {
                if (!onSeconds) {
                    this.setting.enterDigit(key.digit(), runningMinute());
                } else if (key == Key.DIGIT_0) {
                    resetSeconds();
                }
            }
            default -> {
                // no function
            }
        }
    }

    /// Sets the seconds to 00: 0 to 29 seconds are dropped, 30 to 59 seconds round up to the next minute.
    /// The values already entered stay.
    private void resetSeconds() {
        final var minute = runningMinute();
        setNow(now().getSecond() >= 30 ? minute.plusMinutes(1) : minute);
        // Reaching the minute this way must not trigger an alarm or signal
        this.lastTick = this.clock.instant();
        carryMinutes();
    }

    /// Adds the minutes that passed to the time being set; the alarm time stands still.
    private void carryMinutes() {
        if (this.mode != Mode.ALARM) {
            this.setting.carryMinutes(runningMinute());
        }
    }

    private void finishSetting() {
        if (this.mode != Mode.ALARM) {
            this.setting.carryAllMinutes(runningMinute());
        }
        final var entered = this.setting.enteredTime();
        this.setting = null;
        switch (this.mode) {
            case TIME -> changeTime(entered);
            case ALARM -> {
                this.alarm = entered.toLocalTime();
                this.alarmOn = true;
                this.operated = true;
            }
            case DUAL_TIME -> {
                final var time = runningMinute().toLocalTime();
                this.dualOffset = wholeDay(ChronoUnit.MINUTES.between(time, entered.toLocalTime()));
                this.operated = true;
            }
            default -> throw new IllegalStateException(this.mode.name());
        }
    }

    /// Changes the time to an entered minute; the seconds go on and the dual time stays as it is.
    private void changeTime(final LocalDateTime minute) {
        final var now = now();
        final var changed = minute.withSecond(now.getSecond()).withNano(now.getNano());
        setNow(changed);
        this.dualOffset = wholeDay(this.dualOffset.toMinutes() - ChronoUnit.MINUTES.between(now, changed));
    }

    /// Returns a difference in minutes as a duration from 0 to below 24 hours.
    private static Duration wholeDay(final long minutes) {
        return Duration.ofMinutes(Math.floorMod(minutes, MINUTES_PER_DAY));
    }

    private void setNow(final LocalDateTime time) {
        this.offset = Duration.between(this.clock.instant(), time.toInstant(ZoneOffset.UTC));
    }

    private LocalDateTime runningMinute() {
        return now().truncatedTo(ChronoUnit.MINUTES);
    }

    private void nextMode() {
        if (this.mode == Mode.STOPWATCH) {
            this.stopwatch.releaseLap();
        }
        this.mode = this.operated ? Mode.TIME : this.mode.next();
        this.operated = false;
    }

    private void stopAlarm() {
        this.alarmUntil = null;
        this.buzzer.alarm(false);
    }

    private LocalTime dualTime() {
        return now().plus(this.dualOffset).toLocalTime();
    }

    /// Advances the watch to the current time: starts and ends the alarm, sounds the time signals and
    /// returns to the time mode after a while without input. Call it about every 10 ms.
    public void tick() {
        final var instant = this.clock.instant();
        final var gap = Duration.between(this.lastTick, instant);
        final var continuous = !gap.isNegative() && gap.compareTo(MAX_TICK_GAP) <= 0;
        if (this.lastInput.isAfter(instant)) {
            // A clock set back must not put off the return to the time
            this.lastInput = instant;
        }
        if (isAlarmSounding() && isAlarmOver(instant)) {
            stopAlarm();
        }
        if (continuous) {
            soundAlarmOrTimeSignal(instant);
        }
        this.lastTick = instant;
        if (this.stopwatch.running()) {
            followStopwatch(continuous);
        }
        if (this.setting != null) {
            carryMinutes();
        }
        if (returnsAutomatically() && Duration.between(this.lastInput, instant).compareTo(AUTO_RETURN) >= 0) {
            returnToTime();
        }
    }

    private boolean isAlarmOver(final Instant instant) {
        final var left = Duration.between(instant, this.alarmUntil);
        // More than the full length is left after the clock was set back, which must not prolong the alarm
        return !left.isPositive() || left.compareTo(ALARM_LENGTH) > 0;
    }

    /// Starts the alarm or sounds the time signal if a new minute has begun since the last tick.
    private void soundAlarmOrTimeSignal(final Instant instant) {
        final var minute = runningMinute();
        if (!timeAt(this.lastTick).isBefore(minute)) {
            return;
        }
        if (this.alarmOn && minute.toLocalTime().equals(this.alarm)) {
            this.alarmUntil = instant.plus(ALARM_LENGTH);
            this.buzzer.alarm(true);
        } else if (this.signalOn && minute.getMinute() == 0) {
            this.buzzer.signal();
        }
    }

    /// Follows the running stopwatch and beeps in its mode after every full interval.
    ///
    /// @param continuous whether no time was skipped since the last tick; otherwise there is no beep
    private void followStopwatch(final boolean continuous) {
        final var elapsed = this.stopwatch.elapsed();
        final var intervalCompleted =
                elapsed.dividedBy(ELAPSED_SIGNAL) > this.lastElapsed.dividedBy(ELAPSED_SIGNAL);
        if (continuous && intervalCompleted && this.mode == Mode.STOPWATCH) {
            this.buzzer.elapsed();
        }
        this.lastElapsed = elapsed;
    }

    private boolean returnsAutomatically() {
        return this.mode == Mode.CALCULATOR || this.mode == Mode.ALARM || this.setting != null;
    }

    /// Returns to the time mode; a setting that was not finished is dropped.
    private void returnToTime() {
        this.setting = null;
        this.mode = Mode.TIME;
        this.operated = false;
    }

    /// Returns what the LCD shows now.
    ///
    /// @return the display contents
    public Display display() {
        final var formatter = new DisplayFormatter(this.hourFormat, marks());
        return switch (this.mode) {
            case TIME -> timeDisplay(formatter);
            case CALCULATOR -> formatter.calculator(this.calculator.display());
            case ALARM -> this.setting != null
                    ? formatter.alarmSetting(this.setting)
                    : formatter.alarm(this.alarm);
            case DUAL_TIME -> dualTimeDisplay(formatter);
            case STOPWATCH -> stopwatchDisplay(formatter);
        };
    }

    /// Returns the marks of alarm and time signal; as in the guide, the calculator does not show them.
    private Set<Indicator> marks() {
        final var marks = EnumSet.noneOf(Indicator.class);
        if (this.alarmOn && this.mode != Mode.CALCULATOR) {
            marks.add(Indicator.ALARM);
        }
        if (this.signalOn && this.mode != Mode.CALCULATOR) {
            marks.add(Indicator.SIGNAL);
        }
        return marks;
    }

    private Display timeDisplay(final DisplayFormatter formatter) {
        final var now = now();
        if (this.setting != null) {
            return this.setting.field().isDate()
                    ? formatter.calendarSetting(this.setting)
                    : formatter.timeSetting(this.setting, now.getSecond(), DisplayFormatter.NO_LABEL);
        }
        if (this.held.contains(Key.DIVIDE)) {
            return formatter.calendar(now.toLocalDate());
        }
        return formatter.time(now.toLocalTime(), DisplayFormatter.weekday(now.toLocalDate()));
    }

    private Display dualTimeDisplay(final DisplayFormatter formatter) {
        final var time = dualTime();
        return this.setting != null
                ? formatter.timeSetting(this.setting, time.getSecond(), "DT")
                : formatter.time(time, "DT");
    }

    private Display stopwatchDisplay(final DisplayFormatter formatter) {
        final var shown = this.stopwatch.shown();
        if (this.held.contains(Key.DIVIDE)) {
            return formatter.stopwatchHours(shown);
        }
        return formatter.stopwatch(shown, this.stopwatch.lapShown() ? "LA" : "ST");
    }
}
