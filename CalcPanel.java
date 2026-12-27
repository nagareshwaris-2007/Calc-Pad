// CalcPanel.java: the inside of the calculator's window: the display at the top, and the keys in a grid below
// it. A click on a key calls press with the key's label; press tells the Calculator what was pressed, then
// shows what the Calculator's display shows.

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

public final class CalcPanel extends JPanel {
    static final String BACK = "\u2190";            // the back key: a left arrow
    static final String SIGN = "\u00B1";            // the sign key: a plus-minus sign

    // The keys, row by row, as the grid shows them. (Done.)
    static final String[][] KEYS = {
        {"C", "CE", BACK, Op.DIVIDE.sign()},
        {"7", "8", "9", Op.TIMES.sign()},
        {"4", "5", "6", Op.MINUS.sign()},
        {"1", "2", "3", Op.PLUS.sign()},
        {SIGN, "0", ".", "="},
    };

    static final Color BACKGROUND = new Color(0xEEF0F6);
    static final Color SCREEN = new Color(0x1E2140);
    static final Color MEMO_TEXT = new Color(0xA9AED6);
    static final Color INK = new Color(0x1E2140);
    static final Color FUNCTION = new Color(0xDDE0EC);
    static final Color OPERATION = new Color(0xFFE2C4);
    static final Color OPERATION_INK = new Color(0x9A3F0B);
    static final Color EQUALS = new Color(0xD9590F);

    final Calculator calculator;
    final JLabel memo = new JLabel(" ", SwingConstants.RIGHT);       // the small line, such as "12 +"
    final JLabel display = new JLabel("0", SwingConstants.RIGHT);    // the number, or a message
    final JPanel grid = new JPanel(new GridLayout(KEYS.length, 4, 6, 6));

    public CalcPanel(Calculator calculator) {
        super(new BorderLayout(0, 10));
        this.calculator = calculator;
        setBackground(BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        add(screen(), BorderLayout.NORTH);
        grid.setOpaque(false);
        add(grid, BorderLayout.CENTER);
        for (String[] row : KEYS) {
    for (String label : row) {
        JButton button = key(label);

        button.addActionListener(event -> press(label));

        grid.add(button);
    }
}
        refresh();
    }

    // A key was clicked: tell the calculator, then show what its display shows.
    void press(String label) {

    Op op = Op.of(label);

    if (op != null) {
        calculator.pressOperator(op);

    } else if (label.equals(".")) {
        calculator.pressPoint();

    } else if (label.equals("=")) {
        calculator.pressEquals();

    } else if (label.equals("C")) {
        calculator.pressClear();

    } else if (label.equals("CE")) {
        calculator.pressClearEntry();

    } else if (label.equals(BACK)) {
        calculator.pressBack();

    } else if (label.equals(SIGN)) {
        calculator.pressSign();

    } else {
        calculator.pressDigit(Integer.parseInt(label));
    }

    refresh();
}

    // Shows what the calculator shows; a long number or a message gets smaller letters, so it fits. (Done.)
    void refresh() {
        String text = calculator.display();
        display.setText(text);
        float size = text.length() <= 10 ? 40f : text.length() <= 14 ? 28f : 20f;
        display.setFont(display.getFont().deriveFont(size));
        String above = calculator.memo();
        memo.setText(above.isEmpty() ? " " : above);                   // a space keeps the line's height
    }

    // The dark display: the memo line, and the number below it. (Done.)
    private JPanel screen() {
        JPanel screen = new JPanel(new BorderLayout());
        screen.setBackground(SCREEN);
        screen.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        memo.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 15));
        memo.setForeground(MEMO_TEXT);
        display.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 40));
        display.setForeground(Color.WHITE);
        display.setPreferredSize(new Dimension(250, 52));
        screen.add(memo, BorderLayout.NORTH);
        screen.add(display, BorderLayout.CENTER);
        return screen;
    }

    // One key: a flat button with the label, coloured by what the key does. (Done.)
    static JButton key(String label) {
        JButton button = new JButton(label);
        boolean number = Character.isDigit(label.charAt(0)) || label.equals(".");
        Color back = FUNCTION;
        Color ink = INK;
        if (label.equals("=")) {
            back = EQUALS;
            ink = Color.WHITE;
        } else if (Op.of(label) != null) {
            back = OPERATION;
            ink = OPERATION_INK;
        } else if (number) {
            back = Color.WHITE;
        }
        button.setBackground(back);
        button.setForeground(ink);
        button.setFont(new Font(Font.SANS_SERIF, number ? Font.PLAIN : Font.BOLD, 22));
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder());
        button.setOpaque(true);
        button.setPreferredSize(new Dimension(66, 52));
        return button;
    }
}
