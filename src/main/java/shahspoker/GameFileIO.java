package shahspoker;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** Saves games to a text file, and fully validates a file before loading it. */
public class GameFileIO {

    private static final int PLAYER_COUNT = 3;
    private static final int LINE_COUNT = PLAYER_COUNT + 4;
    private static final int DECK_SIZE = 52;
    private static final String NO_CARD = "--";

    // ---------- saving ----------

    public static void save(PokerGame game, String path) throws IOException {
        File file = new File(path);
        File folder = file.getParentFile();
        if (folder != null) {
            folder.mkdirs();
        }

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write(
                    "SETTINGS " + PokerGame.SMALL_BLIND + " " + PokerGame.BIG_BLIND
                            + " " + PokerGame.BET_SIZE
            );
            writer.newLine();

            writer.write(
                    "TABLE " + game.getButtonSeat() + " " + game.getPhase() + " "
                            + game.getPot() + " " + game.getCurrentBet() + " "
                            + game.getRaisesThisRound() + " " + game.getSeatToAct() + " "
                            + game.isHandOver()
            );
            writer.newLine();

            for (Player player : game.getPlayers()) {
                writer.write(playerLine(game, player));
                writer.newLine();
            }

            writer.write("COMMUNITY" + cardsText(game.getCommunityCards()));
            writer.newLine();
            writer.write("DECK" + cardsText(game.getDeckCards()));
            writer.newLine();
        }
    }

    private static String playerLine(PokerGame game, Player player) {
        String status = "OUT";
        if (game.isInHand(player)) {
            status = "IN";
        } else if (game.isDealtIn(player)) {
            status = "FOLDED";
        }

        String acted = "NO";
        if (game.hasActed(player)) {
            acted = "YES";
        }

        String cards = " " + NO_CARD + " " + NO_CARD;
        if (!status.equals("OUT")) {
            cards = cardsText(player.getHoleCards());
        }

        return "PLAYER " + player.getTypeName() + " " + player.getChips() + " "
                + player.getRoundBet() + " " + game.getContributed(player) + " "
                + status + " " + acted + cards;
    }

    private static String cardsText(List<Card> cards) {
        String text = "";
        for (Card card : cards) {
            text += " " + card;
        }
        return text;
    }

    // ---------- loading ----------

    public static PokerGame load(String path) throws IOException {
        // Stage 1: read and parse every line into temporary values.
        List<String> lines = readLines(path);
        if (lines.size() != LINE_COUNT) {
            throw new IOException(
                    "The save file should have " + LINE_COUNT + " lines but has "
                            + lines.size() + "."
            );
        }

        String[] settings = fields(lines.get(0), "SETTINGS", 4);
        int smallBlind = number(settings[1], "small blind");
        int bigBlind = number(settings[2], "big blind");
        int betSize = number(settings[3], "bet size");

        String[] table = fields(lines.get(1), "TABLE", 8);
        int button = number(table[1], "button seat");
        Phase phase = phase(table[2]);
        int pot = number(table[3], "pot");
        int currentBet = number(table[4], "current bet");
        int raises = number(table[5], "raise count");
        int toAct = number(table[6], "seat to act");
        boolean handOver = yesOrNo(table[7], "true", "false", "hand-over flag");

        String[] types = new String[PLAYER_COUNT];
        int[] chips = new int[PLAYER_COUNT];
        int[] roundBets = new int[PLAYER_COUNT];
        int[] contributions = new int[PLAYER_COUNT];
        String[] statuses = new String[PLAYER_COUNT];
        boolean[] actedFlags = new boolean[PLAYER_COUNT];
        List<List<Card>> holeCards = new ArrayList<>();
        for (int i = 0; i < PLAYER_COUNT; i++) {
            String[] player = fields(lines.get(2 + i), "PLAYER", 9);
            types[i] = player[1];
            chips[i] = number(player[2], "chip count");
            roundBets[i] = number(player[3], "round bet");
            contributions[i] = number(player[4], "contribution");
            statuses[i] = player[5];
            actedFlags[i] = yesOrNo(player[6], "YES", "NO", "acted flag");
            List<Card> cards = new ArrayList<>();
            if (!player[7].equals(NO_CARD) || !player[8].equals(NO_CARD)) {
                cards.add(card(player[7]));
                cards.add(card(player[8]));
            }
            holeCards.add(cards);
        }

        List<Card> community = cards(lines.get(2 + PLAYER_COUNT), "COMMUNITY");
        List<Card> deckCards = cards(lines.get(3 + PLAYER_COUNT), "DECK");

        // Stage 2: validate the whole set.
        if (smallBlind != PokerGame.SMALL_BLIND || bigBlind != PokerGame.BIG_BLIND
                || betSize != PokerGame.BET_SIZE) {
            throw new IOException("The save file uses different blinds or bet sizes.");
        }
        if (button >= PLAYER_COUNT || toAct >= PLAYER_COUNT) {
            throw new IOException("A seat number must be between 0 and 2.");
        }
        if (raises > PokerGame.MAX_RAISES) {
            throw new IOException("There cannot be more than three raises in a round.");
        }
        if (!types[0].equals("human")) {
            throw new IOException("The first player must be the human player.");
        }

        int playersIn = 0;
        long totalChips = pot;
        long totalRoundBets = 0;
        long totalContributions = 0;
        int highestBet = 0;
        Set<Card> seen = new HashSet<>();
        for (int i = 0; i < PLAYER_COUNT; i++) {
            String type = types[i];
            if (!type.equals("human") && !type.equals("aggressive")
                    && !type.equals("conservative")) {
                throw new IOException("'" + type + "' is not a known player type.");
            }
            String status = statuses[i];
            if (status.equals("OUT")) {
                if (!holeCards.get(i).isEmpty() || roundBets[i] != 0
                        || contributions[i] != 0) {
                    throw new IOException("A player who is out cannot have cards or bets.");
                }
            } else if (status.equals("IN") || status.equals("FOLDED")) {
                if (holeCards.get(i).size() != 2) {
                    throw new IOException("A player in the hand needs two hole cards.");
                }
            } else {
                throw new IOException("'" + status + "' is not a known player status.");
            }
            if (status.equals("IN")) {
                playersIn++;
            }
            if (roundBets[i] > currentBet || roundBets[i] > contributions[i]) {
                throw new IOException("A player's bets do not add up.");
            }
            highestBet = Math.max(highestBet, roundBets[i]);
            totalChips += (long) chips[i] + roundBets[i];
            totalRoundBets += roundBets[i];
            totalContributions += contributions[i];
            addAllDistinct(seen, holeCards.get(i));
        }
        addAllDistinct(seen, community);
        addAllDistinct(seen, deckCards);
        if (seen.size() != DECK_SIZE) {
            throw new IOException(
                    "The save file has " + seen.size() + " cards, but a deck has "
                            + DECK_SIZE + "."
            );
        }

        if (totalChips != PLAYER_COUNT * PokerGame.STARTING_CHIPS) {
            throw new IOException(
                    "The chips add up to " + totalChips + " instead of "
                            + PLAYER_COUNT * PokerGame.STARTING_CHIPS + "."
            );
        }
        if (community.size() != expectedCommunityCards(phase)) {
            throw new IOException("The number of community cards does not match the phase.");
        }
        if (statuses[button].equals("OUT")) {
            throw new IOException("The dealer button is on a player who is out.");
        }
        if (handOver) {
            if (pot != 0 || totalRoundBets != 0) {
                throw new IOException("A finished hand cannot have chips left in the pot.");
            }
        } else {
            if (phase == Phase.SHOWDOWN) {
                throw new IOException("A hand at showdown must be marked as over.");
            }
            if (playersIn < 2) {
                throw new IOException("A hand in progress needs at least two players.");
            }
            if (!statuses[toAct].equals("IN")) {
                throw new IOException("The player to act is not in the hand.");
            }
            if (totalContributions != pot + totalRoundBets) {
                throw new IOException("The pot does not match what the players put in.");
            }
            if (currentBet != highestBet) {
                throw new IOException("The current bet does not match the players' bets.");
            }
            checkContributions(statuses, chips, roundBets, contributions, toAct, currentBet);
        }

        // Stage 3: everything passed, so build the new game.
        HumanPlayer human = null;
        List<Player> players = new ArrayList<>();
        Set<Player> inHand = new HashSet<>();
        Set<Player> acted = new HashSet<>();
        Map<Player, Integer> contributed = new HashMap<>();
        Random random = new Random();
        for (int i = 0; i < PLAYER_COUNT; i++) {
            int startingChips = chips[i] + roundBets[i];
            Player player;
            if (types[i].equals("human")) {
                player = new HumanPlayer("You", startingChips);
            } else if (types[i].equals("aggressive")) {
                player = new AggressiveAI("Aggressive AI", startingChips, random);
            } else {
                player = new ConservativeAI("Conservative AI", startingChips);
            }
            if (i == 0) {
                human = (HumanPlayer) player;
            }
            player.pay(roundBets[i]);
            for (Card card : holeCards.get(i)) {
                player.giveCard(card);
            }
            if (statuses[i].equals("IN")) {
                inHand.add(player);
            }
            if (!statuses[i].equals("OUT")) {
                contributed.put(player, contributions[i]);
            }
            if (actedFlags[i]) {
                acted.add(player);
            }
            players.add(player);
        }

        return new PokerGame(
                human, players.get(1), players.get(2), new Deck(deckCards), community,
                inHand, acted, contributed, phase, pot, currentBet, raises, button, toAct,
                handOver
        );
    }

    /**
     * Checks that everyone still in the hand paid the same amount in earlier rounds, and that
     * the current bet is within the smallest stack at the table. Without this, a player could
     * be asked to call a bet they cannot afford.
     */
    private static void checkContributions(
            String[] statuses, int[] chips, int[] roundBets, int[] contributions, int toAct,
            int currentBet
    ) throws IOException {
        int paidEarlier = contributions[toAct] - roundBets[toAct];
        for (int i = 0; i < PLAYER_COUNT; i++) {
            if (statuses[i].equals("OUT")) {
                continue;
            }
            if (statuses[i].equals("IN") && contributions[i] - roundBets[i] != paidEarlier) {
                throw new IOException("The players in the hand have not paid equal amounts.");
            }
            if (paidEarlier + currentBet > chips[i] + contributions[i]) {
                throw new IOException("The current bet is more than the smallest stack.");
            }
        }
    }

    // ---------- parsing helpers ----------

    private static List<String> readLines(String path) throws IOException {
        File file = new File(path);
        if (!file.exists()) {
            throw new IOException("There is no save file at " + path + ".");
        }
        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line = reader.readLine();
            while (line != null) {
                if (!line.trim().isEmpty()) {
                    lines.add(line.trim());
                }
                line = reader.readLine();
            }
        }
        return lines;
    }

    private static String[] fields(String line, String keyword, int count) throws IOException {
        String[] parts = line.split("\\s+");
        if (!parts[0].equals(keyword)) {
            throw new IOException(
                    "Expected a " + keyword + " line but found '" + parts[0] + "'."
            );
        }
        if (parts.length != count) {
            throw new IOException(
                    "The " + keyword + " line should have " + (count - 1) + " values but has "
                            + (parts.length - 1) + "."
            );
        }
        return parts;
    }

    private static List<Card> cards(String line, String keyword) throws IOException {
        String[] parts = line.split("\\s+");
        if (!parts[0].equals(keyword)) {
            throw new IOException(
                    "Expected a " + keyword + " line but found '" + parts[0] + "'."
            );
        }
        List<Card> result = new ArrayList<>();
        for (int i = 1; i < parts.length; i++) {
            result.add(card(parts[i]));
        }
        return result;
    }

    private static Card card(String text) throws IOException {
        try {
            return Card.parse(text);
        } catch (IllegalArgumentException e) {
            throw new IOException("'" + text + "' is not a card.");
        }
    }

    private static int number(String text, String what) throws IOException {
        int value;
        try {
            value = Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IOException("The " + what + " '" + text + "' is not a number.");
        }
        if (value < 0) {
            throw new IOException("The " + what + " cannot be negative.");
        }
        return value;
    }

    private static Phase phase(String text) throws IOException {
        try {
            return Phase.valueOf(text);
        } catch (IllegalArgumentException e) {
            throw new IOException("'" + text + "' is not a phase of the hand.");
        }
    }

    private static boolean yesOrNo(String text, String yes, String no, String what)
            throws IOException {
        if (text.equals(yes)) {
            return true;
        }
        if (text.equals(no)) {
            return false;
        }
        throw new IOException(
                "The " + what + " '" + text + "' should be " + yes + " or " + no + "."
        );
    }

    private static void addAllDistinct(Set<Card> seen, List<Card> cards) throws IOException {
        for (Card card : cards) {
            if (!seen.add(card)) {
                throw new IOException("The card " + card + " appears more than once.");
            }
        }
    }

    private static int expectedCommunityCards(Phase phase) {
        if (phase == Phase.PREFLOP) {
            return 0;
        }
        if (phase == Phase.FLOP) {
            return 3;
        }
        if (phase == Phase.TURN) {
            return 4;
        }
        return 5;
    }
}
