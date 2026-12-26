# Behaviour beyond the operation guides

The behaviour follows the Japanese operation guide (2018) where the two guides differ. Details that
neither guide describes are filled in as follows:

- The calculator cuts digits that do not fit instead of rounding; division by zero shows `0.` and `E`.
  While `E` is shown, the operator sign is hidden unless a constant is set. A single operator key ends
  a constant calculation. An operator key after clearing a wrong number applies to the result before it,
  in a constant calculation to the `0` shown.
- `E` covers the eighth digit of the result; continuing with `MODE/C` uncovers it.
- The stopwatch starts again at zero after 23:59'59.99 and keeps running. It measures with the clock of
  the computer: setting that clock changes a running measurement.
- The time goes on while it is set, also the minutes; `0` for the seconds keeps the values entered.
  An alarm or time signal due at the minute reached by rounding up with `0` does not sound.
- `■ PM` still switches AM/PM when the minutes have been entered and the date, which does not show it,
  blinks.
- The dual time is independent of the time: setting the time does not change it. Only `0` for the
  seconds moves both when it rounds up.
- Setting the alarm time switches the alarm on.
- The automatic return drops the values of a setting that was not ended with `ADJ`.
- Values that do not exist after setting are corrected: hours and minutes to their maximum, the month
  to 1 to 12, the day to the last day of the month.
- The calendar shows month and day without leading zeros; while setting, all digits are shown.
- A computer that was suspended does not sound alarms or signals for the time it missed.
- The watch keeps its own time: as soon as any setting has been changed, it does not follow daylight saving changes of
  the computer. The stopwatch starts at zero after every start.
