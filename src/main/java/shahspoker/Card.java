package shahspoker;

import java.util.Objects;

/** An immutable playing card, written as rank then suit (for example {@code Ah}). */
public class Card {

    private final Rank rank;
    private final Suit suit;

    public Card(Rank rank, Suit suit) {
        if (rank == null || suit == null) {
            throw new IllegalArgumentException("A card needs a rank and a suit");
        }
        this.rank = rank;
        this.suit = suit;
    }

    public static Card parse(String text) {
        if (text == null || text.length() != 2) {
            throw new IllegalArgumentException("'" + text + "' is not a card");
        }
        return new Card(Rank.fromSymbol(text.charAt(0)), Suit.fromSymbol(text.charAt(1)));
    }

    public Rank getRank() {
        return rank;
    }

    public Suit getSuit() {
        return suit;
    }

    @Override
    public boolean equals(Object other) {
        if (this == other) {
            return true;
        }
        if (!(other instanceof Card)) {
            return false;
        }
        Card that = (Card) other;
        return rank == that.rank && suit == that.suit;
    }

    @Override
    public int hashCode() {
        return Objects.hash(rank, suit);
    }

    @Override
    public String toString() {
        return "" + rank.getSymbol() + suit.getSymbol();
    }
}
