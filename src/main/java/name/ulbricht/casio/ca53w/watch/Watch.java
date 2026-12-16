package name.ulbricht.casio.ca53w.watch;

import java.time.Duration;
import java.time.Instant;
import java.time.InstantSource;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;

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

    /// The days of the week as the LCD shows them, Monday first.
    private static final List<String> WEEKDAYS = List.of("MO", "TU", "WE", "TH", "FR", "SA", "SU");

    /// First year of the calendar; the two year digits are added to it.
    private static final int CENTURY = 2000;

    private static final int MINUTES_PER_DAY = 1440;

    /// The digits being set.
    private enum Field {
        SECONDS(0b1100_0000, false),
        HOUR_TENS(0b0000_0001, false),
        HOUR_ONES(0b0000_0010, false),
        MINUTE_TENS(0b0000_0100, false),
        MINUTE_ONES(0b0000_1000, false),
        YEAR_TENS(0b0000_0001, true),
        YEAR_ONES(0b0000_0010, true),
        MONTH_TENS(0b0001_0000, true),
        MONTH_ONES(0b0010_0000, true),
        DAY_TENS(0b0100_0000, true),
        DAY_ONES(0b1000_0000, true);

        private final int blinking;
        private final boolean date;

        Field(final int blinking, final boolean date) {
            this.blinking = blinking;
            this.date = date;
        }
    }

    /// The values being set and the blinking field; the hour as shown, 1 to 12 or 0 to 23.
    private static final class Setting {

        private final List<Field> fields;
        /// The minute of the running time that the values belong to.
        private LocalDateTime runningMinute;
        private int index;
        private int hour;
        private int minute;
        private boolean pm;
        private int year;
        private int month;
        private int day;

        Setting(final List<Field> fields, final LocalDateTime runningMinute) {
            this.fields = fields;
            this.runningMinute = runningMinute;
        }

        Field field() {
            return this.fields.get(this.index);
        }

        /// Tells whether the blinking field starts the time or the date, so that neither is half entered.
        boolean atStartOfEntry() {
            return switch (field()) {
                case SECONDS, HOUR_TENS, YEAR_TENS -> true;
                default -> false;
            };
        }

        void advance() {
            this.index = (this.index + 1) % this.fields.size();
        }

        void enter(final int digit) {
            switch (field()) {
                case HOUR_TENS -> this.hour = digit * 10 + this.hour % 10;
                case HOUR_ONES -> this.hour = this.hour / 10 * 10 + digit;
                case MINUTE_TENS -> this.minute = digit * 10 + this.minute % 10;
                case MINUTE_ONES -> this.minute = this.minute / 10 * 10 + digit;
                case YEAR_TENS -> this.year = digit * 10 + this.year % 10;
                case YEAR_ONES -> this.year = this.year / 10 * 10 + digit;
                case MONTH_TENS -> this.month = digit * 10 + this.month % 10;
                case MONTH_ONES -> this.month = this.month / 10 * 10 + digit;
                case DAY_TENS -> this.day = digit * 10 + this.day % 10;
                case DAY_ONES -> this.day = this.day / 10 * 10 + digit;
                default -> {
                    return;
                }
            }
            advance();
        }
    }

    private final InstantSource clock;
    private final Buzzer buzzer;
    private final Calculator calculator = new Calculator();
    private final Stopwatch stopwatch;
    private final EnumSet<Key> held = EnumSet.noneOf(Key.class);

    private Duration offset;
    private boolean hour24;
    private LocalTime alarm;
    private boolean alarmOn;
    private boolean signalOn;
    private Duration dualOffset;
    private boolean keyTone;

    private Mode mode = Mode.TIME;
    private boolean operated;
    private Setting setting;
    private Instant lastInput;
    private Instant lastTick;
    private Duration lastElapsed = Duration.ZERO;
    private Instant alarmUntil;
    private boolean monitor;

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
        this.hour24 = settings.hour24();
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
        return new WatchSettings(this.offset, this.hour24, this.alarm, this.alarmOn, this.signalOn,
                this.dualOffset, this.keyTone);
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
        return LocalDateTime.ofInstant(this.clock.instant().plus(this.offset), ZoneOffset.UTC);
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
        if (this.mode == Mode.ALARM && this.setting == null
                && (key == Key.DIGIT_0 && this.held.contains(Key.ADD)
                        || key == Key.ADD && this.held.contains(Key.DIGIT_0))) {
            // Sound check while 0 and + are held together
            this.monitor = true;
            this.operated = true;
            this.buzzer.alarm(true);
            return;
        }
        if (this.mode == Mode.STOPWATCH && (key == Key.ADD || key == Key.DIGIT_0)) {
            // The stopwatch confirms always, independent of the key tone
            this.buzzer.click();
        } else if (this.keyTone && !(this.mode == Mode.CALCULATOR && key == Key.ADJUST)) {
            this.buzzer.click();
        }
        if (this.setting != null) {
            pressWhileSetting(key);
            return;
        }
        switch (this.mode) {
            case TIME -> pressTime(key);
            case CALCULATOR -> pressCalculator(key);
            case ALARM -> pressAlarm(key);
            case DUAL_TIME -> pressDualTime(key);
            case STOPWATCH -> pressStopwatch(key);
            default -> throw new IllegalStateException(this.mode.name());
        }
    }

    /// Releases a key.
    ///
    /// @param key the key
    public void release(final Key key) {
        this.held.remove(key);
        if (this.monitor && (key == Key.DIGIT_0 || key == Key.ADD)) {
            this.monitor = false;
            stopAlarm();
        }
    }

    /// Advances the watch to the current time: starts and ends the alarm, sounds the time signals and
    /// returns to the time mode after a while without input. Call it about every 10 ms.
    public void tick() {
        final var instant = this.clock.instant();
        // A clock set back must not prolong the alarm or put off the return to the time
        if (this.lastInput.isAfter(instant)) {
            this.lastInput = instant;
        }
        if (isAlarmSounding() && (!instant.isBefore(this.alarmUntil)
                || Duration.between(instant, this.alarmUntil).compareTo(ALARM_LENGTH) > 0)) {
            stopAlarm();
        }
        final var gap = Duration.between(this.lastTick, instant);
        final var continuous = !gap.isNegative() && gap.compareTo(MAX_TICK_GAP) <= 0;
        final var previous = LocalDateTime.ofInstant(this.lastTick.plus(this.offset), ZoneOffset.UTC);
        final var minute = runningMinute();
        if (continuous && previous.isBefore(minute)) {
            if (this.alarmOn && minute.toLocalTime().equals(this.alarm)) {
                this.alarmUntil = instant.plus(ALARM_LENGTH);
                this.buzzer.alarm(true);
            } else if (this.signalOn && minute.getMinute() == 0) {
                this.buzzer.signal();
            }
        }
        this.lastTick = instant;
        if (this.stopwatch.running()) {
            final var elapsed = this.stopwatch.elapsed();
            if (continuous && this.mode == Mode.STOPWATCH
                    && elapsed.dividedBy(ELAPSED_SIGNAL) > this.lastElapsed.dividedBy(ELAPSED_SIGNAL)) {
                this.buzzer.elapsed();
            }
            this.lastElapsed = elapsed;
        }
        if (this.setting != null) {
            carryMinutes(false);
        }
        if ((this.mode == Mode.CALCULATOR || this.mode == Mode.ALARM || this.setting != null)
                && Duration.between(this.lastInput, instant).compareTo(AUTO_RETURN) >= 0) {
            // A setting that was not finished is dropped
            this.setting = null;
            this.mode = Mode.TIME;
            this.operated = false;
        }
    }

    /// Returns what the LCD shows now.
    ///
    /// @return the display contents
    public Display display() {
        final var indicators = EnumSet.noneOf(Indicator.class);
        // As in the guide, the calculator does not show the marks
        if (this.alarmOn && this.mode != Mode.CALCULATOR) {
            indicators.add(Indicator.ALARM);
        }
        if (this.signalOn && this.mode != Mode.CALCULATOR) {
            indicators.add(Indicator.SIGNAL);
        }
        return switch (this.mode) {
            case TIME -> timeDisplay(indicators);
            case CALCULATOR -> calculatorDisplay(indicators);
            case ALARM -> alarmDisplay(indicators);
            case DUAL_TIME -> dualTimeDisplay(indicators);
            case STOPWATCH -> stopwatchDisplay(indicators);
        };
    }

    private void pressTime(final Key key) {
        switch (key) {
            case MODE -> nextMode();
            case ADJUST -> {
                this.setting = new Setting(List.of(Field.values()), runningMinute());
                loadSetting(now());
            }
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
            case ADJUST -> {
                this.setting = new Setting(timeFields(), runningMinute());
                loadSetting(this.alarm);
            }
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
            case ADJUST -> {
                this.setting = new Setting(timeFields(), runningMinute());
                loadSetting(dualTime().toLocalTime());
            }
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
        carryMinutes(false);
        final var current = this.setting;
        switch (key) {
            case MODE -> current.advance();
            case ADJUST -> finishSetting();
            case POINT_PM -> {
                if (!this.hour24) {
                    current.pm = !current.pm;
                }
            }
            case ADD -> {
                if (current.field() == Field.SECONDS) {
                    // Switch the format and show the hour being set in it
                    final var hour = toHour24(current.hour, current.pm);
                    this.hour24 = !this.hour24;
                    current.hour = shownHour(hour);
                    current.pm = hour >= 12;
                }
            }
            default -> {
                final var digit = key.digit();
                if (digit < 0) {
                    return;
                }
                if (current.field() == Field.SECONDS) {
                    if (digit == 0) {
                        resetSeconds();
                    }
                } else {
                    if (current.field() == Field.MINUTE_TENS || current.field() == Field.MINUTE_ONES) {
                        // The minutes entered apply from now on
                        current.runningMinute = runningMinute();
                    }
                    current.enter(digit);
                }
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
        carryMinutes(false);
    }

    /// Adds the minutes that passed while setting to the time being set, so that the watch does not
    /// lose them. The alarm time stands still. A change of the hour waits while the time or
    /// the date is half entered, so that it does not mix with the old digits.
    private void carryMinutes(final boolean finishing) {
        if (this.mode == Mode.ALARM) {
            return;
        }
        final var current = this.setting;
        final var minute = runningMinute();
        final var passed = ChronoUnit.MINUTES.between(current.runningMinute, minute);
        final var sum = current.minute + passed;
        if (sum >= 0 && sum <= 59) {
            current.minute = (int) sum;
        } else if (finishing || current.atStartOfEntry()) {
            loadSetting(enteredTime().plusMinutes(passed));
        } else {
            return;
        }
        current.runningMinute = minute;
    }

    private void loadSetting(final LocalDateTime time) {
        loadSetting(time.toLocalTime());
        this.setting.year = shownYear(time);
        this.setting.month = time.getMonthValue();
        this.setting.day = time.getDayOfMonth();
    }

    private void loadSetting(final LocalTime time) {
        this.setting.hour = shownHour(time.getHour());
        this.setting.pm = time.getHour() >= 12;
        this.setting.minute = time.getMinute();
    }

    /// Returns the values being set, corrected to an existing date and time. The date only has a
    /// meaning while setting the time.
    private LocalDateTime enteredTime() {
        final var current = this.setting;
        final var firstOfMonth = LocalDate.of(CENTURY + current.year, Math.clamp(current.month, 1, 12), 1);
        final var date = firstOfMonth.withDayOfMonth(Math.clamp(current.day, 1, firstOfMonth.lengthOfMonth()));
        return date.atTime(toHour24(current.hour, current.pm), Math.min(current.minute, 59));
    }

    private void finishSetting() {
        carryMinutes(true);
        final var time = enteredTime();
        this.setting = null;
        switch (this.mode) {
            case TIME -> {
                final var now = now();
                final var changed = time.withSecond(now.getSecond()).withNano(now.getNano());
                setNow(changed);
                // The dual time stays as it is
                this.dualOffset = wholeDay(this.dualOffset.toMinutes() - ChronoUnit.MINUTES.between(now, changed));
            }
            case ALARM -> {
                this.alarm = time.toLocalTime();
                this.alarmOn = true;
                this.operated = true;
            }
            case DUAL_TIME -> {
                final var main = now();
                final var minutes = time.getHour() * 60 + time.getMinute() - main.getHour() * 60 - main.getMinute();
                this.dualOffset = wholeDay(minutes);
                this.operated = true;
            }
            default -> throw new IllegalStateException(this.mode.name());
        }
    }

    /// Returns a difference in minutes as a duration from 0 to 24 hours.
    private static Duration wholeDay(final long minutes) {
        return Duration.ofMinutes(Math.floorMod(minutes, MINUTES_PER_DAY));
    }

    private void setNow(final LocalDateTime time) {
        this.offset = Duration.between(this.clock.instant(), time.toInstant(ZoneOffset.UTC));
    }

    private LocalDateTime runningMinute() {
        return now().truncatedTo(ChronoUnit.MINUTES);
    }

    private static int shownYear(final LocalDateTime time) {
        return Math.floorMod(time.getYear(), 100);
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

    private LocalDateTime dualTime() {
        final var main = now();
        return main.plus(this.dualOffset);
    }

    private int shownHour(final int hour) {
        if (this.hour24) {
            return hour;
        }
        return hour % 12 == 0 ? 12 : hour % 12;
    }

    private int toHour24(final int hour, final boolean pm) {
        if (this.hour24) {
            return Math.min(hour, 23);
        }
        return Math.min(hour, 12) % 12 + (pm ? 12 : 0);
    }

    private static List<Field> timeFields() {
        return List.of(Field.HOUR_TENS, Field.HOUR_ONES, Field.MINUTE_TENS, Field.MINUTE_ONES);
    }

    private void addMeridiem(final EnumSet<Indicator> indicators, final boolean pm) {
        if (!this.hour24) {
            indicators.add(pm ? Indicator.PM : Indicator.AM);
        }
    }

    /// Formats the cells of the main line, always with the digits 0 to 9, whatever the locale.
    private static String format(final String pattern, final Object... values) {
        return String.format(Locale.ROOT, pattern, values);
    }

    private Display timeDisplay(final EnumSet<Indicator> indicators) {
        final var time = now();
        final var current = this.setting;
        if (current != null) {
            // As in the guide, the day of the week is not shown while setting
            if (current.field().date) {
                final var cells = format("%02d  %02d%02d", current.year, current.month, current.day);
                return new Display(cells, 0, false, true, "  ", indicators, current.field().blinking);
            }
            addMeridiem(indicators, current.pm);
            final var cells = format("%02d%02d  %02d", current.hour, current.minute, time.getSecond());
            return new Display(cells, 0, true, false, "  ", indicators, current.field().blinking);
        }
        final var weekday = WEEKDAYS.get(time.getDayOfWeek().getValue() - 1);
        if (this.held.contains(Key.DIVIDE)) {
            final var cells = format("%02d  %2d%2d", shownYear(time), time.getMonthValue(),
                    time.getDayOfMonth());
            return new Display(cells, 0, false, true, weekday, indicators, 0);
        }
        addMeridiem(indicators, time.getHour() >= 12);
        final var cells = format("%2d%02d  %02d", shownHour(time.getHour()), time.getMinute(),
                time.getSecond());
        return new Display(cells, 0, true, false, weekday, indicators, 0);
    }

    private Display calculatorDisplay(final EnumSet<Indicator> indicators) {
        final var shown = this.calculator.display();
        final var number = shown.number();
        final var point = number.indexOf('.');
        final var shownDigits = number.replace(".", "");
        // E takes the lowest digit; the point keeps its position
        final var digits = shown.error()
                ? shownDigits.substring(0, Math.min(shownDigits.length(), Display.CELLS - 1)) + "E"
                : shownDigits;
        final var start = Display.CELLS - digits.length();
        final var cells = " ".repeat(start) + digits;
        final var points = point > 0 ? 1 << (start + point - 1) : 0;
        if (shown.constant()) {
            indicators.add(Indicator.CONSTANT);
        }
        if (shown.operator() != null) {
            indicators.add(switch (shown.operator()) {
                case ADD -> Indicator.ADD;
                case SUBTRACT -> Indicator.SUBTRACT;
                case MULTIPLY -> Indicator.MULTIPLY;
                case DIVIDE -> Indicator.DIVIDE;
            });
        }
        return new Display(cells, points, false, false, "  ", indicators, 0);
    }

    private Display alarmDisplay(final EnumSet<Indicator> indicators) {
        final var current = this.setting;
        if (current != null) {
            addMeridiem(indicators, current.pm);
            final var cells = format("%02d%02d    ", current.hour, current.minute);
            return new Display(cells, 0, true, false, "AL", indicators, current.field().blinking);
        }
        addMeridiem(indicators, this.alarm.getHour() >= 12);
        final var cells = format("%2d%02d    ", shownHour(this.alarm.getHour()), this.alarm.getMinute());
        return new Display(cells, 0, true, false, "AL", indicators, 0);
    }

    private Display dualTimeDisplay(final EnumSet<Indicator> indicators) {
        final var time = dualTime();
        final var current = this.setting;
        if (current != null) {
            addMeridiem(indicators, current.pm);
            final var cells = format("%02d%02d  %02d", current.hour, current.minute, time.getSecond());
            return new Display(cells, 0, true, false, "DT", indicators, current.field().blinking);
        }
        addMeridiem(indicators, time.getHour() >= 12);
        final var cells = format("%2d%02d  %02d", shownHour(time.getHour()), time.getMinute(),
                time.getSecond());
        return new Display(cells, 0, true, false, "DT", indicators, 0);
    }

    private Display stopwatchDisplay(final EnumSet<Indicator> indicators) {
        final var shown = this.stopwatch.shown();
        if (this.held.contains(Key.DIVIDE)) {
            final var cells = format("%02d      ", shown.toHours());
            return new Display(cells, 0, false, false, "  ", indicators, 0);
        }
        final var label = this.stopwatch.lapShown() ? "LA" : "ST";
        final var cells = format("%02d%02d  %02d", shown.toMinutesPart(), shown.toSecondsPart(),
                shown.toMillisPart() / 10);
        return new Display(cells, 0, true, false, label, indicators, 0);
    }
}
