package name.ulbricht.casio.ca53w.calc;

import java.math.BigDecimal;
import java.math.RoundingMode;

/// The calculator of module 3208.
///
/// Numbers and results have at most eight digits, negative results seven. Calculations run strictly
/// from left to right as they are keyed in; every intermediate result is cut to the digits that fit
/// on the display (no rounding). Pressing an operator key twice sets the number before it as a
/// constant (`K`): each `=` then applies the operation with the constant as right operand to the
/// number on the display. An integer part with more digits than fit stops the calculation with `E`.
///
/// The side button `MODE/C` clears: the first press clears the number being entered (to correct it)
/// or releases the error, the next press clears everything. [#clear()] tells when there is nothing
/// left to clear, so that the watch switches to the next mode.
public final class Calculator {

    /// Digits of the display.
    private static final int DIGITS = 8;

    /// The overflow display shows the result divided by 10⁸.
    private static final int OVERFLOW_SHIFT = 8;

    /// The last kind of input; decides how the next key works.
    private enum Last {
        /// Nothing since the last full clear.
        NONE,
        /// A digit or the decimal point of the number being entered.
        DIGIT,
        /// An operator key.
        OPERATOR,
        /// The `=` key.
        EQUALS,
        /// A correction with `MODE/C` while entering the second number of an operation.
        CORRECTION
    }

    private BigDecimal value = BigDecimal.ZERO;
    private String entry;
    private BigDecimal accumulator;
    private Operator pending;
    private BigDecimal constant;
    private Operator constantOperator;
    private BigDecimal overflow;
    private Last last = Last.NONE;

    /// Creates a cleared calculator showing `0.`.
    public Calculator() {
    }

    /// Enters a digit.
    ///
    /// @param digit the digit, 0 to 9
    /// @throws IllegalArgumentException if the digit is out of range
    public void digit(final int digit) {
        if (digit < 0 || digit > 9) {
            throw new IllegalArgumentException("Not a digit: " + digit);
        }
        if (this.overflow != null) {
            return;
        }
        if (this.entry == null || this.last != Last.DIGIT) {
            this.entry = "0";
        }
        if (this.entry.equals("0")) {
            this.entry = Integer.toString(digit);
        } else if (digitCount(this.entry) < DIGITS) {
            this.entry += digit;
        }
        this.last = Last.DIGIT;
    }

    /// Enters the decimal point, key `■/PM`.
    public void point() {
        if (this.overflow != null) {
            return;
        }
        if (this.entry == null || this.last != Last.DIGIT) {
            this.entry = "0";
        }
        if (this.entry.indexOf('.') < 0) {
            this.entry += ".";
        }
        this.last = Last.DIGIT;
    }

    /// Presses an operator key.
    ///
    /// Right after another operator key the operator is corrected; pressing the same key twice sets
    /// the constant.
    ///
    /// @param operator the operator
    public void operator(final Operator operator) {
        if (this.overflow != null) {
            return;
        }
        switch (this.last) {
            case OPERATOR -> {
                if (this.constant == null && operator == this.pending) {
                    this.constant = this.value;
                    this.constantOperator = operator;
                    this.pending = null;
                } else if (this.constant == null || operator != this.constantOperator) {
                    this.constant = null;
                    this.constantOperator = null;
                    this.pending = operator;
                }
            }
            case CORRECTION -> {
                // The number to correct is dropped; the operator applies to the result before it
                this.value = this.accumulator;
                this.pending = operator;
            }
            default -> {
                this.constant = null;
                this.constantOperator = null;
                final var current = current();
                final var result = this.pending != null
                        ? calculate(this.accumulator, this.pending, current)
                        : current;
                if (result == null) {
                    return;
                }
                this.accumulator = result;
                this.value = result;
                this.entry = null;
                this.pending = operator;
            }
        }
        this.last = Last.OPERATOR;
    }

