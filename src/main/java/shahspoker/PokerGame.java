package shahspoker;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/** The state and rules of a three-player limit Texas Hold'em game, independent of the UI. */
public class PokerGame implements GameView {

    public static final int STARTING_CHIPS = 1000;
    public static final int SMALL_BLIND = 10;
    public static final int BIG_BLIND = 20;
    public static final int BET_SIZE = 20;
    public static final int MAX_RAISES = 3;

    private final List<Player> seats = new ArrayList<>();
    private final List<Card> community = new ArrayList<>();
    private final Set<Player> inHand = new HashSet<>();
    private final Set<Player> acted = new HashSet<>();
    private final Map<Player, Integer> contributed = new HashMap<>();

    private final HumanPlayer human;
    private final Random random;
    private Deck deck;

    private Phase phase;
    private int pot;
    private int currentBet;
    private int raisesThisRound;
    private int cap;
    private int button;
    private int toAct;
    private boolean handOver;
    private String lastEvent;

    public PokerGame() {
        this(new Random());
    }

    public PokerGame(Random random) {
        this.random = random;
        human = new HumanPlayer("You", STARTING_CHIPS);
        seats.add(human);
        seats.add(new AggressiveAI("Aggressive AI", STARTING_CHIPS, random));
        seats.add(new ConservativeAI("Conservative AI", STARTING_CHIPS));
        button = seats.size() - 1;
        startHand(new Deck(random));
    }

    public PokerGame(HumanPlayer human, Player left, Player right, Deck firstDeck) {
        this.random = new Random();
        this.human = human;
        seats.add(human);
        seats.add(left);
        seats.add(right);
        button = seats.size() - 1;
        startHand(firstDeck);
    }

    public PokerGame(
            HumanPlayer human, Player left, Player right, Deck deck, List<Card> community,
            Set<Player> inHand, Set<Player> acted, Map<Player, Integer> contributed,
            Phase phase, int pot, int currentBet, int raisesThisRound, int button, int toAct,
            boolean handOver
    ) {
        this.random = new Random();
        this.human = human;
        seats.add(human);
        seats.add(left);
        seats.add(right);
        this.deck = deck;
        this.community.addAll(community);
        this.inHand.addAll(inHand);
        this.acted.addAll(acted);
        this.contributed.putAll(contributed);
        this.phase = phase;
        this.pot = pot;
        this.currentBet = currentBet;
        this.raisesThisRound = raisesThisRound;
        this.button = button;
        this.toAct = toAct;
        this.handOver = handOver;
        this.lastEvent = "Game loaded.";

        cap = Integer.MAX_VALUE;
        for (Player player : contributed.keySet()) {
            cap = Math.min(cap, player.getChips() + contributed.get(player));
        }
    }


    public void startNextHand() {
        if (!handOver || isGameOver()) {
            return;
        }
        startHand(new Deck(random));
    }

    private void startHand(Deck newDeck) {
        deck = newDeck;
        community.clear();
        inHand.clear();
        acted.clear();
        contributed.clear();
        pot = 0;
        handOver = false;
        phase = Phase.PREFLOP;

        cap = Integer.MAX_VALUE;
        for (Player player : seats) {
            player.clearHand();
            if (player.getChips() >= BIG_BLIND) {
                inHand.add(player);
                contributed.put(player, 0);
                cap = Math.min(cap, player.getChips());
            }
        }
        if (inHand.size() < 2) {
            throw new IllegalStateException("A hand needs at least two players");
        }

        button = nextInHand(button);
        int smallBlindSeat = button;
        if (inHand.size() > 2) {
            smallBlindSeat = nextInHand(button);
        }
        int bigBlindSeat = nextInHand(smallBlindSeat);
        pay(seats.get(smallBlindSeat), SMALL_BLIND);
        pay(seats.get(bigBlindSeat), BIG_BLIND);
        currentBet = BIG_BLIND;
        raisesThisRound = 1;

        int seat = button;
        for (int i = 0; i < 2 * inHand.size(); i++) {
            seat = nextInHand(seat);
            seats.get(seat).giveCard(deck.draw());
        }

        toAct = nextInHand(bigBlindSeat);
        lastEvent = "Blinds are posted.";
    }


