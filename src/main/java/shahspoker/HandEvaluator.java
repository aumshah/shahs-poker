package shahspoker;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import shahspoker.HandValue.Category;

/** Finds the best five-card poker hand in a set of five to seven cards. */
public class HandEvaluator {

    private static final int HAND_SIZE = 5;
    private static final int MAX_CARDS = 7;
    private static final int ACE = Rank.ACE.getValue();

    public static HandValue evaluate(Collection<Card> cards) {
        if (cards == null || cards.size() < HAND_SIZE || cards.size() > MAX_CARDS) {
            throw new IllegalArgumentException("A hand is evaluated from 5 to 7 cards");
        }
        List<Card> all = new ArrayList<>(cards);
        int n = all.size();
        HandValue best = null;
        for (int a = 0; a < n; a++) {
            for (int b = a + 1; b < n; b++) {
                for (int c = b + 1; c < n; c++) {
                    for (int d = c + 1; d < n; d++) {
                        for (int e = d + 1; e < n; e++) {
                            List<Card> five = new ArrayList<>();
                            five.add(all.get(a));
                            five.add(all.get(b));
                            five.add(all.get(c));
                            five.add(all.get(d));
                            five.add(all.get(e));
                            HandValue value = scoreFive(five);
                            if (best == null || value.compareTo(best) > 0) {
                                best = value;
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    private static HandValue scoreFive(List<Card> five) {
        int[] counts = new int[ACE + 1];
        boolean flush = true;
        for (Card card : five) {
            counts[card.getRank().getValue()]++;
            if (card.getSuit() != five.get(0).getSuit()) {
                flush = false;
            }
        }

        List<Integer> tieBreaks = new ArrayList<>();
        for (int count = 4; count >= 1; count--) {
            for (int rank = ACE; rank >= 2; rank--) {
                if (counts[rank] == count) {
                    tieBreaks.add(rank);
                }
            }
        }

        int mostCommon = counts[tieBreaks.get(0)];
        int secondMostCommon = 0;
        if (tieBreaks.size() > 1) {
            secondMostCommon = counts[tieBreaks.get(1)];
        }

        boolean straight = false;
        if (tieBreaks.size() == HAND_SIZE) {
            int high = tieBreaks.get(0);
            int low = tieBreaks.get(4);
            if (high - low == 4) {
                straight = true;
                tieBreaks = new ArrayList<>();
                tieBreaks.add(high);
            } else if (high == ACE && tieBreaks.get(1) == 5) {
                straight = true;
                tieBreaks = new ArrayList<>();
                tieBreaks.add(5);
            }
        }

        Category category;
        if (straight && flush) {
            category = Category.STRAIGHT_FLUSH;
        } else if (mostCommon == 4) {
            category = Category.FOUR_OF_A_KIND;
        } else if (mostCommon == 3 && secondMostCommon == 2) {
            category = Category.FULL_HOUSE;
        } else if (flush) {
            category = Category.FLUSH;
        } else if (straight) {
            category = Category.STRAIGHT;
        } else if (mostCommon == 3) {
            category = Category.THREE_OF_A_KIND;
        } else if (mostCommon == 2 && secondMostCommon == 2) {
            category = Category.TWO_PAIR;
        } else if (mostCommon == 2) {
            category = Category.ONE_PAIR;
        } else {
            category = Category.HIGH_CARD;
        }
        return new HandValue(category, tieBreaks);
    }
}
