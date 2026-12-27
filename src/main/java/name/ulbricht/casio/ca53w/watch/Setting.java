package name.ulbricht.casio.ca53w.watch;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

/// A time, with or without the date, while it is being set: the values as shown and the blinking field.
final class Setting {

    /// The digits being set.
    enum Field {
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

        private final int blinkingCells;
        private final boolean date;

        Field(final int blinkingCells, final boolean date) {
            this.blinkingCells = blinkingCells;
            this.date = date;
        }

        /// The cells of the LCD that blink, as bit mask.
        int blinkingCells() {
            return this.blinkingCells;
        }

        /// Tells whether the field belongs to the date, so that the LCD shows the date.
        boolean isDate() {
            return this.date;
        }
    }

    private static final List<Field> TIME_FIELDS =
            List.of(Field.HOUR_TENS, Field.HOUR_ONES, Field.MINUTE_TENS, Field.MINUTE_ONES);

    /// First year of the calendar; the two year digits are added to it.
    private static final int CENTURY = 2000;

    private final List<Field> fields;
    private int fieldIndex;
    private HourFormat hourFormat;
    /// The minute of the running time that the values belong to.
    private LocalDateTime runningMinute;

    /// The hour as shown, 1 to 12 or 0 to 23.
    private int hour;
    private boolean pm;
    private int minute;
    /// The two digits of the year.
    private int year;
    private int month;
    private int day;

    private Setting(final List<Field> fields, final LocalDateTime runningMinute, final HourFormat hourFormat) {
        this.fields = fields;
        this.runningMinute = runningMinute;
        this.hourFormat = hourFormat;
    }

    /// Starts setting the seconds, the time and the date.
    ///
    /// @param runningMinute the current minute of the watch
    /// @param start         the first values
    /// @param hourFormat    the format of the hour
    static Setting ofTimeAndDate(final LocalDateTime runningMinute, final LocalDateTime start,
            final HourFormat hourFormat) {
        final var setting = new Setting(List.of(Field.values()), runningMinute, hourFormat);
        setting.load(start);
        return setting;
    }

    /// Starts setting hour and minute only.
    ///
    /// @param runningMinute the current minute of the watch
    /// @param start         the first values
    /// @param hourFormat    the format of the hour
    static Setting ofTime(final LocalDateTime runningMinute, final LocalTime start, final HourFormat hourFormat) {
        final var setting = new Setting(TIME_FIELDS, runningMinute, hourFormat);
        setting.load(start);
        return setting;
    }

    private void load(final LocalDateTime time) {
        load(time.toLocalTime());
        this.year = DisplayFormatter.shownYear(time.toLocalDate());
        this.month = time.getMonthValue();
        this.day = time.getDayOfMonth();
    }

    private void load(final LocalTime time) {
        loadHour(time.getHour());
        this.minute = time.getMinute();
    }

    private void loadHour(final int hourOfDay) {
        this.hour = this.hourFormat.shownHour(hourOfDay);
        this.pm = hourOfDay >= 12;
    }

    /// The blinking field.
    Field field() {
        return this.fields.get(this.fieldIndex);
    }

    void nextField() {
        this.fieldIndex = (this.fieldIndex + 1) % this.fields.size();
    }

    /// Replaces the blinking digit and moves on to the next field. The seconds cannot be entered.
    ///
    /// @param digit                the digit
    /// @param currentRunningMinute the current minute of the watch
    void enterDigit(final int digit, final LocalDateTime currentRunningMinute) {
        switch (field()) {
            case HOUR_TENS -> this.hour = withTens(this.hour, digit);
            case HOUR_ONES -> this.hour = withOnes(this.hour, digit);
            case MINUTE_TENS -> enterMinute(withTens(this.minute, digit), currentRunningMinute);
            case MINUTE_ONES -> enterMinute(withOnes(this.minute, digit), currentRunningMinute);
            case YEAR_TENS -> this.year = withTens(this.year, digit);
            case YEAR_ONES -> this.year = withOnes(this.year, digit);
            case MONTH_TENS -> this.month = withTens(this.month, digit);
            case MONTH_ONES -> this.month = withOnes(this.month, digit);
            case DAY_TENS -> this.day = withTens(this.day, digit);
            case DAY_ONES -> this.day = withOnes(this.day, digit);
            default -> throw new IllegalStateException(field().name());
        }
        nextField();
    }

    private void enterMinute(final int entered, final LocalDateTime currentRunningMinute) {
        this.minute = entered;
        // The minutes entered apply from now on
        this.runningMinute = currentRunningMinute;
    }

    private static int withTens(final int number, final int digit) {
        return digit * 10 + number % 10;
    }

    private static int withOnes(final int number, final int digit) {
        return number / 10 * 10 + digit;
    }

    /// Switches between AM and PM; without effect in the 24-hour format.
    void toggleMeridiem() {
        if (this.hourFormat == HourFormat.TWELVE_HOURS) {
            this.pm = !this.pm;
        }
    }

    /// Shows the hour being set in another format.
    void changeHourFormat(final HourFormat newFormat) {
        final var hourOfDay = this.hourFormat.hourOfDay(this.hour, this.pm);
        this.hourFormat = newFormat;
        loadHour(hourOfDay);
    }

    /// Adds the minutes that passed since the running minute of the values, so that the watch does not lose
    /// them while it is set. A change of the hour waits while the time or the date is half entered, so that
    /// it does not mix with the old digits.
    ///
    /// @param currentRunningMinute the current minute of the watch
    void carryMinutes(final LocalDateTime currentRunningMinute) {
        if (staysInHour(minutesUntil(currentRunningMinute)) || isAtStartOfEntry()) {
            carryAllMinutes(currentRunningMinute);
        }
    }

    /// Adds the minutes that passed, even if the time or the date is half entered; for the end of the setting.
    ///
    /// @param currentRunningMinute the current minute of the watch
    void carryAllMinutes(final LocalDateTime currentRunningMinute) {
        final var passed = minutesUntil(currentRunningMinute);
        if (staysInHour(passed)) {
            this.minute += (int) passed;
        } else {
            load(enteredTime().plusMinutes(passed));
        }
        this.runningMinute = currentRunningMinute;
    }

    private long minutesUntil(final LocalDateTime currentRunningMinute) {
        return ChronoUnit.MINUTES.between(this.runningMinute, currentRunningMinute);
    }

    private boolean staysInHour(final long passedMinutes) {
        final var sum = this.minute + passedMinutes;
        return sum >= 0 && sum <= 59;
    }

    /// Tells whether the blinking field starts the time or the date, so that neither is half entered.
    private boolean isAtStartOfEntry() {
        return switch (field()) {
            case SECONDS, HOUR_TENS, YEAR_TENS -> true;
            default -> false;
        };
    }

    /// Returns the values being set, corrected to an existing date and time. The date only has a
    /// meaning if it is being set.
    LocalDateTime enteredTime() {
        final var firstOfMonth = LocalDate.of(CENTURY + this.year, Math.clamp(this.month, 1, 12), 1);
        final var date = firstOfMonth.withDayOfMonth(Math.clamp(this.day, 1, firstOfMonth.lengthOfMonth()));
        return date.atTime(this.hourFormat.hourOfDay(this.hour, this.pm), Math.min(this.minute, 59));
    }

    int hour() {
        return this.hour;
    }

    boolean isPm() {
        return this.pm;
    }

    int minute() {
        return this.minute;
    }

    int year() {
        return this.year;
    }

    int month() {
        return this.month;
    }

    int day() {
        return this.day;
    }
}
