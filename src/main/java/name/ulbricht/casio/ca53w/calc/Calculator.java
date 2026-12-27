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

    /// The last result or the number before an operator key; shown unless a number is being entered.
    private BigDecimal value = BigDecimal.ZERO;
    /// The number being entered, or `null`.
    private String entry;
    /// The left operand of the pending operation.
    private BigDecimal accumulator;
    private Operator pending;
    private BigDecimal constant;
    private Operator constantOperator;
    /// The number shown with `E`, or `null` without an error.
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
        beginOrContinueEntry();
        if (this.entry.equals("0")) {
            this.entry = Integer.toString(digit);
        } else if (digitCount(this.entry) < DIGITS) {
            this.entry += digit;
        }
    }

    /// Enters the decimal point, key `■/PM`.
    public void point() {
        if (this.overflow != null) {
            return;
        }
        beginOrContinueEntry();
        this.entry = withPoint(this.entry);
    }

    private void beginOrContinueEntry() {
        if (this.last != Last.DIGIT) {
            this.entry = "0";
            this.last = Last.DIGIT;
        }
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
            case OPERATOR -> changeOperator(operator);
            case CORRECTION -> {
                // The number to correct is dropped; the operator applies to the result before it
                this.value = this.accumulator;
                this.pending = operator;
            }
            default -> {
                endConstant();
                final var result = finishPending();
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

    /// Handles an operator key right after another one.
    private void changeOperator(final Operator operator) {
        if (this.constant != null && operator == this.constantOperator) {
            // Pressing the key more than twice keeps the constant
            return;
        }
        if (this.constant == null && operator == this.pending) {
            this.constant = this.value;
            this.constantOperator = operator;
            this.pending = null;
        } else {
            endConstant();
            this.pending = operator;
        }
    }

    private void endConstant() {
        this.constant = null;
        this.constantOperator = null;
    }

    /// Presses `=`.
    public void equals() {
        if (this.overflow != null) {
            return;
        }
        final var result = this.constant != null
                ? calculate(current(), this.constantOperator, this.constant)
                : finishPending();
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
            releaseError();
            return true;
        }
        if (this.last == Last.DIGIT && (this.pending != null || this.constant != null)) {
            dropSecondNumber();
            return true;
        }
        if (isCleared()) {
            return false;
        }
        clearAll();
        return true;
    }

    /// Continues with the leading digits, the one that `E` has covered included.
    private void releaseError() {
        this.value = this.overflow.signum() == 0 ? BigDecimal.ZERO : this.overflow.stripTrailingZeros();
        this.overflow = null;
        this.accumulator = null;
        this.pending = null;
        this.entry = null;
        this.last = Last.EQUALS;
    }

    /// Drops the second number of an operation, so that it can be entered again.
    private void dropSecondNumber() {
        this.entry = null;
        this.value = BigDecimal.ZERO;
        // With a constant the 0 shown works like a result
        this.last = this.constant != null ? Last.EQUALS : Last.CORRECTION;
    }

    private void clearAll() {
        this.value = BigDecimal.ZERO;
        this.entry = null;
        this.accumulator = null;
        this.pending = null;
        endConstant();
        this.last = Last.NONE;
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
            number = withPoint(this.entry);
        } else {
            number = format(this.value);
        }
        return new CalculatorDisplay(number, shownOperator(), this.constant != null, this.overflow != null);
    }

    private Operator shownOperator() {
        if (this.constant != null) {
            return this.constantOperator;
        }
        // After an error only E is shown
        return this.overflow != null ? null : this.pending;
    }

    /// The number on the display as operand.
    private BigDecimal current() {
        return this.entry != null ? new BigDecimal(this.entry) : this.value;
    }

    /// Applies the pending operation to the number on the display; without one, that number is the result.
    ///
    /// @return the result, or `null` after an error
    private BigDecimal finishPending() {
        return this.pending != null ? calculate(this.accumulator, this.pending, current()) : current();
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
        return withPoint(number.signum() == 0 ? "0" : number.toPlainString());
    }

    private static String withPoint(final String number) {
        return number.indexOf('.') < 0 ? number + "." : number;
    }

    /// Counts the digits of an entry.
    private static int digitCount(final String entry) {
        return entry.replace(".", "").length();
    }
}
