package name.ulbricht.casio.ca53w.calc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/// The calculator, with the worked examples of both operation guides: keys in, display out.
class CalculatorTest {

    private final Calculator calculator = new Calculator();

    /// Presses keys: digits, `.` for `■/PM`, `+ - * /`, `=` and `C` for `MODE/C`.
    private void press(final String keys) {
        for (final var key : keys.toCharArray()) {
            switch (key) {
                case '.' -> this.calculator.point();
                case '+' -> this.calculator.operator(Operator.ADD);
                case '-' -> this.calculator.operator(Operator.SUBTRACT);
                case '*' -> this.calculator.operator(Operator.MULTIPLY);
                case '/' -> this.calculator.operator(Operator.DIVIDE);
                case '=' -> this.calculator.equals();
                case 'C' -> this.calculator.clear();
                case ' ' -> {
                }
                default -> this.calculator.digit(key - '0');
            }
        }
    }

    /// Checks the display: an optional `K`, an optional operator sign, the number and an optional `E`,
    /// separated by spaces, for example `K × 103.5` or `1.2345678 E`.
    private void assertDisplay(final String expected) {
        final var display = this.calculator.display();
        final var actual = new StringBuilder();
        if (display.constant()) {
            actual.append("K ");
        }
        if (display.operator() != null) {
            actual.append(switch (display.operator()) {
                case ADD -> "+ ";
                case SUBTRACT -> "- ";
                case MULTIPLY -> "× ";
                case DIVIDE -> "÷ ";
            });
        }
        actual.append(display.number());
        if (display.error()) {
            actual.append(" E");
        }
        assertEquals(expected, actual.toString());
    }

    private void check(final String keys, final String expected) {
        press(keys);
        assertDisplay(expected);
    }

    @Test
    void startsCleared() {
        assertDisplay("0.");
        assertTrue(this.calculator.isCleared());
    }

    @Test
    void basicCalculationsJapaneseGuide() {
        // 12.3 + 74 − 90 = −3.7
        check("12.3+74-90=", "-3.7");
        press("CC");
        // (12 − 0.5) × 3 ÷ 7 = 4.9285714…
        check("12-.5*3/7=", "4.9285714");
    }

    @Test
    void operatorSignShowsTheCalculation() {
        check("12.3", "12.3");
        check("+", "+ 12.3");
        check("74", "+ 74.");
        check("-", "- 86.3");
        check("90=", "-3.7");
    }

    @Test
    void constantAdditionJapaneseGuide() {
        check("7++", "K + 7.");
        check("10=", "K + 17.");
        check("12=", "K + 19.");
    }

    @Test
    void constantSubtractionJapaneseGuide() {
        check("12--78=", "K - 66.");
        check("45=", "K - 33.");
    }

    @Test
    void constantMultiplicationJapaneseGuide() {
        check("45**2.3=", "K × 103.5");
        check("5.1=", "K × 229.5");
    }

    @Test
    void constantDivisionJapaneseGuide() {
        check("9.6//78=", "K ÷ 8.125");
        check("1.2=", "K ÷ 0.125");
    }

    @Test
    void constantsEnglishGuide() {
        check("4++3=", "K + 7.");
        check("8=", "K + 12.");
        press("CC");
        check("4--3=", "K - -1.");
        check("8=", "K - 4.");
        press("CC");
        check("4**3=", "K × 12.");
        check("8=", "K × 32.");
        press("CC");
        check("4//3=", "K ÷ 0.75");
        check("8=", "K ÷ 2.");
    }

    @Test
    void powerCalculationEnglishGuide() {
        check("3**=", "K × 9.");
        check("=", "K × 27.");
    }

    @Test
    void thirdPressOfTheSameOperatorKeepsTheConstant() {
        check("7+++10=", "K + 17.");
    }

    @Test
    void singleOperatorEndsTheConstant() {
        press("7++10=");
        check("+5=", "22.");
    }

