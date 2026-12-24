package shahspoker;

import java.awt.*;
import java.util.List;
import javax.swing.*;

/** Draws the table, cards and chip counts from the current game state. */
public class TablePanel extends JPanel {

    public static final int PANEL_WIDTH = 900;
    public static final int PANEL_HEIGHT = 520;

    private static final int CARD_WIDTH = 70;
    private static final int CARD_HEIGHT = 100;
    private static final int CARD_ARC = 12;

    private static final int HUMAN_X = 375;
    private static final int AI_CARD_Y = 30;
    private static final int HUMAN_CARD_Y = 390;
    private static final int CARD_STEP = 80;
    private static final int PAIR_WIDTH = CARD_STEP + CARD_WIDTH;
    private static final int AGGRESSIVE_X = 120;
    private static final int CONSERVATIVE_X = PANEL_WIDTH - AGGRESSIVE_X - PAIR_WIDTH;


    private static final int COMMUNITY_Y = 230;
    private static final int COMMUNITY_SLOTS = 5;
    private static final int COMMUNITY_WIDTH = CARD_WIDTH + (COMMUNITY_SLOTS - 1) * CARD_STEP;
    private static final int COMMUNITY_X = (PANEL_WIDTH - COMMUNITY_WIDTH) / 2;

    private static final int DEALER_SIZE = 24;
    private static final int DEALER_GAP = 16;
    private static final int OUTLINE_MARGIN = 6;

    private static final Color FELT = new Color(24, 110, 60);
    private static final Color CARD_BACK = new Color(40, 60, 140);
    private static final Color SUIT_RED = new Color(200, 30, 30);
    private static final Color TURN_OUTLINE = new Color(255, 210, 60);
    private static final Color FOLDED_OVERLAY = new Color(24, 110, 60, 165);
    private static final Color SLOT_OUTLINE = new Color(255, 255, 255, 110);

    private static final Font TEXT_FONT = new Font("SansSerif", Font.BOLD, 15);
    private static final Font RANK_FONT = new Font("SansSerif", Font.BOLD, 28);
    private static final Font SUIT_FONT = new Font("SansSerif", Font.PLAIN, 32);
    private static final Font DEALER_FONT = new Font("SansSerif", Font.BOLD, 14);

    private static final int HUMAN = 0;
    private static final int AGGRESSIVE = 1;
    private static final int CONSERVATIVE = 2;

    private PokerGame game;

    public TablePanel(PokerGame game) {
        this.game = game;
        setBackground(FELT);
    }

    public void setGame(PokerGame newGame) {
        game = newGame;
        repaint();
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(PANEL_WIDTH, PANEL_HEIGHT);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(
                RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON
        );
        g2.setRenderingHint(
                RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON
        );

        List<Player> players = game.getPlayers();
        drawSeat(g, players.get(AGGRESSIVE), AGGRESSIVE_X, AI_CARD_Y, 150, 170);
        drawSeat(g, players.get(CONSERVATIVE), CONSERVATIVE_X, AI_CARD_Y, 150, 170);
        drawSeat(g, players.get(HUMAN), HUMAN_X, HUMAN_CARD_Y, 514, 375);

        g.setColor(Color.WHITE);
        g.setFont(TEXT_FONT);
        drawCentered(g, "Pot: " + game.getPot(), PANEL_WIDTH / 2, 215);

        List<Card> community = game.getCommunityCards();
        for (int i = 0; i < COMMUNITY_SLOTS; i++) {
            int x = COMMUNITY_X + i * CARD_STEP;
            if (i < community.size()) {
                drawCardFace(g, community.get(i), x, COMMUNITY_Y);
            } else {
                g.setColor(SLOT_OUTLINE);
                drawThickRoundRect(g, x, COMMUNITY_Y, CARD_WIDTH, CARD_HEIGHT, CARD_ARC, 2);
            }
        }
    }

