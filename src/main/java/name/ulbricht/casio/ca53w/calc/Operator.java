package name.ulbricht.casio.ca53w.calc;

import java.math.BigDecimal;
import java.math.RoundingMode;

/// The four basic operations; the LCD shows the sign of the pending operation.
public enum Operator {

    /// Addition, key `+`.
    ADD,

    /// Subtraction, key `−`.
    SUBTRACT,

    /// Multiplication, key `×`.
    MULTIPLY,

    /// Division, key `÷`.
    DIVIDE;

    /// Applies the operation without any limit of digits.
    ///
    /// @param left  the left operand
    /// @param right the right operand
    /// @return the exact result; a quotient with a non-terminating expansion has 20 decimal places
    /// @throws ArithmeticException on a division by zero
    BigDecimal apply(final BigDecimal left, final BigDecimal right) {
        return switch (this) {
            case ADD -> left.add(right);
            case SUBTRACT -> left.subtract(right);
            case MULTIPLY -> left.multiply(right);
            case DIVIDE -> left.divide(right, 20, RoundingMode.DOWN);
        };
    }
}
