package shahspoker;

import javax.swing.SwingUtilities;

/** Entry point: starts the game window on the Swing event thread. */
public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(new RunShahsPoker());
    }
}
