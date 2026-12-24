package shahspoker;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

import java.util.*;

public class PokerGameTest {

    private HumanPlayer a;
    private HumanPlayer b;
    private HumanPlayer c;
    private PokerGame game;

    private void setUp(int chipsA, int chipsB, int chipsC, Deck deck) {
        a = new HumanPlayer("A", chipsA);
        b = new HumanPlayer("B", chipsB);
        c = new HumanPlayer("C", chipsC);
        game = new PokerGame(a, b, c, deck);
    }

    private void setUp() {
        setUp(1000, 1000, 1000, new Deck(new Random(7)));
    }

    private Deck deckOf(String text) {
        List<Card> cards = new ArrayList<>();
        for (String word : text.split(" ")) {
            cards.add(Card.parse(word));
        }
        return new Deck(cards);
    }

    private void act(Action action) {
        HumanPlayer player = (HumanPlayer) game.getCurrentPlayer();
        player.choose(action);
        game.takeTurn();
    }

    private void checkOrCallUntilHandEnds() {
        while (!game.isHandOver()) {
            act(Action.CALL);
        }
    }

    private int totalChips() {
        return a.getChips() + b.getChips() + c.getChips();
    }

    @Test
    public void testBlindsAndFirstToAct() {
        setUp();
        assertEquals(a, game.getDealer());
        assertEquals(990, b.getChips());
        assertEquals(980, c.getChips());
        assertEquals(20, game.getCurrentBet());
        assertEquals(a, game.getCurrentPlayer());
        assertEquals(20, game.getAmountToCall());
        assertEquals(2, a.getHoleCards().size());
    }

    @Test
    public void testEveryoneElseFoldingAwardsPotWithoutShowdown() {
        setUp();
        act(Action.FOLD);
        act(Action.FOLD);
        assertTrue(game.isHandOver());
        assertEquals(Phase.PREFLOP, game.getPhase());
        assertEquals(0, game.getCommunityCards().size());
        assertEquals(1010, c.getChips());
        assertEquals(0, game.getPot());
    }

    @Test
    public void testBigBlindStillActsAfterEveryoneCalls() {
        setUp();
        act(Action.CALL);
        act(Action.CALL);
        assertEquals(Phase.PREFLOP, game.getPhase());
        assertEquals(c, game.getCurrentPlayer());
        assertEquals(0, game.getAmountToCall());
    }

    @Test
    public void testRoundEndsWhenAllHaveCalled() {
        setUp();
        act(Action.CALL);
        act(Action.CALL);
        act(Action.CHECK);
        assertEquals(Phase.FLOP, game.getPhase());
        assertEquals(3, game.getCommunityCards().size());
        assertEquals(60, game.getPot());
        assertEquals(0, game.getCurrentBet());
        assertEquals(b, game.getCurrentPlayer());
    }

    @Test
    public void testRaiseReopensTheAction() {
        setUp();
        act(Action.CALL);
        act(Action.CALL);
        act(Action.RAISE);
        assertEquals(Phase.PREFLOP, game.getPhase());
        assertEquals(a, game.getCurrentPlayer());
        assertFalse(game.hasActed(a));
        act(Action.CALL);
        act(Action.CALL);
        assertEquals(Phase.FLOP, game.getPhase());
        assertEquals(120, game.getPot());
    }

    @Test
    public void testNoRaiseAfterThreeBetsInARound() {
        setUp();
        act(Action.RAISE);
        act(Action.RAISE);
        assertEquals(60, game.getCurrentBet());
        assertFalse(game.canRaise());
        act(Action.RAISE);
        assertEquals(60, game.getCurrentBet());
        assertEquals(940, c.getChips());
    }

    @Test
    public void testCheckWhenOwingIsTreatedAsCall() {
        setUp();
        act(Action.CHECK);
        assertEquals(980, a.getChips());
    }

    @Test
    public void testChipsAreConservedThroughShowdown() {
        setUp();
        checkOrCallUntilHandEnds();
        assertEquals(Phase.SHOWDOWN, game.getPhase());
        assertEquals(5, game.getCommunityCards().size());
        assertEquals(0, game.getPot());
        assertEquals(3000, totalChips());
    }

    @Test
    public void testBestHandWinsAtShowdown() {
        setUp(1000, 1000, 1000, deckOf("2c 3d Ah 7s 8d Ad Ks 9h 4c Jd 5s"));
        checkOrCallUntilHandEnds();
        assertEquals(1040, a.getChips());
        assertEquals(980, b.getChips());
        assertEquals(980, c.getChips());
    }

    @Test
    public void testExactTieSplitsThePot() {
        setUp(1000, 1000, 1000, deckOf("2c 3d 4s 7s 8d 9c Ah Kh Qh Jh Th"));
        act(Action.CALL);
        act(Action.FOLD);
        checkOrCallUntilHandEnds();
        assertEquals(1005, a.getChips());
        assertEquals(990, b.getChips());
        assertEquals(1005, c.getChips());
    }

    @Test
    public void testContributionCapStopsRaisesAndRunsOutTheBoard() {
        setUp(1000, 60, 1000, new Deck(new Random(7)));
        act(Action.CALL);
        act(Action.CALL);
        act(Action.RAISE);
        act(Action.CALL);
        act(Action.CALL);
        assertEquals(Phase.FLOP, game.getPhase());
        act(Action.RAISE);
        assertEquals(0, b.getChips());
        assertFalse(game.canRaise());
        act(Action.CALL);
        act(Action.CALL);
        assertTrue(game.isHandOver());
        assertEquals(Phase.SHOWDOWN, game.getPhase());
        assertEquals(5, game.getCommunityCards().size());
        assertEquals(2060, totalChips());
    }

    @Test
    public void testPlayerBelowBigBlindIsNotDealtIn() {
        setUp(1000, 1000, 10, new Deck(new Random(7)));
        assertFalse(game.isDealtIn(c));
        assertEquals(0, c.getHoleCards().size());
        assertEquals(a, game.getDealer());
        assertEquals(990, a.getChips());
        assertEquals(980, b.getChips());
        assertEquals(a, game.getCurrentPlayer());
    }

    @Test
    public void testGameEndsWhenOpponentsAreOut() {
        setUp(1000, 20, 5, deckOf("2c Ah 7d Ad Ks 9h 4c Jd 5s"));
        act(Action.CALL);
        act(Action.CHECK);
        assertTrue(game.isHandOver());
        assertEquals(0, b.getChips());
        assertTrue(game.isGameOver());
        assertTrue(game.humanWon());
    }

    @Test
    public void testNextHandMovesTheButton() {
        setUp();
        act(Action.FOLD);
        act(Action.FOLD);
        game.startNextHand();
        assertFalse(game.isHandOver());
        assertEquals(b, game.getDealer());
        assertEquals(b, game.getCurrentPlayer());
        assertEquals(1000, c.getChips());
        assertEquals(980, a.getChips());
    }
}
