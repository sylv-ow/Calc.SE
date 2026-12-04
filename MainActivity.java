package com.example.calculator;

import android.os.Bundle;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.List;

/**
 * MainActivity = the screen of the calculator.
 * It only does the INTERFACE work: it reacts to button taps, builds the
 * expression text, and shows things on the screen.
 * The real math is done by CalculatorEngine, and the history is
 * saved by HistoryManager.
 *
 * Internally the expression uses the simple characters + - * /
 * On screen we replace * and / with the nicer symbols × and ÷.
 */
public class MainActivity extends AppCompatActivity {

    private static final int MAX_LENGTH = 40;   // longest expression allowed

    private TextView expressionText;   // small gray line (the expression)
    private TextView resultText;       // big white line (the result)

    private final StringBuilder expression = new StringBuilder();
    private boolean justEvaluated = false;      // true right after pressing "="
    private String lastEquation = "";           // e.g. "2+3 =" shown after "="

    private CalculatorEngine engine;
    private HistoryManager history;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        expressionText = findViewById(R.id.expressionText);
        resultText = findViewById(R.id.resultText);
        engine = new CalculatorEngine();
        history = new HistoryManager(this);

        // Keep the calculator away from the status bar and navigation bar.
        View root = findViewById(R.id.root);
        ViewCompat.setOnApplyWindowInsetsListener(root, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        // Restore the state after a screen rotation.
        if (savedInstanceState != null) {
            expression.append(savedInstanceState.getString("expr", ""));
            justEvaluated = savedInstanceState.getBoolean("evaluated", false);
            lastEquation = savedInstanceState.getString("equation", "");
        }
        updateDisplay();
    }

    @Override
    protected void onSaveInstanceState(Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString("expr", expression.toString());
        outState.putBoolean("evaluated", justEvaluated);
        outState.putString("equation", lastEquation);
    }

    // ------------------------------------------------------------------
    // Button handling
    // ------------------------------------------------------------------

    /** Every calculator button calls this method (android:onClick in the XML).
     *  The button's android:tag tells us which button it is. */
    public void onButtonClick(View view) {
        String tag = String.valueOf(view.getTag());

        switch (tag) {
            case "C":
                clearAll();
                break;
            case "DEL":
                deleteLast();
                break;
            case "SIGN":
                toggleSign();
                break;
            case "%":
                appendPercent();
                break;
            case "+":
            case "-":
            case "*":
            case "/":
                appendOperator(tag.charAt(0));
                break;
            case ".":
                appendDecimal();
                break;
            case "=":
                calculate();
                return;                 // calculate() updates the screen itself
            default:
                appendDigit(tag);       // "0" ... "9"
                break;
        }
        updateDisplay();
    }

    /** The History button. Shows the saved calculations in a dialog. */
    public void onHistoryClick(View view) {
        final List<String> items = history.getAll();

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle(R.string.history_title);

        if (items.isEmpty()) {
            builder.setMessage(R.string.history_empty);
        } else {
            // Tapping an entry loads its result back into the calculator.
            builder.setItems(items.toArray(new String[0]), (dialog, which) -> {
                String entry = items.get(which);
                int index = entry.lastIndexOf(" = ");
                if (index < 0) {
                    return;
                }
                expression.setLength(0);
                expression.append(entry.substring(index + 3));
                lastEquation = entry.substring(0, index) + " =";
                justEvaluated = true;
                updateDisplay();
            });
            builder.setNeutralButton(R.string.history_clear, (dialog, which) -> history.clear());
        }
        builder.setPositiveButton(R.string.close, null);
        builder.show();
    }

    // ------------------------------------------------------------------
    // Building the expression
    // ------------------------------------------------------------------

    private void appendDigit(String digit) {
        startNewIfEvaluated();
        if (expression.length() >= MAX_LENGTH) {
            return;
        }
        if (expression.length() > 0 && lastChar() == '%') {
            return;                                    // no digit right after %
        }
        if (getLastNumber().equals("0")) {
            expression.setLength(expression.length() - 1);   // avoid "05"
        }
        expression.append(digit);
    }

    private void appendDecimal() {
        startNewIfEvaluated();
        if (expression.length() >= MAX_LENGTH) {
            return;
        }
        if (expression.length() > 0 && lastChar() == '%') {
            return;
        }
        String number = getLastNumber();
        if (number.contains(".")) {
            return;                                    // only one dot per number
        }
        if (number.isEmpty()) {
            expression.append("0");                    // ".5" becomes "0.5"
        }
        expression.append(".");
    }

