package shahspoker;

import java.util.ArrayList;
import java.util.List;

/** A player's chips, bet and hole cards. Subclasses decide how to act. */
public abstract class Player {

    private final String name;
    private final List<Card> holeCards = new ArrayList<>();
    private int chips;
    private int roundBet;

    public Player(String name, int chips) {
        if (chips < 0) {
            throw new IllegalArgumentException("Chips cannot be negative");
        }
        this.name = name;
        this.chips = chips;
    }

    public abstract Action decideAction(GameView view);

    public abstract String getTypeName();

    public String getName() {
        return name;
    }

    public int getChips() {
        return chips;
    }

    public int getRoundBet() {
        return roundBet;
    }

    public List<Card> getHoleCards() {
        return new ArrayList<>(holeCards);
    }

    public void pay(int amount) {
        if (amount < 0 || amount > chips) {
            throw new IllegalArgumentException(name + " cannot pay " + amount);
        }
        chips -= amount;
        roundBet += amount;
    }

    public void win(int amount) {
        chips += amount;
    }

    public void giveCard(Card card) {
        holeCards.add(card);
    }

    public void clearRoundBet() {
        roundBet = 0;
    }

    public void clearHand() {
        holeCards.clear();
        roundBet = 0;
    }
}
