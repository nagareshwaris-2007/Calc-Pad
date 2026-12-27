// CalcPad.java: the program. It opens the calculator's window:
//
//     javac -d out *.java
//     java -cp out CalcPad

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

public class CalcPad {
    // Swing's parts are made and changed on a thread of their own, the event dispatch thread, and
    // invokeLater runs this code there. (Done.)
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                // Java's own look, the same on every computer: the keys keep their colours on a Mac too
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (ReflectiveOperationException | UnsupportedLookAndFeelException e) {
                System.out.println("Using the computer's own look: " + e.getMessage());
            }
            window().setVisible(true);
        });
    }

    // The window, ready to show.
    static JFrame window() {
    JFrame frame = new JFrame("Calc Pad");

    frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);

    frame.add(new CalcPanel(new Calculator()));

    frame.setResizable(false);

    frame.pack();

    frame.setLocationRelativeTo(null);

    return frame;
}
}
