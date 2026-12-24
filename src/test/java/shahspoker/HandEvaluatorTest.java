package shahspoker;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

import shahspoker.HandValue.Category;

public class HandEvaluatorTest {

    private static List<Card> cards(String text) {
        List<Card> result = new ArrayList<>();
        for (String word : text.split(" ")) {
            result.add(Card.parse(word));
        }
        return result;
    }

    private static HandValue eval(String text) {
        return HandEvaluator.evaluate(cards(text));
    }

    @Test
    public void testHighCard() {
        assertEquals(Category.HIGH_CARD, eval("Ah Kd 9s 5c 2h").getCategory());
    }

    @Test
    public void testOnePair() {
        assertEquals(Category.ONE_PAIR, eval("Ah Ad 9s 5c 2h").getCategory());
    }

    @Test
    public void testTwoPair() {
        HandValue value = eval("Kh Kd 7s 7c Ah");
        assertEquals(Category.TWO_PAIR, value.getCategory());
        assertEquals(List.of(13, 7, 14), value.getTieBreaks());
    }

    @Test
    public void testThreeOfAKind() {
        assertEquals(Category.THREE_OF_A_KIND, eval("9h 9d 9s 5c 2h").getCategory());
    }

    @Test
    public void testStraight() {
        assertEquals(Category.STRAIGHT, eval("9h 8d 7s 6c 5h").getCategory());
    }

    @Test
    public void testFlush() {
        assertEquals(Category.FLUSH, eval("Ah Jh 9h 5h 2h").getCategory());
    }

    @Test
    public void testFullHouse() {
        assertEquals(Category.FULL_HOUSE, eval("9h 9d 9s 5c 5h").getCategory());
    }

    @Test
    public void testFourOfAKind() {
        assertEquals(Category.FOUR_OF_A_KIND, eval("9h 9d 9s 9c 2h").getCategory());
    }

    @Test
    public void testStraightFlush() {
        assertEquals(Category.STRAIGHT_FLUSH, eval("Ah Kh Qh Jh Th").getCategory());
    }

    @Test
    public void testWheelStraightLosesToSixHigh() {
        HandValue wheel = eval("Ah 2d 3s 4c 5h");
        HandValue sixHigh = eval("2h 3d 4s 5c 6h");
        assertEquals(Category.STRAIGHT, wheel.getCategory());
        assertEquals(List.of(5), wheel.getTieBreaks());
        assertTrue(wheel.compareTo(sixHigh) < 0);
    }

    @Test
    public void testWrapAroundIsNotAStraight() {
        assertEquals(Category.HIGH_CARD, eval("Qh Kd As 2c 3h").getCategory());
    }

    @Test
    public void testKickerBreaksTieBetweenEqualPairs() {
        assertTrue(eval("Ah Ad Ks 5c 2h").compareTo(eval("As Ac Qs 5d 2d")) > 0);
    }

    @Test
    public void testSecondPairBreaksTie() {
        assertTrue(eval("Kh Kd 7s 7c 2h").compareTo(eval("Ks Kc 6s 6d Ah")) > 0);
    }

    @Test
    public void testSevenCardsFlushAndStraightButNoStraightFlush() {
        HandValue value = eval("9h 8h 7d 6s 5h 2h Kh");
        assertEquals(Category.FLUSH, value.getCategory());
        assertEquals(List.of(13, 9, 8, 5, 2), value.getTieBreaks());
    }

    @Test
    public void testSevenCardsThreePairsUsesBestTwoAndBestKicker() {
        HandValue value = eval("Ah Ad Ks Kc 5h 5d Qs");
        assertEquals(Category.TWO_PAIR, value.getCategory());
        assertEquals(List.of(14, 13, 12), value.getTieBreaks());
    }

    @Test
    public void testBoardPlaysForEveryoneIsExactTie() {
        String board = "Ah Kh Qh Jh Th";
        HandValue first = eval(board + " 2c 3d");
        HandValue second = eval(board + " 9s 9c");
        assertEquals(0, first.compareTo(second));
        assertEquals(first, second);
    }

    @Test
    public void testWrongNumberOfCardsThrows() {
        assertThrows(IllegalArgumentException.class, () -> eval("Ah Kh Qh Jh"));
    }

    @Test
    public void testCardEqualityAndParsing() {
        assertEquals(new Card(Rank.ACE, Suit.HEARTS), Card.parse("Ah"));
        assertEquals(Card.parse("Td").hashCode(), Card.parse("Td").hashCode());
        assertNotEquals(Card.parse("Ah"), Card.parse("As"));
        assertEquals("Td", Card.parse("Td").toString());
        assertThrows(IllegalArgumentException.class, () -> Card.parse("Zx"));
    }

    @Test
    public void testDeckHasFiftyTwoDifferentCards() {
        Deck deck = new Deck(new Random(1));
        Set<Card> seen = new HashSet<>();
        while (deck.size() > 0) {
            seen.add(deck.draw());
        }
        assertEquals(52, seen.size());
        assertThrows(IllegalStateException.class, () -> deck.draw());
    }

    @Test
    public void testPresetDeckDrawsInOrder() {
        Deck deck = new Deck(cards("Ah Kd 2c"));
        assertEquals(Card.parse("Ah"), deck.draw());
        assertEquals(Card.parse("Kd"), deck.draw());
        assertEquals(1, deck.size());
    }
}