    private void appendOperator(char op) {
        justEvaluated = false;                         // continue with the result
        int length = expression.length();

        if (length == 0) {
            if (op == '-') {
                expression.append(op);                 // allow a negative start
            }
            return;
        }
        if (isOperator(lastChar())) {
            if (length == 1) {
                return;                                // only a "-" so far
            }
            expression.setCharAt(length - 1, op);      // replace the old operator
            return;
        }
        if (length >= MAX_LENGTH) {
            return;
        }
        expression.append(op);
    }

    private void appendPercent() {
        justEvaluated = false;
        if (expression.length() == 0 || expression.length() >= MAX_LENGTH) {
            return;
        }
        char last = lastChar();
        if (Character.isDigit(last) || last == '%') {
            expression.append('%');
        }
    }

    /** Changes the sign of the last number: 5 -> -5, -5 -> 5. */
    private void toggleSign() {
        justEvaluated = false;
        String number = getLastNumber();
        if (number.isEmpty()) {
            return;
        }
        int start = expression.length() - number.length();

        if (start == 0) {
            expression.insert(0, '-');
            return;
        }
        char before = expression.charAt(start - 1);
        if (before == '-') {
            if (start - 1 == 0 || isOperator(expression.charAt(start - 2))) {
                expression.deleteCharAt(start - 1);          // remove the minus sign
            } else {
                expression.setCharAt(start - 1, '+');        // 8-3  ->  8+3
            }
        } else if (before == '+') {
            expression.setCharAt(start - 1, '-');            // 8+3  ->  8-3
        } else {
            expression.insert(start, '-');                   // 8*3  ->  8*-3
        }
    }

    private void deleteLast() {
        justEvaluated = false;
        if (expression.length() > 0) {
            expression.deleteCharAt(expression.length() - 1);
        }
    }

    private void clearAll() {
        expression.setLength(0);
        justEvaluated = false;
        lastEquation = "";
    }

    // ------------------------------------------------------------------
    // Calculating
    // ------------------------------------------------------------------

    private void calculate() {
        String expr = cleanExpression();
        if (expr.isEmpty() || justEvaluated) {
            return;
        }
        try {
            String result = engine.evaluate(expr);

            history.add(toDisplay(expr) + " = " + result);
            lastEquation = toDisplay(expr) + " =";

            expression.setLength(0);
            expression.append(result);
            justEvaluated = true;
            updateDisplay();
        } catch (ArithmeticException e) {
            resultText.setText(R.string.error_divide_zero);
        } catch (IllegalArgumentException e) {
            resultText.setText(R.string.error_invalid);
        } catch (Exception e) {
            resultText.setText(R.string.error_generic);
        }
    }

    // ------------------------------------------------------------------
    // Showing things on the screen
    // ------------------------------------------------------------------

    private void updateDisplay() {
        if (justEvaluated) {
            expressionText.setText(lastEquation);
            resultText.setText(expression.toString());
            return;
        }

        expressionText.setText(toDisplay(expression.toString()));

        if (expression.length() == 0) {
            resultText.setText("0");
            return;
        }
        // Live preview of the result while the user types.
        try {
            resultText.setText(engine.evaluate(cleanExpression()));
        } catch (Exception e) {
            resultText.setText("");
        }
    }

    // ------------------------------------------------------------------
    // Small helpers
    // ------------------------------------------------------------------

    private void startNewIfEvaluated() {
        if (justEvaluated) {
            expression.setLength(0);
            justEvaluated = false;
        }
    }

    private boolean isOperator(char c) {
        return c == '+' || c == '-' || c == '*' || c == '/';
    }

    private char lastChar() {
        return expression.charAt(expression.length() - 1);
    }

    /** Returns the number at the end of the expression ("" if there is none). */
    private String getLastNumber() {
        int i = expression.length();
        while (i > 0 && (Character.isDigit(expression.charAt(i - 1))
                || expression.charAt(i - 1) == '.')) {
            i--;
        }
        return expression.substring(i);
    }

    /** The expression without operators at its end ("5+" becomes "5"). */
    private String cleanExpression() {
        int end = expression.length();
        while (end > 0 && isOperator(expression.charAt(end - 1))) {
            end--;
        }
        return expression.substring(0, end);
    }

    /** Replaces * and / with the symbols shown to the user. */
    private String toDisplay(String text) {
        return text.replace('*', '×').replace('/', '÷');
    }
}
