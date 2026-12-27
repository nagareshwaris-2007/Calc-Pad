// Check.java: checks your code the way a reviewer would.
//
// javac builds it together with your code. Run it in this folder:
//
//     javac -d out *.java
//     java -cp out Check
//
// Each line says PASS or FAIL, and a FAIL line says what came back instead. Build again after every change:
// the checks run the code from your last build. They type into your methods and read what they print, and
// checks that save files use temporary files, so your own files stay as they are. You do not need to
// change this file.

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Scanner;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.awt.Component;
import java.awt.Container;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

public class Check {
    static final int SECONDS = 10;                  // the most time one check may take
    static int passed = 0;
    static int failed = 0;
    static final List<Path> temporary = new ArrayList<>();

    // ---------------------------------------------------------------- what a check can report
    static class Failed extends RuntimeException {
        Failed(String message) {
            super(message);
        }
    }

    interface Body {
        void run() throws Exception;
    }

    static void expect(boolean ok, String message) {
        if (!ok) throw new Failed(message);
    }

    // expectSame(what, expected, actual): a FAIL line that shows both values
    static void expectSame(String what, Object expected, Object actual) {
        boolean same = expected == null ? actual == null
                : expected instanceof Double && actual instanceof Double
                        ? Math.abs((Double) expected - (Double) actual) < 1e-9
                        : expected.equals(actual);
        if (!same) throw new Failed(what + " gave " + show(actual) + ", expected " + show(expected));
    }

    // expectThrows(what, kind, body): body must throw kind (or a subclass); gives back what it threw
    static <T extends Throwable> T expectThrows(String what, Class<T> kind, Body body) throws Exception {
        try {
            body.run();
        } catch (Throwable thrown) {
            if (isTodo(thrown)) throw (RuntimeException) thrown;
            if (kind.isInstance(thrown)) return kind.cast(thrown);
            throw new Failed(what + " threw " + thrown.getClass().getSimpleName() + " (" + thrown.getMessage()
                    + "), expected " + kind.getSimpleName());
        }
        throw new Failed(what + " threw nothing, expected " + kind.getSimpleName());
    }

    // ---------------------------------------------------------------- how values look in a FAIL line
    static String show(Object value) {
        if (value == null) return "null";
        if (value instanceof String) {
            String text = (String) value;
            if (text.length() > 300) text = text.substring(0, 300) + " (and more)";
            return "\"" + text.replace("\n", "\\n").replace("\t", "\\t").replace("\"", "\\\"") + "\"";
        }
        if (value instanceof Character) return "'" + value + "'";
        if (value instanceof Collection) {
            List<String> parts = new ArrayList<>();
            for (Object item : (Collection<?>) value) parts.add(show(item));
            return "[" + String.join(", ", parts) + "]";
        }
        if (value instanceof Map) {
            List<String> parts = new ArrayList<>();
            for (Map.Entry<?, ?> e : ((Map<?, ?>) value).entrySet()) {
                parts.add(show(e.getKey()) + "=" + show(e.getValue()));
            }
            return "{" + String.join(", ", parts) + "}";
        }
        return String.valueOf(value);
    }

    // ---------------------------------------------------------------- typing in and reading what is printed
    // typing("85", "92"): a Scanner that reads those lines, as if a person typed them and pressed Enter
    static Scanner typing(String... lines) {
        StringBuilder text = new StringBuilder();
        for (String line : lines) text.append(line).append('\n');
        return new Scanner(text.toString());
    }

    // A screen to print on: pass screen.out where your method takes a PrintStream, then read screen.text()
    static final class Screen {
        final ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        final PrintStream out = new PrintStream(bytes, true, StandardCharsets.UTF_8);