    public void applyAction(Action action) {
        if (!isHumanTurn()) {
            throw new IllegalStateException("It is not your turn");
        }
        human.choose(action);
        takeTurn();
    }

    public void takeTurn() {
        if (handOver) {
            return;
        }
        Player player = seats.get(toAct);
        Action action = player.decideAction(this);
        if (action == null) {
            return;
        }
        perform(player, action);
        advance();
    }

    private void perform(Player player, Action action) {
        int toCall = getAmountToCall();
        if (action == Action.RAISE && !canRaise()) {
            action = Action.CALL;
        }
        if (action == Action.CHECK && toCall > 0) {
            action = Action.CALL;
        }
        if (action == Action.CALL && toCall == 0) {
            action = Action.CHECK;
        }

        if (action == Action.FOLD) {
            inHand.remove(player);
            lastEvent = describe(player, "fold") + ".";
            return;
        }

        if (action == Action.CHECK) {
            lastEvent = describe(player, "check") + ".";
        } else if (action == Action.CALL) {
            pay(player, toCall);
            lastEvent = describe(player, "call") + " " + toCall + ".";
        } else {
            pay(player, toCall + BET_SIZE);
            if (currentBet == 0) {
                lastEvent = describe(player, "bet") + " " + BET_SIZE + ".";
            } else {
                lastEvent = describe(player, "raise") + " to " + (currentBet + BET_SIZE) + ".";
            }
            currentBet += BET_SIZE;
            raisesThisRound++;
            acted.clear();
        }
        acted.add(player);
    }

    private void advance() {
        if (inHand.size() == 1) {
            awardPotToLastPlayer();
        } else if (isRoundComplete()) {
            endRound();
        } else {
            toAct = nextInHand(toAct);
        }
    }

    private boolean isRoundComplete() {
        for (Player player : inHand) {
            if (!acted.contains(player) || player.getRoundBet() != currentBet) {
                return false;
            }
        }
        return true;
    }


    private void endRound() {
        collectBets();
        currentBet = 0;
        raisesThisRound = 0;
        acted.clear();

        if (phase == Phase.RIVER) {
            showdown();
            return;
        }
        dealNextStreet();
        if (isBettingClosed()) {
            while (phase != Phase.RIVER) {
                dealNextStreet();
            }
            showdown();
            return;
        }
        toAct = nextInHand(button);
    }

    private void dealNextStreet() {
        if (phase == Phase.PREFLOP) {
            community.add(deck.draw());
            community.add(deck.draw());
            community.add(deck.draw());
            phase = Phase.FLOP;
        } else if (phase == Phase.FLOP) {
            community.add(deck.draw());
            phase = Phase.TURN;
        } else if (phase == Phase.TURN) {
            community.add(deck.draw());
            phase = Phase.RIVER;
        }
    }

    private boolean isBettingClosed() {
        for (Player player : inHand) {
            if (contributed.get(player) + BET_SIZE > cap) {
                return true;
            }
        }
        return false;
    }

    private void collectBets() {
        for (Player player : seats) {
            pot += player.getRoundBet();
            player.clearRoundBet();
        }
    }

    private void awardPotToLastPlayer() {
        collectBets();
        Player winner = null;
        for (Player player : inHand) {
            winner = player;
        }
        winner.win(pot);
        lastEvent = describe(winner, "win") + " " + pot + ".";
        pot = 0;
        handOver = true;
    }

