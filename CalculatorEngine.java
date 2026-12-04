package com.example.calculator;

import java.math.BigDecimal;
import java.math.MathContext;

/**
 * CalculatorEngine = the "brain" of the app.
 * It knows NOTHING about buttons or screens. It only takes a text such as
 * "2+3*4" and returns the answer as text ("14").
 *
 * Supported characters: digits, '.', '+', '-', '*', '/', '%'
 *
 * It uses a "recursive descent parser" which is just a clean way to respect
 * math priority (multiplication and division before addition and subtraction):
 *
 *   expression = term   { (+ | -) term }
 *   term       = factor { (* | /) factor }
 *   factor     = - factor  |  number { % }
 */
public class CalculatorEngine {

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private String input;   // the text we are reading
    private int pos;        // the position of the character we are reading now

    /** Calculates the expression and returns the result as text. */
    public String evaluate(String expression) {
        if (expression == null || expression.trim().isEmpty()) {
            throw new IllegalArgumentException("Empty expression");
        }
        input = expression.trim();
        pos = 0;

        BigDecimal value = parseExpression();

        // If we did not read the whole text, something in it was invalid.
        if (pos != input.length()) {
            throw new IllegalArgumentException("Invalid expression");
        }
        return format(value);
    }

    // expression = term { (+ | -) term }
    private BigDecimal parseExpression() {
        BigDecimal result = parseTerm();
        while (pos < input.length()) {
            char c = input.charAt(pos);
            if (c == '+') {
                pos++;
                result = result.add(parseTerm());
            } else if (c == '-') {
                pos++;
                result = result.subtract(parseTerm());
            } else {
                break;
            }
        }
        return result;
    }

    // term = factor { (* | /) factor }
    private BigDecimal parseTerm() {
        BigDecimal result = parseFactor();
        while (pos < input.length()) {
            char c = input.charAt(pos);
            if (c == '*') {
                pos++;
                result = result.multiply(parseFactor());
            } else if (c == '/') {
                pos++;
                BigDecimal divisor = parseFactor();
                if (divisor.signum() == 0) {
                    throw new ArithmeticException("Cannot divide by zero");
                }
                result = result.divide(divisor, MathContext.DECIMAL64);
            } else {
                break;
            }
        }
        return result;
    }

    // factor = - factor | number { % }
    private BigDecimal parseFactor() {
        if (pos >= input.length()) {
            throw new IllegalArgumentException("Invalid expression");
        }
        if (input.charAt(pos) == '-') {          // negative number
            pos++;
            return parseFactor().negate();
        }
        BigDecimal value = parseNumber();
        while (pos < input.length() && input.charAt(pos) == '%') {
            pos++;
            value = value.divide(HUNDRED);       // 50% -> 0.5
        }
        return value;
    }

    // Reads digits with at most one decimal point.
    private BigDecimal parseNumber() {
        int start = pos;
        boolean hasDot = false;
        while (pos < input.length()) {
            char c = input.charAt(pos);
            if (Character.isDigit(c)) {
                pos++;
            } else if (c == '.' && !hasDot) {
                hasDot = true;
                pos++;
            } else {
                break;
            }
        }
        String text = input.substring(start, pos);
        if (text.isEmpty() || text.equals(".")) {
            throw new IllegalArgumentException("Invalid expression");
        }
        if (text.endsWith(".")) {
            text = text + "0";                   // "5." becomes "5.0"
        }
        return new BigDecimal(text);
    }

    // Removes useless zeros: 2.50 -> 2.5, 4.0 -> 4
    private String format(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