        String text() {
            return bytes.toString(StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
    }

    // A temporary file with these lines (deleted at the end), for checks that read or save files
    static Path tempFile(String suffix, String... lines) throws Exception {
        Path file = Files.createTempFile("check-temp-", suffix);
        Files.write(file, List.of(lines), StandardCharsets.UTF_8);
        temporary.add(file);
        return file;
    }

    static Path tempPath(String suffix) throws Exception {
        Path file = tempFile(suffix);
        Files.delete(file);
        return file;
    }

    // ---------------------------------------------------------------- running one check
    static boolean isTodo(Throwable thrown) {
        return thrown instanceof UnsupportedOperationException && thrown.getMessage() != null
                && thrown.getMessage().startsWith("TODO ");
    }

    static String where(Throwable thrown) {
        for (StackTraceElement frame : thrown.getStackTrace()) {
            String file = frame.getFileName();
            if (file != null && !file.equals("Check.java") && frame.getClassName().indexOf('.') < 0
                    && frame.getLineNumber() > 0) {
                return " at " + file + ":" + frame.getLineNumber();
            }
        }
        return "";
    }

    static String explain(Throwable thrown) {
        if (thrown instanceof Failed) return thrown.getMessage();
        if (isTodo(thrown)) return "not written yet: " + thrown.getMessage();
        if (thrown instanceof NoSuchElementException && String.valueOf(thrown.getMessage()).contains("No line")
                || thrown instanceof NoSuchElementException && thrown.getMessage() == null) {
            return "kept reading after the typed lines ran out" + where(thrown)
                    + ": does it ask again forever, or read one line too many?";
        }
        String message = thrown.getMessage() == null ? "" : ": " + thrown.getMessage();
        return "threw " + thrown.getClass().getSimpleName() + message + where(thrown);
    }

    static final ExecutorService worker = Executors.newCachedThreadPool(task -> {
        Thread thread = new Thread(task);
        thread.setDaemon(true);
        return thread;
    });

    static void check(String name, Body body) {
        Future<?> running = worker.submit(() -> {
            body.run();
            return null;
        });
        String problem = null;
        try {
            running.get(SECONDS, TimeUnit.SECONDS);
        } catch (TimeoutException e) {
            running.cancel(true);
            problem = "took more than " + SECONDS + " seconds: is there a loop that never ends?";
        } catch (ExecutionException e) {
            problem = explain(e.getCause());
        } catch (InterruptedException e) {
            problem = "was stopped";
        }
        if (problem == null) {
            passed++;
            System.out.println("  PASS  " + name);
        } else {
            failed++;
            System.out.println("  FAIL  " + name);
            for (String line : problem.split("\n")) System.out.println("        " + line);
        }
    }

    public static void main(String[] args) throws Exception {
        Locale.setDefault(Locale.US);              // 2.50, not 2,50, whatever the computer's language
        System.out.println("Checking Calc Pad");
        System.out.println();
        all();
        System.out.println();
        System.out.println(passed + " of " + (passed + failed) + " checks passed.");
        for (Path file : temporary) Files.deleteIfExists(file);
        System.exit(0);
    }

    static void all() throws Exception {
        // Keys for the checks, one character a key: 0 to 9, the point, + - * / and =, C, E for CE, < for back and ~ for
        // the sign key
        class Keys {
            static Calculator press(Calculator calculator, String keys) {
                for (char key : keys.toCharArray()) {
                    switch (key) {
                        case '.' -> calculator.pressPoint();
                        case '+' -> calculator.pressOperator(Op.PLUS);
                        case '-' -> calculator.pressOperator(Op.MINUS);
                        case '*' -> calculator.pressOperator(Op.TIMES);
                        case '/' -> calculator.pressOperator(Op.DIVIDE);
                        case '=' -> calculator.pressEquals();
                        case 'C' -> calculator.pressClear();
                        case 'E' -> calculator.pressClearEntry();
                        case '<' -> calculator.pressBack();
                        case '~' -> calculator.pressSign();
                        default -> calculator.pressDigit(key - '0');
                    }
                }
                return calculator;
            }

            // The keys as a FAIL line names them: 1 2 + 3 =, with CE, back and sign spelled out
            static String named(String keys) {
                List<String> names = new ArrayList<>();
                for (char key : keys.toCharArray()) {
                    names.add(key == 'E' ? "CE" : key == '<' ? "back" : key == '~' ? "sign" : String.valueOf(key));
                }
                return String.join(" ", names);
            }

            // Each pair: the keys, then what the display should show after them, on a new calculator
            static void expectDisplays(String... pairs) {
                for (int i = 0; i < pairs.length; i += 2) {
                    String shown = press(new Calculator(), pairs[i]).display();
                    expectSame("the keys " + named(pairs[i]), pairs[i + 1], shown);
                }
            }

            // Text with the signs written as a terminal can show them: - * / for minus, times and divide
            static String ascii(String text) {
                return text.replace(Op.MINUS.sign(), "-").replace(Op.TIMES.sign(), "*").replace(Op.DIVIDE.sign(), "/")
                        .replace(CalcPanel.BACK, "back").replace(CalcPanel.SIGN, "sign");
            }
        }

        // The window's parts are made and clicked on Swing's own thread, the event dispatch thread, as in the program
        class OnSwing {
            static <T> T call(Callable<T> work) throws Exception {
                FutureTask<T> task = new FutureTask<>(work);
                SwingUtilities.invokeLater(task);
                try {
                    return task.get();
                } catch (ExecutionException e) {
                    if (e.getCause() instanceof Exception cause) {
                        throw cause;
                    }
                    throw e;
                }
            }

            // Every button inside a part of the window, in order
            static List<JButton> buttons(Container part) {
                List<JButton> found = new ArrayList<>();
                for (Component child : part.getComponents()) {
                    if (child instanceof JButton button) {
                        found.add(button);
                    } else if (child instanceof Container inner) {
                        found.addAll(buttons(inner));
                    }
                }
                return found;
            }
        }

        check("Op, format and a new calculator work as given (done for you)", () -> {
            expectSame("Op.of(Op.TIMES.sign())", Op.TIMES, Op.of(Op.TIMES.sign()));
            expectSame("Op.of(\"=\")", null, Op.of("="));
            expectSame("format(2.50)", "2.5", Calculator.format(new BigDecimal("2.50")));
            expectSame("format(1000)", "1000", Calculator.format(new BigDecimal("1000")));
            expectSame("format(0.6666666666666667)", "0.666666666667",
                    Calculator.format(new BigDecimal("0.6666666666666667")));
            expectSame("format(-0.0)", "0", Calculator.format(new BigDecimal("-0.0")));
            ArithmeticException big = expectThrows("format(1000000000000)", ArithmeticException.class,
                    () -> Calculator.format(new BigDecimal("1000000000000")));
            expectSame("its message", Calculator.TOO_BIG, big.getMessage());
            expectSame("the display of a new calculator", "0", new Calculator().display());
        });

        check("window makes the Calc Pad window, with the panel in it (TODO 1)", () -> {
            String problem = OnSwing.call(() -> {
                JFrame frame = CalcPad.window();
                try {
                    if (!"Calc Pad".equals(frame.getTitle())) {
                        return "the window's title is " + show(frame.getTitle()) + ", expected \"Calc Pad\"";
                    }
                    if (frame.getDefaultCloseOperation() != JFrame.EXIT_ON_CLOSE) {
                        return "closing the window would not end the program: setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE)";
                    }
                    if (frame.getContentPane().getComponentCount() != 1
                            || !(frame.getContentPane().getComponent(0) instanceof CalcPanel)) {
                        return "the window should hold one CalcPanel: add(new CalcPanel(new Calculator()))";
                    }
                    if (frame.isResizable()) {
                        return "the window can be resized: setResizable(false)";
                    }
                    if (!frame.isDisplayable()) {
                        return "the window has no size yet: call pack()";
                    }
                    return null;
                } finally {
                    frame.dispose();
                }
            });
            expect(problem == null, problem);
        });

        check("The grid holds the 20 keys of KEYS, each with one action listener (TODO 2)", () -> {
            String problem = OnSwing.call(() -> {
                List<JButton> keys = OnSwing.buttons(new CalcPanel(new Calculator()).grid);
                List<String> labels = new ArrayList<>();
                for (String[] row : CalcPanel.KEYS) {
                    labels.addAll(List.of(row));
                }
                if (keys.size() != labels.size()) {
                    return "the grid has " + keys.size() + " keys, expected " + labels.size() + ": one for each label in KEYS";
                }
                for (int i = 0; i < keys.size(); i++) {
                    String text = Keys.ascii(keys.get(i).getText());
                    String label = Keys.ascii(labels.get(i));
                    if (!text.equals(label)) {
                        return "key " + (i + 1) + " is " + text + ", expected " + label + ": add the keys row by row, as in KEYS";
                    }
                    int listeners = keys.get(i).getActionListeners().length;
                    if (listeners != 1) {
                        return "the key " + label + " has " + listeners + " action listeners, expected 1, which calls press";
                    }
                }
                return null;
            });
            expect(problem == null, problem);
        });

        check("press calls the Calculator method for each key, then shows the display (TODO 3)", () -> {
            // A stand-in Calculator: it only notes which method was called, and its display shows that
            class Spy extends Calculator {
                String called = "nothing";

                @Override public void pressDigit(int digit) { called = "pressDigit(" + digit + ")"; }
                @Override public void pressPoint() { called = "pressPoint()"; }
                @Override public void pressOperator(Op op) { called = "pressOperator(" + op + ")"; }
                @Override public void pressEquals() { called = "pressEquals()"; }
                @Override public void pressClear() { called = "pressClear()"; }
                @Override public void pressClearEntry() { called = "pressClearEntry()"; }
                @Override public void pressBack() { called = "pressBack()"; }
                @Override public void pressSign() { called = "pressSign()"; }
                @Override public String display() { return called; }
                @Override public String memo() { return ""; }
            }
            String[][] cases = {
                {"7", "pressDigit(7)"}, {"0", "pressDigit(0)"}, {".", "pressPoint()"}, {"=", "pressEquals()"},
                {Op.PLUS.sign(), "pressOperator(PLUS)"}, {Op.MINUS.sign(), "pressOperator(MINUS)"},
                {Op.TIMES.sign(), "pressOperator(TIMES)"}, {Op.DIVIDE.sign(), "pressOperator(DIVIDE)"},
                {"C", "pressClear()"}, {"CE", "pressClearEntry()"}, {CalcPanel.BACK, "pressBack()"},
                {CalcPanel.SIGN, "pressSign()"},
            };
            String problem = OnSwing.call(() -> {
                Spy spy = new Spy();
                CalcPanel panel = new CalcPanel(spy);
                for (String[] one : cases) {
                    spy.called = "nothing";
                    panel.press(one[0]);
                    String key = Keys.ascii(one[0]);
                    if (!spy.called.equals(one[1])) {
                        return "the key " + key + " called " + spy.called + ", expected " + one[1];
                    }
                    if (!panel.display.getText().equals(one[1])) {
                        return "after the key " + key + ", the display did not change: end press with refresh()";
                    }
                }
                return null;
            });
            expect(problem == null, problem);
        });

        check("pressDigit: digits go at the end, a 0 in front goes, and 12 digits at most (TODO 4)", () -> {
            Keys.expectDisplays("7", "7", "123", "123", "007", "7", "0", "0", "100", "100",
                    "1234567890123", "123456789012");
        });

        check("pressPoint makes a decimal, with one point at most (TODO 5)", () -> {
            Keys.expectDisplays(".", "0.", ".5", "0.5", "1.5", "1.5", "0.05", "0.05", "1.5.2", "1.52", "1..", "1.");
        });

        check("calculate adds, takes away, multiplies and divides, with exact decimals (TODO 6)", () -> {
            String[][] sums = {{"0.1", "PLUS", "0.2", "0.3"}, {"7", "MINUS", "10", "-3"}, {"1.5", "TIMES", "4", "6"},
                {"10", "DIVIDE", "4", "2.5"}, {"1", "DIVIDE", "3", "0.333333333333"}};
            for (String[] sum : sums) {
                String what = "calculate(" + sum[0] + ", " + sum[1] + ", " + sum[2] + ")";
                BigDecimal answer = Calculator.calculate(new BigDecimal(sum[0]), Op.valueOf(sum[1]), new BigDecimal(sum[2]));
                expect(answer != null, what + " gave null");
                expectSame(what + ", as the display shows it,", sum[3], Calculator.format(answer));
            }
        });

        check("calculate: dividing by 0 or 0.0 throws ArithmeticException(DIVIDE_BY_ZERO) (TODO 6)", () -> {
            for (String zero : new String[] {"0", "0.0"}) {
                ArithmeticException e = expectThrows("calculate(5, DIVIDE, " + zero + ")", ArithmeticException.class,
                        () -> Calculator.calculate(new BigDecimal("5"), Op.DIVIDE, new BigDecimal(zero)));
                expectSame("the message for dividing by " + zero, Calculator.DIVIDE_BY_ZERO, e.getMessage());
            }
        });

        check("pressOperator keeps the first number and the operation (TODO 7)", () -> {
            Calculator calculator = Keys.press(new Calculator(), "12+");
            expectSame("the display after the keys 1 2 +", "12", calculator.display());
            expectSame("the line above it", "12 +", Keys.ascii(calculator.memo()));
            Keys.press(calculator, "-");
            expectSame("the line above after one more key, -,", "12 -", Keys.ascii(calculator.memo()));
            Keys.press(calculator, "5");
            expectSame("the display after the key 5", "5", calculator.display());
            expectSame("the line above it", "12 -", Keys.ascii(calculator.memo()));
        });

        check("pressEquals shows the answer, and one operation can follow another (TODO 8)", () -> {
            Keys.expectDisplays("12+3=", "15", "0.1+0.2=", "0.3", "7-10=", "-3", "1.5*4=", "6", "1/3=", "0.333333333333",
                    "2/3=", "0.666666666667", "2+3*4=", "20", "2+3=*2=", "10", "2+3=7", "7", "5=", "5");
            Calculator calculator = Keys.press(new Calculator(), "2+3*");
            expectSame("the display after the keys 2 + 3 *", "5", calculator.display());
            expectSame("the line above it", "5 *", Keys.ascii(calculator.memo()));
            expectSame("the line above after the keys 2 + 3 =", "", Keys.press(new Calculator(), "2+3=").memo());
        });

        check("Dividing by 0 shows a message, not a crash, and the next key starts again (TODO 8)", () -> {
            Keys.expectDisplays("9/0=", Calculator.DIVIDE_BY_ZERO, "9/0.0=", Calculator.DIVIDE_BY_ZERO,
                    "9/0*", Calculator.DIVIDE_BY_ZERO, "9/0=4", "4", "9/0=+", "0", "9/0==", "0",
                    "999999999999*10=", Calculator.TOO_BIG);
            expectSame("the line above after the keys 9 / 0 =", "", Keys.press(new Calculator(), "9/0=").memo());
        });

        check("The C, CE, back and sign keys work once digits do (done for you, with TODO 4)", () -> {
            Keys.expectDisplays("123<", "12", "12<<<", "0", "5~", "-5", "5~~", "5", "5~<", "0", "0~", "0",
                    "12E", "0", "12E3", "3", "12C", "0", "12C4", "4");
        });

        check("The window: clicking its keys works the calculator (TODOs 2 to 8)", () -> {
            String problem = OnSwing.call(() -> {
                CalcPanel panel = new CalcPanel(new Calculator());
                Map<String, JButton> keys = new HashMap<>();
                for (JButton key : OnSwing.buttons(panel)) {
                    keys.put(Keys.ascii(key.getText()), key);
                }
                String[][] runs = {{"1 2 . 5 * 4 =", "50"}, {"C", "0"}, {"7 / 0 =", Calculator.DIVIDE_BY_ZERO}, {"3", "3"}};
                for (String[] run : runs) {
                    for (String name : run[0].split(" ")) {
                        JButton key = keys.get(name);
                        if (key == null) {
                            return "there is no key " + name + " in the window";
                        }
                        key.doClick(0);
                    }
                    if (!panel.display.getText().equals(run[1])) {
                        return "after clicking " + run[0] + ", the display showed " + show(panel.display.getText())
                                + ", expected " + show(run[1]);
                    }
                }
                return null;
            });
            expect(problem == null, problem);
        });
    }
}
