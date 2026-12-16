package name.ulbricht.casio.ca53w.calc;

/// What the LCD shows in the calculator mode.
///
/// @param number   the number as shown, always with a decimal point and at most eight digits, for
///                 example `0.`, `17.`, `-3.7` or `4.9285714`; after an overflow the leading digits
///                 of the result with the decimal point at the position of 10⁸;
///                 on the LCD `E` covers the lowest of eight digits
/// @param operator the sign of the pending or constant operation, or `null` for none
/// @param constant whether `K` is shown: a constant is set
/// @param error    whether `E` is shown: the calculation overflowed and the keys are locked
public record CalculatorDisplay(String number, Operator operator, boolean constant, boolean error) {
}
