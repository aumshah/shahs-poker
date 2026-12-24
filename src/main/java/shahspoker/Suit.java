package shahspoker;

/** The four card suits. */
public enum Suit {
    SPADES('s'),
    HEARTS('h'),
    DIAMONDS('d'),
    CLUBS('c');

    private final char symbol;

    Suit(char symbol) {
        this.symbol = symbol;
    }

    public char getSymbol() {
        return symbol;
    }

    public boolean isRed() {
        return this == HEARTS || this == DIAMONDS;
    }

    public static Suit fromSymbol(char symbol) {
        for (Suit suit : values()) {
            if (suit.symbol == symbol) {
                return suit;
            }
        }
        throw new IllegalArgumentException("\"" + symbol + "\" is not a card suit");
    }
}
