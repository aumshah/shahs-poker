package shahspoker;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import javax.swing.*;

/** The game window: passes button clicks to the model and plays bot turns on a timer. */
public class RunShahsPoker implements Runnable {

    private static final String SAVE_FOLDER = "files";
    private static final String DEFAULT_SAVE_NAME = "poker_save.txt";
    private static final int AI_DELAY_MS = 800;

    private static final int WIDTH = 900;
    private static final int TOOLBAR_HEIGHT = 40;
    private static final int ACTION_BAR_HEIGHT = 50;
    private static final int STATUS_HEIGHT = 30;
    private static final Dimension ACTION_BUTTON_SIZE = new Dimension(130, 32);

    private static final String INSTRUCTIONS =
            "SHAH'S POKER\n"
                    + "Welcome to Shah's Poker, a Texas Hold'em variation where you\n"
                    + "play against an aggressive bot and a conservative one! Each\n"
                    + "\"player\" starts with 1,000 chips, and you win by knocking\n"
                    + "out both of the bots.\n\n"

                    + "EACH HAND\n"

                    + "You get two private cards. Five cards are dealt in stages\n"
                    + "(three on the flop, one on the turn, one on the river), with\n"
                    + "a round of betting before the flop and after each stage. The\n"
                    + "best five-card hand made from your two cards plus the five\n"
                    + "shared cards wins the pot.\n\n"

                    + "BUTTONS\n"
                    + "Fold: give up the hand.\n"
                    + "Check / Call: pass if nothing is owed, otherwise match the bet.\n"
                    + "Bet / Raise: raise the bet by 20.\n"
                    + "Next Hand: deal again once a hand has ended.\n"
                    + "New Game, Save, Load: restart, or store/restore the whole game.\n\n"

                    + "HOUSE RULES\n"
                    + "Every bet or raise is exactly 20, with at most three per round.\n"
                    + "Nobody can put more into one hand than the smallest stack at the\n"
                    + "table, so there are no side pots.\n"
                    + "A player with fewer than 20 chips at the start of a hand is out.\n\n";

    private PokerGame game;
    private JFrame frame;
    private TablePanel table;
    private JLabel statusLabel;
    private JButton foldBtn;
    private JButton checkCallBtn;
    private JButton betRaiseBtn;
    private JButton nextHandBtn;
    private JButton saveBtn;
    private Timer aiTimer;
    private boolean gameOverShown;

    @Override
    public void run() {
        game = new PokerGame();

        frame = new JFrame("Shah's Poker");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLayout(new BorderLayout());

        frame.add(buildToolbar(), BorderLayout.NORTH);

        table = new TablePanel(game);
        frame.add(table, BorderLayout.CENTER);

        frame.add(buildSouthPanel(), BorderLayout.SOUTH);

        aiTimer = new Timer(AI_DELAY_MS, e -> {
            if (!game.isHandOver() && !game.isHumanTurn()) {
                game.takeTurn();
            }
            refresh();
        });
        aiTimer.setRepeats(false);

        frame.setResizable(false);
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);

