// Calculator.java: what the calculator does, with no window. Each key is a method (pressDigit, pressPoint,
// pressOperator, pressEquals and the rest), and display() gives back what the display shows. CalcPanel, the
// window's part, only turns clicks into these calls, so Check can test all of this without a window.
//
// The numbers are BigDecimal, not double. A double cannot hold 0.1 exactly, and 0.1 + 0.2 comes out as
// 0.30000000000000004; a BigDecimal keeps the decimal digits you typed, and 0.1 + 0.2 is 0.3.

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

public class Calculator {
    public static final int MAX_DIGITS = 12;                    // the most digits a number on the display has
    public static final String DIVIDE_BY_ZERO = "Cannot divide by 0";
    public static final String TOO_BIG = "Too big to show";

    private String entry = "0";     // the number on the display, as text: the one being typed, or an answer
    private boolean fresh = true;   // true: the next digit starts a new number in place of entry
    private BigDecimal first;       // the number before the operation, or null
    private Op pending;             // the operation that waits for its second number, or null
    private String error;           // a message the display shows in place of a number, or null

    // What the display shows: the error message when there is one, otherwise the number. (Done.)
    public String display() {
        return error != null ? error : entry;
    }

    // The small line above the display: the first number and the operation, such as "12 +", or "". (Done.)
    public String memo() {
        return pending == null ? "" : format(first) + " " + pending.sign();
    }

    // A digit key, 0 to 9.
    public void pressDigit(int digit) {

    if (error != null) {
        pressClear();
    }

    if (fresh) {
        entry = String.valueOf(digit);
        fresh = false;

    } else if (entry.equals("0")) {
        entry = String.valueOf(digit);

    } else if (digits(entry) < MAX_DIGITS) {
        entry += digit;
    }
}

    // The point key: makes the number a decimal.
    public void pressPoint() {

    if (error != null) {
        pressClear();
    }

    if (fresh) {
        entry = "0.";
        fresh = false;

    } else if (!entry.contains(".")) {
        entry += ".";
    }
}

    // a op b: the answer of one operation. Dividing by zero throws ArithmeticException(DIVIDE_BY_ZERO).
    static BigDecimal calculate(BigDecimal a, Op op, BigDecimal b) {

    if (op == Op.DIVIDE && b.signum() == 0) {
        throw new ArithmeticException(DIVIDE_BY_ZERO);
    }

    return switch (op) {
        case PLUS -> a.add(b);
        case MINUS -> a.subtract(b);
        case TIMES -> a.multiply(b);
        case DIVIDE -> a.divide(b, MathContext.DECIMAL64);
    };
}

    // An operation key: plus, minus, times or divide.
    public void pressOperator(Op op) {

    if (error != null) {
        pressClear();
    }

    if (pending != null && !fresh) {
        pressEquals();

        if (error != null) {
            return;
        }
    }

    first = new BigDecimal(entry);

    pending = op;

    fresh = true;
}

    // The = key: the answer of the pending operation.
    public void pressEquals() {

    if (error != null) {
        pressClear();
    }

    if (pending == null) {
        return;
    }

    try {
        entry = format(
            calculate(first, pending, new BigDecimal(entry))
        );

    } catch (ArithmeticException e) {
        error = e.getMessage();
    }

    first = null;
    pending = null;
    fresh = true;
}

    // C: clears everything. (Done.)
    public void pressClear() {
        entry = "0";
        fresh = true;
        first = null;
        pending = null;
        error = null;
    }

    // CE: clears the number on the display, and keeps the pending operation. (Done.)
    public void pressClearEntry() {
        if (error != null) {
            pressClear();
        }
        entry = "0";
        fresh = false;
    }

    // The back key: takes off the last thing typed. An answer is not being typed, so it stays. (Done.)
    public void pressBack() {
        if (error != null) {
            pressClear();
            return;
        }
        if (fresh) {
            return;
        }
        entry = entry.substring(0, entry.length() - 1);
        if (entry.isEmpty() || entry.equals("-")) {
            entry = "0";
        }
    }

    // The sign key: makes the number on the display negative, or positive again. Zero has no sign. (Done.)
    public void pressSign() {
        if (error != null || new BigDecimal(entry).signum() == 0) {
            return;
        }
        entry = entry.startsWith("-") ? entry.substring(1) : "-" + entry;
    }

    // An answer as the display shows it: rounded to MAX_DIGITS digits, with no zeros at the end of a decimal
    // (2.50 shows as 2.5), and with an E only for a very small number. An answer with more than MAX_DIGITS
    // digits before the point throws ArithmeticException(TOO_BIG). (Done.)
    static String format(BigDecimal number) {
        MathContext digits = new MathContext(MAX_DIGITS, RoundingMode.HALF_UP);
        BigDecimal rounded = number.round(digits).stripTrailingZeros();
        if (rounded.signum() == 0) {
            return "0";
        }
        if (rounded.precision() - rounded.scale() > MAX_DIGITS) {
            throw new ArithmeticException(TOO_BIG);
        }
        // toString would write 1000 as 1E+3 once its zeros are stripped: a whole number uses toPlainString
        return rounded.scale() < 0 ? rounded.toPlainString() : rounded.toString();
    }

    // How many digits a number has, leaving out its sign and its point. (Done.)
    static int digits(String number) {
        int count = 0;
        for (char c : number.toCharArray()) {
            if (Character.isDigit(c)) {
                count++;
            }
        }
        return count;
    }
}
