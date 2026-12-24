package shahspoker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;
import java.util.Random;

/** A stack of cards, either shuffled or in a preset order for tests and loaded games. */
public class Deck {

    private final LinkedList<Card> cards;

    public Deck() {
        this(new Random());
    }

    public Deck(Random random) {
        cards = new LinkedList<>();
        for (Suit suit : Suit.values()) {
            for (Rank rank : Rank.values()) {
                cards.add(new Card(rank, suit));
            }
        }
        Collections.shuffle(cards, random);
    }

    public Deck(List<Card> topFirst) {
        cards = new LinkedList<>(topFirst);
    }

    public Card draw() {
        if (cards.isEmpty()) {
            throw new IllegalStateException("The deck is empty");
        }
        return cards.removeFirst();
    }

    public int size() {
        return cards.size();
    }

    public List<Card> getCards() {
        return new ArrayList<>(cards);
    }
}