        showInstructions();
    }

    private JPanel buildToolbar() {
        JPanel toolbarBtn = new JPanel(new FlowLayout(FlowLayout.LEFT));
        toolbarBtn.setPreferredSize(new Dimension(WIDTH, TOOLBAR_HEIGHT));

        JButton newGameBtn = new JButton("New Game");
        newGameBtn.addActionListener(e -> replaceGame(new PokerGame()));
        toolbarBtn.add(newGameBtn);

        saveBtn = new JButton("Save");
        saveBtn.addActionListener(e -> saveGame());
        toolbarBtn.add(saveBtn);

        JButton loadBtn = new JButton("Load");
        loadBtn.addActionListener(e -> loadGame());
        toolbarBtn.add(loadBtn);

        JButton instructionsBtn = new JButton("Instructions");
        instructionsBtn.addActionListener(e -> showInstructions());
        toolbarBtn.add(instructionsBtn);

        return toolbarBtn;
    }

    private JPanel buildSouthPanel() {
        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.CENTER));
        actionBar.setPreferredSize(new Dimension(WIDTH, ACTION_BAR_HEIGHT));

        foldBtn = actionButton("Fold");
        foldBtn.addActionListener(e -> act(Action.FOLD));
        actionBar.add(foldBtn);

        checkCallBtn = actionButton("Check / Call");
        checkCallBtn.addActionListener(e -> act(Action.CALL));
        actionBar.add(checkCallBtn);

        betRaiseBtn = actionButton("Bet / Raise");
        betRaiseBtn.addActionListener(e -> act(Action.RAISE));
        actionBar.add(betRaiseBtn);

        nextHandBtn = actionButton("Next Hand");
        nextHandBtn.addActionListener(e -> {
            game.startNextHand();
            refresh();
        });
        actionBar.add(nextHandBtn);

        statusLabel = new JLabel("", SwingConstants.CENTER);
        statusLabel.setPreferredSize(new Dimension(WIDTH, STATUS_HEIGHT));

        JPanel south = new JPanel(new BorderLayout());
        south.add(actionBar, BorderLayout.NORTH);
        south.add(statusLabel, BorderLayout.SOUTH);
        return south;
    }

    private JButton actionButton(String label) {
        JButton button = new JButton(label);
        button.setPreferredSize(ACTION_BUTTON_SIZE);
        return button;
    }

    private void act(Action action) {
        if (!game.isHumanTurn()) {
            return;
        }
        game.applyAction(action);
        refresh();
    }

    private void refresh() {
        boolean handOver = game.isHandOver();
        boolean gameOver = game.isGameOver();
        boolean myTurn = game.isHumanTurn();

        statusLabel.setText(game.getStatusMessage());

        foldBtn.setEnabled(myTurn);
        checkCallBtn.setEnabled(myTurn);
        betRaiseBtn.setEnabled(myTurn && game.canRaise());
        nextHandBtn.setEnabled(handOver && !gameOver);
        saveBtn.setEnabled(myTurn || handOver);

        checkCallBtn.setText("Check / Call");
        betRaiseBtn.setText("Bet / Raise");
        if (myTurn) {
            int toCall = game.getAmountToCall();
            int currentBet = game.getCurrentBet();
            int betSize = game.getBetSize();
            if (toCall == 0) {
                checkCallBtn.setText("Check");
            } else {
                checkCallBtn.setText("Call " + toCall);
            }
            if (currentBet == 0) {
                betRaiseBtn.setText("Bet " + betSize);
            } else {
                betRaiseBtn.setText("Raise to " + (currentBet + betSize));
            }
        }

        table.repaint();

        if (!handOver && !myTurn) {
            aiTimer.restart();
        }

        if (gameOver && !gameOverShown) {
            gameOverShown = true;
            String message = "Game over. You are out of chips.";
            if (game.humanWon()) {
                message = "You win! Both opponents are out of chips.";
            }
            JOptionPane.showMessageDialog(
                    frame, message + "\nClick New Game to play again.", "Game Over",
                    JOptionPane.INFORMATION_MESSAGE
            );
        }
    }

    private void replaceGame(PokerGame newGame) {
        aiTimer.stop();
        game = newGame;
        table.setGame(newGame);
        gameOverShown = false;
        refresh();
    }

    private JFileChooser createFileChooser() {
        File folder = new File(SAVE_FOLDER);
        folder.mkdirs();
        JFileChooser chooser = new JFileChooser(folder);
        chooser.setSelectedFile(new File(folder, DEFAULT_SAVE_NAME));
        return chooser;
    }

    private void saveGame() {
        JFileChooser chooser = createFileChooser();
        if (chooser.showSaveDialog(frame) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File file = chooser.getSelectedFile();
        try {
            GameFileIO.save(game, file.getPath());
            statusLabel.setText("Game saved to " + file.getName() + ".");
        } catch (IOException e) {
            showError("Could not save the game", e.getMessage());
        }
    }

    private void loadGame() {
        aiTimer.stop();
        JFileChooser chooser = createFileChooser();
        if (chooser.showOpenDialog(frame) != JFileChooser.APPROVE_OPTION) {
            refresh();
            return;
        }
        try {
            replaceGame(GameFileIO.load(chooser.getSelectedFile().getPath()));
        } catch (IOException e) {
            showError("Could not load the game", e.getMessage());
            refresh();
        }
    }

    private void showError(String title, String message) {
        JOptionPane.showMessageDialog(frame, message, title, JOptionPane.ERROR_MESSAGE);
    }

    private void showInstructions() {
        aiTimer.stop();
        JOptionPane.showMessageDialog(
                frame, INSTRUCTIONS, "Instructions", JOptionPane.INFORMATION_MESSAGE
        );
        refresh();
    }
}