    /// Presses `=`.
    public void equals() {
        if (this.overflow != null) {
            return;
        }
        final var current = current();
        final BigDecimal result;
        if (this.constant != null) {
            result = calculate(current, this.constantOperator, this.constant);
        } else if (this.pending != null) {
            result = calculate(this.accumulator, this.pending, current);
        } else {
            result = current;
        }
        if (result == null) {
            return;
        }
        this.value = result;
        this.accumulator = null;
        this.pending = null;
        this.entry = null;
        this.last = Last.EQUALS;
    }

    /// Presses `MODE/C`: releases an error, corrects the number being entered or clears everything.
    ///
    /// @return `false` if the calculator was already cleared, so that nothing happened
    public boolean clear() {
        if (this.overflow != null) {
            // Continue with the leading digits, the one that E has covered included
            this.value = this.overflow.signum() == 0 ? BigDecimal.ZERO : this.overflow.stripTrailingZeros();
            this.overflow = null;
            this.accumulator = null;
            this.pending = null;
            this.entry = null;
            this.last = Last.EQUALS;
            return true;
        }
        if (this.last == Last.DIGIT && (this.pending != null || this.constant != null)) {
            this.entry = null;
            this.value = BigDecimal.ZERO;
            // With a constant the 0 shown works like a result
            this.last = this.constant != null ? Last.EQUALS : Last.CORRECTION;
            return true;
        }
        if (isCleared()) {
            return false;
        }
        this.value = BigDecimal.ZERO;
        this.entry = null;
        this.accumulator = null;
        this.pending = null;
        this.constant = null;
        this.constantOperator = null;
        this.last = Last.NONE;
        return true;
    }

    /// Tells whether the calculator is cleared: nothing has been entered since the start or a full clear.
    ///
    /// @return whether everything is cleared
    public boolean isCleared() {
        return this.last == Last.NONE;
    }

    /// Returns what the LCD shows.
    ///
    /// @return the display contents
    public CalculatorDisplay display() {
        final String number;
        if (this.overflow != null) {
            number = format(this.overflow);
        } else if (this.entry != null) {
            number = this.entry.indexOf('.') < 0 ? this.entry + "." : this.entry;
        } else {
            number = format(this.value);
        }
        // After an error only E is shown; the constant remains
        final var operator = this.constant != null ? this.constantOperator
                : this.overflow != null ? null : this.pending;
        return new CalculatorDisplay(number, operator, this.constant != null, this.overflow != null);
    }

    /// The number on the display as operand.
    private BigDecimal current() {
        return this.entry != null ? new BigDecimal(this.entry) : this.value;
    }

    /// Calculates and cuts the result to the display; on overflow or division by zero it sets the error.
    ///
    /// @return the result, or `null` after an error
    private BigDecimal calculate(final BigDecimal left, final Operator operator, final BigDecimal right) {
        if (operator == Operator.DIVIDE && right.signum() == 0) {
            this.overflow = BigDecimal.ZERO;
            return null;
        }
        final var exact = operator.apply(left, right);
        final var cut = cut(exact);
        if (cut == null) {
            // The leading digits with the decimal point at 10⁸; they always fit, because no result of
            // two numbers of the display has more than 16 digits (15 if negative)
            this.overflow = cut(exact.movePointLeft(OVERFLOW_SHIFT));
            return null;
        }
        return cut.signum() == 0 ? BigDecimal.ZERO : cut.stripTrailingZeros();
    }

    /// Cuts a number to the digits of the display, keeping trailing zeros.
    ///
    /// @return the cut number, or `null` if its integer part has too many digits
    private static BigDecimal cut(final BigDecimal number) {
        final var limit = number.signum() < 0 ? DIGITS - 1 : DIGITS;
        final var integer = number.setScale(0, RoundingMode.DOWN).abs();
        final var integerDigits = integer.signum() == 0 ? 1 : integer.precision();
        if (integerDigits > limit) {
            return null;
        }
        return number.setScale(limit - integerDigits, RoundingMode.DOWN);
    }

    /// Formats a cut number with a decimal point.
    private static String format(final BigDecimal number) {
        final var text = number.signum() == 0 ? "0" : number.toPlainString();
        return text.indexOf('.') < 0 ? text + "." : text;
    }

    /// Counts the digits of an entry.
    private static int digitCount(final String entry) {
        return entry.replace(".", "").length();
    }
}