    private void drawSeat(
            Graphics g, Player player, int cardX, int cardY, int nameY, int betY
    ) {
        int centerX = cardX + PAIR_WIDTH / 2;
        boolean dealtIn = game.isDealtIn(player);
        boolean folded = dealtIn && !game.isInHand(player);
        boolean showdown = game.getPhase() == Phase.SHOWDOWN;
        boolean faceUp = player == game.getHuman() || (showdown && !folded);

        if (dealtIn) {
            List<Card> cards = player.getHoleCards();
            for (int i = 0; i < cards.size(); i++) {
                int x = cardX + i * CARD_STEP;
                if (faceUp) {
                    drawCardFace(g, cards.get(i), x, cardY);
                } else {
                    drawCardBack(g, x, cardY);
                }
            }
        }
        if (folded) {
            g.setColor(FOLDED_OVERLAY);
            g.fillRect(cardX - 1, cardY - 1, PAIR_WIDTH + 2, CARD_HEIGHT + 2);
        }

        if (!game.isHandOver() && player == game.getCurrentPlayer()) {
            g.setColor(TURN_OUTLINE);
            drawThickRoundRect(
                    g, cardX - OUTLINE_MARGIN, cardY - OUTLINE_MARGIN,
                    PAIR_WIDTH + 2 * OUTLINE_MARGIN,
                    CARD_HEIGHT + 2 * OUTLINE_MARGIN, CARD_ARC + 6, 3
            );
        }

        if (dealtIn && player == game.getDealer()) {
            int dealerX = cardX + PAIR_WIDTH + DEALER_GAP;
            int dealerY = cardY + (CARD_HEIGHT - DEALER_SIZE) / 2;
            drawDealerButton(g, dealerX, dealerY);
        }

        g.setColor(Color.WHITE);
        g.setFont(TEXT_FONT);
        String label = player.getName() + ": " + player.getChips();
        if (!dealtIn) {
            label += " (out)";
        } else if (folded) {
            label += " (folded)";
        }
        drawCentered(g, label, centerX, nameY);
        if (player.getRoundBet() > 0) {
            drawCentered(g, "Bet: " + player.getRoundBet(), centerX, betY);
        }
    }

    private void drawCardFace(Graphics g, Card card, int x, int y) {
        char rank = card.getRank().getSymbol();
        char suit = card.getSuit().getSymbol();

        g.setColor(Color.WHITE);
        g.fillRoundRect(x, y, CARD_WIDTH, CARD_HEIGHT, CARD_ARC, CARD_ARC);
        g.setColor(Color.DARK_GRAY);
        g.drawRoundRect(x, y, CARD_WIDTH, CARD_HEIGHT, CARD_ARC, CARD_ARC);

        if (card.getSuit().isRed()) {
            g.setColor(SUIT_RED);
        } else {
            g.setColor(Color.BLACK);
        }
        g.setFont(RANK_FONT);
        String rankText = String.valueOf(rank);
        if (rank == 'T') {
            rankText = "10";
        }
        drawCentered(g, rankText, x + CARD_WIDTH / 2, y + 44);
        g.setFont(SUIT_FONT);
        drawCentered(g, suitSymbol(suit), x + CARD_WIDTH / 2, y + 80);
    }

    private void drawCardBack(Graphics g, int x, int y) {
        g.setColor(CARD_BACK);
        g.fillRoundRect(x, y, CARD_WIDTH, CARD_HEIGHT, CARD_ARC, CARD_ARC);
        g.setColor(Color.WHITE);
        g.drawRoundRect(x + 5, y + 5, CARD_WIDTH - 10, CARD_HEIGHT - 10, CARD_ARC, CARD_ARC);
    }

    private void drawDealerButton(Graphics g, int x, int y) {
        g.setColor(Color.WHITE);
        g.fillOval(x, y, DEALER_SIZE, DEALER_SIZE);
        g.setColor(Color.BLACK);
        g.setFont(DEALER_FONT);
        drawCentered(g, "D", x + DEALER_SIZE / 2, y + 17);
    }

    private String suitSymbol(char suit) {
        switch (suit) {
            case 's':
                return "♠";
            case 'h':
                return "♥";
            case 'd':
                return "♦";
            default:
                return "♣";
        }
    }

    private void drawThickRoundRect(
            Graphics g, int x, int y, int width, int height, int arc, int thickness
    ) {
        for (int i = 0; i < thickness; i++) {
            g.drawRoundRect(x + i, y + i, width - 2 * i, height - 2 * i, arc, arc);
        }
    }

    private void drawCentered(Graphics g, String text, int centerX, int baselineY) {
        int width = g.getFontMetrics().stringWidth(text);
        g.drawString(text, centerX - width / 2, baselineY);
    }
}