    private void showdown() {
        phase = Phase.SHOWDOWN;
        handOver = true;

        HandValue best = null;
        List<Player> winners = new ArrayList<>();
        int seat = button;
        for (int i = 0; i < seats.size(); i++) {
            seat = (seat + 1) % seats.size();
            Player player = seats.get(seat);
            if (inHand.contains(player)) {
                List<Card> cards = player.getHoleCards();
                cards.addAll(community);
                HandValue value = HandEvaluator.evaluate(cards);
                if (best == null || value.compareTo(best) > 0) {
                    best = value;
                    winners.clear();
                    winners.add(player);
                } else if (value.compareTo(best) == 0) {
                    winners.add(player);
                }
            }
        }

        int share = pot / winners.size();
        int remainder = pot % winners.size();
        for (Player winner : winners) {
            winner.win(share);
        }
        winners.get(0).win(remainder);

        if (winners.size() == 1) {
            lastEvent = describe(winners.get(0), "win") + " " + pot
                    + " with " + best.getName() + ".";
        } else {
            lastEvent = "Split pot: " + winners.size() + " players each win " + share
                    + " with " + best.getName() + ".";
        }
        pot = 0;
    }


    private void pay(Player player, int amount) {
        player.pay(amount);
        contributed.put(player, contributed.get(player) + amount);
    }

    private int nextInHand(int fromSeat) {
        for (int i = 1; i <= seats.size(); i++) {
            int seat = (fromSeat + i) % seats.size();
            if (inHand.contains(seats.get(seat))) {
                return seat;
            }
        }
        throw new IllegalStateException("Nobody is left in the hand");
    }

    private String describe(Player player, String verb) {
        if (player == human) {
            return "You " + verb;
        }
        return player.getName() + " " + verb + "s";
    }


    @Override
    public List<Card> getCommunityCards() {
        return new ArrayList<>(community);
    }

    @Override
    public int getPot() {
        return pot;
    }

    @Override
    public int getAmountToCall() {
        if (handOver) {
            return 0;
        }
        return currentBet - seats.get(toAct).getRoundBet();
    }

    @Override
    public boolean canRaise() {
        if (handOver || raisesThisRound >= MAX_RAISES) {
            return false;
        }
        Player player = seats.get(toAct);
        return contributed.get(player) + getAmountToCall() + BET_SIZE <= cap;
    }

    public List<Player> getPlayers() {
        return Collections.unmodifiableList(seats);
    }

    public List<Card> getDeckCards() {
        return deck.getCards();
    }

    public int getButtonSeat() {
        return button;
    }

    public int getSeatToAct() {
        return toAct;
    }

    public Player getHuman() {
        return human;
    }

    public Player getCurrentPlayer() {
        return seats.get(toAct);
    }

    public Player getDealer() {
        return seats.get(button);
    }

    public boolean isDealtIn(Player player) {
        return contributed.containsKey(player);
    }

    public boolean isInHand(Player player) {
        return inHand.contains(player);
    }

    public boolean hasActed(Player player) {
        return acted.contains(player);
    }

    public int getContributed(Player player) {
        if (!contributed.containsKey(player)) {
            return 0;
        }
        return contributed.get(player);
    }

    public Phase getPhase() {
        return phase;
    }

    public int getCurrentBet() {
        return currentBet;
    }

    public int getBetSize() {
        return BET_SIZE;
    }

    public int getRaisesThisRound() {
        return raisesThisRound;
    }

    public boolean isHumanTurn() {
        return !handOver && seats.get(toAct) == human;
    }

    public boolean isHandOver() {
        return handOver;
    }

    public boolean isGameOver() {
        if (!handOver) {
            return false;
        }
        int opponentsLeft = 0;
        for (Player player : seats) {
            if (player != human && player.getChips() >= BIG_BLIND) {
                opponentsLeft++;
            }
        }
        return human.getChips() < BIG_BLIND || opponentsLeft == 0;
    }

    public boolean humanWon() {
        return isGameOver() && human.getChips() >= BIG_BLIND;
    }

    public String getStatusMessage() {
        if (handOver) {
            if (!isGameOver()) {
                return lastEvent + " Click Next Hand.";
            }
            if (humanWon()) {
                return lastEvent + " You win the game!";
            }
            return lastEvent + " Game over. You are out of chips.";
        }

        String text = phase.getDisplayName() + ". Pot " + pot + ". " + lastEvent + " ";
        if (!isHumanTurn()) {
            return text + getCurrentPlayer().getName() + " to act.";
        }
        if (getAmountToCall() > 0) {
            return text + "Your turn: " + getAmountToCall() + " to call.";
        }
        return text + "Your turn.";
    }
}
