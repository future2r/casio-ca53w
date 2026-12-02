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

        private final Mode target;
        private final List<Field> fields;
        private int index;
        private int hour;
        private int minute;
        private boolean pm;
        private int year;
        private int month;
        private int day;

        Setting(final Mode target, final List<Field> fields) {
            this.target = target;
            this.fields = fields;
        }

        Field field() {
            return this.fields.get(this.index);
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
    private Duration lastElapsed;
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
        this.held.add(key);
        this.lastInput = this.clock.instant();
        if (this.alarmUntil != null) {
            stopAlarm();
            return;
        }
        if (this.mode == Mode.ALARM && this.setting == null
                && (key == Key.DIGIT_0 && this.held.contains(Key.ADD)
                        || key == Key.ADD && this.held.contains(Key.DIGIT_0))) {
            // Sound check while 0 and + are held together
            this.monitor = true;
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
            this.buzzer.alarm(false);
        }
    }

    /// Advances the watch to the current time: starts and ends the alarm, sounds the time signals and
    /// returns to the time mode after a while without input. Call it about every 10 ms.
    public void tick() {
        final var instant = this.clock.instant();
        if (this.alarmUntil != null && !instant.isBefore(this.alarmUntil)) {
            stopAlarm();
        }
        if (this.lastTick != null) {
            final var gap = Duration.between(this.lastTick, instant);
            final var previous = LocalDateTime.ofInstant(this.lastTick.plus(this.offset), ZoneOffset.UTC);
            final var minute = now().truncatedTo(ChronoUnit.MINUTES);
            if (!gap.isNegative() && gap.compareTo(MAX_TICK_GAP) <= 0 && previous.isBefore(minute)) {
                if (this.alarmOn && minute.toLocalTime().equals(this.alarm)) {
                    this.alarmUntil = instant.plus(ALARM_LENGTH);
                    this.buzzer.alarm(true);
                } else if (this.signalOn && minute.getMinute() == 0) {
                    this.buzzer.signal();
                }
            }
        }
        this.lastTick = instant;
        if (this.stopwatch.running()) {
            final var elapsed = this.stopwatch.elapsed();
            if (this.mode == Mode.STOPWATCH && this.lastElapsed != null
                    && elapsed.dividedBy(ELAPSED_SIGNAL) > this.lastElapsed.dividedBy(ELAPSED_SIGNAL)) {
                this.buzzer.elapsed();
            }
            this.lastElapsed = elapsed;
        } else {
            this.lastElapsed = null;
        }
        if ((this.mode == Mode.CALCULATOR || this.mode == Mode.ALARM || this.setting != null)
                && Duration.between(this.lastInput, instant).compareTo(AUTO_RETURN) >= 0) {
            if (this.setting != null) {
                finishSetting();
            }
            this.mode = Mode.TIME;
            this.operated = false;
        }
    }

    /// Returns what the LCD shows now.
    ///
    /// @return the display contents
    public Display display() {
        final var indicators = EnumSet.noneOf(Indicator.class);
        if (this.alarmOn) {
            indicators.add(Indicator.ALARM);
        }
        if (this.signalOn) {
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
                this.setting = new Setting(Mode.TIME, List.of(Field.values()));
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
        if (key != Key.MODE && key != Key.ADJUST) {
            this.operated = true;
        }
    }

    private void pressAlarm(final Key key) {
        switch (key) {
            case MODE -> nextMode();
            case ADJUST -> {
                this.setting = new Setting(Mode.ALARM, timeFields());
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
                this.setting = new Setting(Mode.DUAL_TIME, timeFields());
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
                    current.enter(digit);
                }
            }
        }
    }

    /// Sets the seconds to 00: 0 to 29 seconds are dropped, 30 to 59 seconds round up to the next minute.
    private void resetSeconds() {
        final var time = now();
        var minute = time.truncatedTo(ChronoUnit.MINUTES);
        if (time.getSecond() >= 30) {
            minute = minute.plusMinutes(1);
        }
        setNow(minute);
        loadSetting(minute);
    }

    private void loadSetting(final LocalDateTime time) {
        loadSetting(time.toLocalTime());
        this.setting.year = time.getYear() % 100;
        this.setting.month = time.getMonthValue();
        this.setting.day = time.getDayOfMonth();
    }

    private void loadSetting(final LocalTime time) {
        this.setting.hour = shownHour(time.getHour());
        this.setting.pm = time.getHour() >= 12;
        this.setting.minute = time.getMinute();
    }

    private void finishSetting() {
        final var current = this.setting;
        this.setting = null;
        final var time = LocalTime.of(toHour24(current.hour, current.pm), Math.min(current.minute, 59));
        switch (current.target) {
            case TIME -> {
                final var month = Math.clamp(current.month, 1, 12);
                final var firstOfMonth = LocalDate.of(CENTURY + current.year, month, 1);
                final var date = firstOfMonth.withDayOfMonth(Math.clamp(current.day, 1,
                        firstOfMonth.lengthOfMonth()));
                final var seconds = now().toLocalTime();
                setNow(LocalDateTime.of(date, time.withSecond(seconds.getSecond()).withNano(seconds.getNano())));
            }
            case ALARM -> {
                this.alarm = time;
                this.alarmOn = true;
                this.operated = true;
            }
            case DUAL_TIME -> {
                final var main = now();
                final var minutes = time.getHour() * 60 + time.getMinute() - main.getHour() * 60 - main.getMinute();
                this.dualOffset = Duration.ofMinutes(Math.floorMod(minutes, MINUTES_PER_DAY));
                this.operated = true;
            }
            default -> throw new IllegalStateException(current.target.name());
        }
    }

    private void setNow(final LocalDateTime time) {
        this.offset = Duration.between(this.clock.instant(), time.toInstant(ZoneOffset.UTC));
        // A changed time must not trigger alarms or signals for the minutes skipped
        this.lastTick = null;
    }

    private void nextMode() {
        if (this.mode == Mode.STOPWATCH) {
            this.stopwatch.releaseLap();
        }
        this.mode = this.operated && this.mode != Mode.TIME ? Mode.TIME : this.mode.next();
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
        final var hour12 = hour == 0 ? 12 : Math.min(hour, 12);
        return hour12 % 12 + (pm ? 12 : 0);
    }

    private static List<Field> timeFields() {
        return List.of(Field.HOUR_TENS, Field.HOUR_ONES, Field.MINUTE_TENS, Field.MINUTE_ONES);
    }

    private void addMeridiem(final EnumSet<Indicator> indicators, final boolean pm) {
        if (!this.hour24) {
            indicators.add(pm ? Indicator.PM : Indicator.AM);
        }
    }

    private Display timeDisplay(final EnumSet<Indicator> indicators) {
        final var time = now();
        final var weekday = WEEKDAYS.get(time.getDayOfWeek().getValue() - 1);
        final var current = this.setting;
        if (current != null) {
            if (current.field().date) {
                final var cells = String.format("%02d  %02d%02d", current.year, current.month, current.day);
                return new Display(cells, 0, false, true, weekday, indicators, current.field().blinking);
            }
            addMeridiem(indicators, current.pm);
            final var cells = String.format("%02d%02d  %02d", current.hour, current.minute, time.getSecond());
            return new Display(cells, 0, true, false, weekday, indicators, current.field().blinking);
        }
        if (this.held.contains(Key.DIVIDE)) {
            final var cells = String.format("%02d  %2d%2d", time.getYear() % 100, time.getMonthValue(),
                    time.getDayOfMonth());
            return new Display(cells, 0, false, true, weekday, indicators, 0);
        }
        addMeridiem(indicators, time.getHour() >= 12);
        final var cells = String.format("%2d%02d  %02d", shownHour(time.getHour()), time.getMinute(),
                time.getSecond());
        return new Display(cells, 0, true, false, weekday, indicators, 0);
    }

    private Display calculatorDisplay(final EnumSet<Indicator> indicators) {
        final var shown = this.calculator.display();
        final var number = shown.number();
        final var point = number.indexOf('.');
        final var digits = number.replace(".", "");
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
        if (shown.error()) {
            indicators.add(Indicator.ERROR);
        }
        return new Display(cells, points, false, false, "  ", indicators, 0);
    }

    private Display alarmDisplay(final EnumSet<Indicator> indicators) {
        final var current = this.setting;
        if (current != null) {
            addMeridiem(indicators, current.pm);
            final var cells = String.format("%02d%02d    ", current.hour, current.minute);
            return new Display(cells, 0, true, false, "AL", indicators, current.field().blinking);
        }
        addMeridiem(indicators, this.alarm.getHour() >= 12);
        final var cells = String.format("%2d%02d    ", shownHour(this.alarm.getHour()), this.alarm.getMinute());
        return new Display(cells, 0, true, false, "AL", indicators, 0);
    }

    private Display dualTimeDisplay(final EnumSet<Indicator> indicators) {
        final var time = dualTime();
        final var current = this.setting;
        if (current != null) {
            addMeridiem(indicators, current.pm);
            final var cells = String.format("%02d%02d  %02d", current.hour, current.minute, time.getSecond());
            return new Display(cells, 0, true, false, "DT", indicators, current.field().blinking);
        }
        addMeridiem(indicators, time.getHour() >= 12);
        final var cells = String.format("%2d%02d  %02d", shownHour(time.getHour()), time.getMinute(),
                time.getSecond());
        return new Display(cells, 0, true, false, "DT", indicators, 0);
    }

    private Display stopwatchDisplay(final EnumSet<Indicator> indicators) {
        final var shown = this.stopwatch.shown();
        final var label = this.stopwatch.lapShown() ? "LA" : "ST";
        if (this.held.contains(Key.DIVIDE)) {
            final var cells = String.format("%02d      ", shown.toHours());
            return new Display(cells, 0, false, false, label, indicators, 0);
        }
        final var cells = String.format("%02d%02d  %02d", shown.toMinutesPart(), shown.toSecondsPart(),
                shown.toMillisPart() / 10);
        return new Display(cells, 0, true, false, label, indicators, 0);
    }
}
