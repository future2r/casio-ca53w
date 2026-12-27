package name.ulbricht.casio.ca53w.watch;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import name.ulbricht.casio.ca53w.calc.CalculatorDisplay;

/// Formats the times and numbers of the watch as contents of the LCD. While a time or date is being
/// set, all digits are shown; otherwise its hour, month and day have no leading zeros.
final class DisplayFormatter {

    static final String NO_LABEL = "  ";
    private static final int NO_BLINKING = 0;

    /// The days of the week as the LCD shows them, Monday first.
    private static final List<String> WEEKDAYS = List.of("MO", "TU", "WE", "TH", "FR", "SA", "SU");

    private final HourFormat hourFormat;
    private final EnumSet<Indicator> indicators = EnumSet.noneOf(Indicator.class);

    /// Creates a formatter for one display.
    ///
    /// @param hourFormat the format of the hours
    /// @param marks      the indicators shown in addition to those of the contents
    DisplayFormatter(final HourFormat hourFormat, final Set<Indicator> marks) {
        this.hourFormat = hourFormat;
        this.indicators.addAll(marks);
    }

    static String weekday(final LocalDate date) {
        return WEEKDAYS.get(date.getDayOfWeek().getValue() - 1);
    }

    /// Returns the two digits of the year that the LCD has room for.
    static int shownYear(final LocalDate date) {
        return Math.floorMod(date.getYear(), 100);
    }

    /// The time; the label is the day of the week or the mode mark.
    Display time(final LocalTime time, final String label) {
        addMeridiem(time.getHour() >= 12);
        final var cells = format("%2d%02d  %02d", this.hourFormat.shownHour(time.getHour()), time.getMinute(),
                time.getSecond());
        return withColon(cells, label, NO_BLINKING);
    }

    /// The time being set; the seconds are those of the running time.
    Display timeSetting(final Setting setting, final int runningSecond, final String label) {
        addMeridiem(setting.isPm());
        final var cells = format("%02d%02d  %02d", setting.hour(), setting.minute(), runningSecond);
        return withColon(cells, label, setting.field().blinkingCells());
    }

    Display calendar(final LocalDate date) {
        final var cells = format("%02d  %2d%2d", shownYear(date), date.getMonthValue(), date.getDayOfMonth());
        return withDash(cells, weekday(date), NO_BLINKING);
    }

    /// The date being set; as in the guide, without the day of the week.
    Display calendarSetting(final Setting setting) {
        final var cells = format("%02d  %02d%02d", setting.year(), setting.month(), setting.day());
        return withDash(cells, NO_LABEL, setting.field().blinkingCells());
    }

    Display alarm(final LocalTime alarm) {
        addMeridiem(alarm.getHour() >= 12);
        final var cells = format("%2d%02d    ", this.hourFormat.shownHour(alarm.getHour()), alarm.getMinute());
        return withColon(cells, "AL", NO_BLINKING);
    }

    Display alarmSetting(final Setting setting) {
        addMeridiem(setting.isPm());
        final var cells = format("%02d%02d    ", setting.hour(), setting.minute());
        return withColon(cells, "AL", setting.field().blinkingCells());
    }

    /// Minutes, seconds and hundredths of the stopwatch.
    Display stopwatch(final Duration shown, final String label) {
        final var cells = format("%02d%02d  %02d", shown.toMinutesPart(), shown.toSecondsPart(),
                shown.toMillisPart() / 10);
        return withColon(cells, label, NO_BLINKING);
    }

    Display stopwatchHours(final Duration shown) {
        return digitsOnly(format("%02d      ", shown.toHours()), 0);
    }

    Display calculator(final CalculatorDisplay shown) {
        if (shown.constant()) {
            this.indicators.add(Indicator.CONSTANT);
        }
        if (shown.operator() != null) {
            this.indicators.add(switch (shown.operator()) {
                case ADD -> Indicator.ADD;
                case SUBTRACT -> Indicator.SUBTRACT;
                case MULTIPLY -> Indicator.MULTIPLY;
                case DIVIDE -> Indicator.DIVIDE;
            });
        }
        var digits = shown.number().replace(".", "");
        if (shown.error()) {
            // E takes the lowest digit; the point keeps its position
            digits = digits.substring(0, Math.min(digits.length(), Display.CELLS - 1)) + "E";
        }
        final var firstCell = Display.CELLS - digits.length();
        final var pointIndex = shown.number().indexOf('.');
        final var points = pointIndex > 0 ? 1 << (firstCell + pointIndex - 1) : 0;
        return digitsOnly(" ".repeat(firstCell) + digits, points);
    }

    private void addMeridiem(final boolean pm) {
        if (this.hourFormat == HourFormat.TWELVE_HOURS) {
            this.indicators.add(pm ? Indicator.PM : Indicator.AM);
        }
    }

    /// Formats the cells of the main line, always with the digits 0 to 9, whatever the locale.
    private static String format(final String pattern, final Object... values) {
        return String.format(Locale.ROOT, pattern, values);
    }

    private Display withColon(final String cells, final String label, final int blinking) {
        return new Display(cells, 0, true, false, label, this.indicators, blinking);
    }

    private Display withDash(final String cells, final String label, final int blinking) {
        return new Display(cells, 0, false, true, label, this.indicators, blinking);
    }

    private Display digitsOnly(final String cells, final int points) {
        return new Display(cells, points, false, false, NO_LABEL, this.indicators, NO_BLINKING);
    }
}
