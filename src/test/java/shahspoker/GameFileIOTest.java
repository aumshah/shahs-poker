package shahspoker;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class GameFileIOTest {

    @TempDir
    Path folder;

    private String path;

    @BeforeEach
    public void choosePath() {
        path = folder.resolve("test_save.txt").toString();
    }

    private static final String VALID =
            "SETTINGS 10 20 20\n"
                    + "TABLE 0 PREFLOP 0 20 1 0 false\n"
                    + "PLAYER human 1000 0 0 IN NO Ah Kd\n"
                    + "PLAYER aggressive 990 10 10 IN NO Qd Jd\n"
                    + "PLAYER conservative 980 20 20 IN NO 9c 4s\n"
                    + "COMMUNITY\n"
                    + "DECK" + restOfDeck() + "\n";

    private static String restOfDeck() {
        String text = "";
        for (Suit suit : Suit.values()) {
            for (Rank rank : Rank.values()) {
                String card = new Card(rank, suit).toString();
                if (!"Ah Kd Qd Jd 9c 4s".contains(card)) {
                    text += " " + card;
                }
            }
        }
        return text;
    }

    private void write(String contents) throws IOException {
        Files.writeString(Path.of(path), contents);
    }

    private void assertLoadFails(String contents) throws IOException {
        write(contents);
        assertThrows(IOException.class, () -> GameFileIO.load(path));
    }

    @Test
    public void testValidFileLoads() throws IOException {
        write(VALID);
        PokerGame game = GameFileIO.load(path);
        assertEquals(Phase.PREFLOP, game.getPhase());
        assertEquals(20, game.getCurrentBet());
        assertTrue(game.isHumanTurn());
        assertEquals(20, game.getAmountToCall());
        assertEquals(Card.parse("Ah"), game.getHuman().getHoleCards().get(0));
        assertEquals(46, game.getDeckCards().size());
    }

    @Test
    public void testSaveThenLoadRestoresTheSameState() throws IOException {
        PokerGame game = new PokerGame(new Random(5));
        while (!game.isHumanTurn() && !game.isHandOver()) {
            game.takeTurn();
        }
        GameFileIO.save(game, path);
        PokerGame loaded = GameFileIO.load(path);

        assertEquals(game.getPhase(), loaded.getPhase());
        assertEquals(game.getPot(), loaded.getPot());
        assertEquals(game.getCurrentBet(), loaded.getCurrentBet());
        assertEquals(game.getAmountToCall(), loaded.getAmountToCall());
        assertEquals(game.canRaise(), loaded.canRaise());
        assertEquals(game.getCommunityCards(), loaded.getCommunityCards());
        assertEquals(game.getDeckCards(), loaded.getDeckCards());
        for (int i = 0; i < 3; i++) {
            Player before = game.getPlayers().get(i);
            Player after = loaded.getPlayers().get(i);
            assertEquals(before.getTypeName(), after.getTypeName());
            assertEquals(before.getChips(), after.getChips());
            assertEquals(before.getRoundBet(), after.getRoundBet());
            assertEquals(before.getHoleCards(), after.getHoleCards());
            assertEquals(game.isInHand(before), loaded.isInHand(after));
        }
    }

    @Test
    public void testLoadedGameCanBePlayedOn() throws IOException {
        write(VALID);
        PokerGame game = GameFileIO.load(path);
        game.applyAction(Action.FOLD);
        assertFalse(game.isInHand(game.getHuman()));
    }

    @Test
    public void testMissingFileFails() {
        assertThrows(IOException.class, () -> GameFileIO.load(path));
    }

    @Test
    public void testTruncatedFileFails() throws IOException {
        assertLoadFails(VALID.substring(0, VALID.indexOf("COMMUNITY")));
    }

    @Test
    public void testBadCardFails() throws IOException {
        assertLoadFails(VALID.replace("Ah Kd", "Zx Kd"));
    }

    @Test
    public void testDuplicateCardFails() throws IOException {
        assertLoadFails(VALID.replace("Ah Kd", "Qd Kd"));
    }

    @Test
    public void testWordInsteadOfNumberFails() throws IOException {
        assertLoadFails(VALID.replace("human 1000", "human lots"));
    }

    @Test
    public void testNegativeChipsFail() throws IOException {
        assertLoadFails(VALID.replace("human 1000", "human -1000"));
    }

    @Test
    public void testChipsThatDoNotAddUpFail() throws IOException {
        assertLoadFails(VALID.replace("human 1000", "human 5000"));
    }

    @Test
    public void testUnknownPlayerTypeFails() throws IOException {
        assertLoadFails(VALID.replace("aggressive", "wizard"));
    }

    @Test
    public void testCommunityCardsMustMatchPhase() throws IOException {
        assertLoadFails(VALID.replace("PREFLOP", "FLOP"));
    }

    @Test
    public void testPlayerToActMustBeInTheHand() throws IOException {
        assertLoadFails(VALID.replace("human 1000 0 0 IN", "human 1000 0 0 FOLDED"));
    }

    @Test
    public void testCurrentBetMustMatchTheHighestBet() throws IOException {
        assertLoadFails(VALID.replace("PREFLOP 0 20", "PREFLOP 0 5000"));
    }

    @Test
    public void testBetsAboveTheSmallestStackFail() throws IOException {
        assertLoadFails(
                VALID.replace("human 1000 0 0", "human 10 0 0")
                        .replace("aggressive 990", "aggressive 1980")
        );
    }

    @Test
    public void testUnevenEarlierContributionsFail() throws IOException {
        assertLoadFails(
                VALID.replace("PREFLOP 0 20", "PREFLOP 100 20")
                        .replace("human 1000 0 0", "human 900 0 100")
        );
    }

    @Test
    public void testFinishedHandCannotHaveAPot() throws IOException {
        assertLoadFails(
                VALID.replace("PREFLOP 0 20 1 0 false", "PREFLOP 100 20 1 0 true")
                        .replace("human 1000", "human 900")
        );
    }

    @Test
    public void testChipTotalThatOverflowsFails() throws IOException {
        assertLoadFails(
                VALID.replace("human 1000", "human 2147483647")
                        .replace("aggressive 990", "aggressive 2147483647")
                        .replace("conservative 980", "conservative 2972")
        );
    }

    @Test
    public void testEveryStateOfRandomGamesSurvivesSaveAndLoad() throws IOException {
        Action[] actions = Action.values();
        for (int seed = 0; seed < 5; seed++) {
            Random random = new Random(seed);
            PokerGame game = new PokerGame(random);
            for (int turn = 0; turn < 200 && !game.isGameOver(); turn++) {
                GameFileIO.save(game, path);
                String saved = Files.readString(Path.of(path));
                GameFileIO.save(GameFileIO.load(path), path);
                assertEquals(saved, Files.readString(Path.of(path)));

                if (game.isHandOver()) {
                    game.startNextHand();
                } else if (game.isHumanTurn()) {
                    game.applyAction(actions[random.nextInt(actions.length)]);
                } else {
                    game.takeTurn();
                }
                assertEquals(3 * PokerGame.STARTING_CHIPS, chipsInPlay(game));
            }
        }
    }

    private int chipsInPlay(PokerGame game) {
        int total = game.getPot();
        for (Player player : game.getPlayers()) {
            total += player.getChips() + player.getRoundBet();
        }
        return total;
    }
}
