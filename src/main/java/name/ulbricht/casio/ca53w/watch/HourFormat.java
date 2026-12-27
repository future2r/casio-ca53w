package name.ulbricht.casio.ca53w.watch;

/// The two ways to show the hour of the day.
enum HourFormat {

    /// 1 to 12 with `AM` or `PM`.
    TWELVE_HOURS,

    /// 0 to 23.
    TWENTY_FOUR_HOURS;

    /// Returns the format to switch to.
    HourFormat other() {
        return this == TWELVE_HOURS ? TWENTY_FOUR_HOURS : TWELVE_HOURS;
    }

    /// Returns the hour as this format shows it.
    ///
    /// @param hourOfDay the hour of the day, 0 to 23
    /// @return the shown hour, 1 to 12 or 0 to 23
    int shownHour(final int hourOfDay) {
        if (this == TWENTY_FOUR_HOURS) {
            return hourOfDay;
        }
        return hourOfDay % 12 == 0 ? 12 : hourOfDay % 12;
    }

    /// Returns the hour of the day for an entered hour; an hour that does not exist is reduced to the maximum.
    ///
    /// @param shownHour the hour as entered in this format
    /// @param pm        whether the hour is after noon; without a meaning in the 24-hour format
    /// @return the hour of the day, 0 to 23
    int hourOfDay(final int shownHour, final boolean pm) {
        if (this == TWENTY_FOUR_HOURS) {
            return Math.min(shownHour, 23);
        }
        return Math.min(shownHour, 12) % 12 + (pm ? 12 : 0);
    }
}