    @Test
    void wrongOperatorIsCorrected() {
        check("12+-", "- 12.");
        check("3=", "9.");
        press("C");
        check("12+-*", "× 12.");
        check("3=", "36.");
    }

    @Test
    void otherOperatorAfterConstantEndsTheConstant() {
        check("7++*", "× 7.");
        check("3=", "21.");
    }

    @Test
    void wrongNumberIsCorrected() {
        check("12+75", "+ 75.");
        check("C", "+ 0.");
        check("74=", "86.");
    }

    @Test
    void wrongNumberInConstantCalculationIsCorrected() {
        press("7++11");
        check("C10=", "K + 17.");
    }

    @Test
    void operatorAfterCorrectionAppliesToTheFirstNumber() {
        check("12+75C*", "× 12.");
        check("3=", "36.");
        press("C");
        check("12+75C++", "K + 12.");
        check("3=", "K + 15.");
    }

    @Test
    void operatorAfterCorrectionEndsTheConstant() {
        check("7++11C*", "× 0.");
        check("3=", "0.");
    }

    @Test
    void errorKeepsTheConstant() {
        check("99999999++1=", "K + 1.0000000 E");
    }

    @Test
    void entryIsLimitedToEightDigits() {
        check("123456789", "12345678.");
        press("C");
        check(".123456789", "0.1234567");
        press("C");
        check("1.2.3", "1.23");
        press("C");
        check("0007", "7.");
    }

    @Test
    void resultsAreCutNotRounded() {
        check("2/3=", "0.6666666");
        press("C");
        check("1/8=", "0.125");
        press("C");
        check("1/300000000=", "0.");
    }

    @Test
    void negativeResultsHaveSevenDigits() {
        check("1-3/3=", "-0.666666");
        press("C");
        check("1-1234567=", "-1234566.");
        press("C");
        check("0-1234567-1=", "-1234568.");
    }

    @Test
    void overflowShowsLeadingDigitsWithE() {
        check("99999999+1=", "1.0000000 E");
        press("C");
        press("C");
        check("12345678*100=", "12.345678 E");
    }

    @Test
    void largestResultsFit() {
        check("99999999*99999999=", "99999998. E");
        press("CC");
        check("0-9999999*99999999=", "-9999998. E");
        press("CC");
        check("99999999/.0000001=", "9999999.9 E");
    }

    @Test
    void negativeOverflow() {
        check("0-9999999-1=", "-0.100000 E");
    }

    @Test
    void intermediateOverflowStopsTheCalculation() {
        check("99999999*2-99999999=", "1.9999999 E");
    }

    @Test
    void errorLocksTheKeys() {
        press("99999999+1=");
        check("5+3=", "1.0000000 E");
    }

    @Test
    void firstClearAfterErrorContinuesWithTheShownDigits() {
        press("99999999+1=");
        check("C", "1.");
        check("+1=", "2.");
    }

    @Test
    void secondClearAfterErrorStartsANewCalculation() {
        press("99999999+1=");
        press("CC");
        assertTrue(this.calculator.isCleared());
    }

    @Test
    void divisionByZeroIsAnError() {
        check("5/0=", "0. E");
        // As after every error: once to continue, twice for a new calculation
        assertTrue(this.calculator.clear());
        assertTrue(this.calculator.clear());
        assertFalse(this.calculator.clear());
    }

    @Test
    void clearReportsWhenNothingIsLeft() {
        press("12+3=");
        assertTrue(this.calculator.clear());
        assertDisplay("0.");
        assertFalse(this.calculator.clear());
    }

    @Test
    void newNumberAfterResultStartsANewCalculation() {
        press("2+3=");
        check("4*5=", "20.");
    }

    @Test
    void equalsAfterOperatorUsesTheDisplayedNumber() {
        check("12+=", "24.");
    }

    @Test
    void rejectsNonDigits() {
        assertThrows(IllegalArgumentException.class, () -> this.calculator.digit(10));
    }
}
