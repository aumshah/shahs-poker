package shahspoker;

import java.util.List;

import shahspoker.HandValue.Category;

/** A bot that only continues with a pair or a high card, and raises on two pair or better. */
public class ConservativeAI extends Player {

    private static final int HIGH_CARD_VALUE = 10;

    public ConservativeAI(String name, int chips) {
        super(name, chips);
    }

    @Override
    public String getTypeName() {
        return "conservative";
    }

    @Override
    public Action decideAction(GameView view) {
        List<Card> cards = getHoleCards();
        List<Card> community = view.getCommunityCards();

        if (community.isEmpty()) {
            Rank first = cards.get(0).getRank();
            Rank second = cards.get(1).getRank();
            boolean pair = first == second;
            boolean highCard = first.getValue() >= HIGH_CARD_VALUE
                    || second.getValue() >= HIGH_CARD_VALUE;
            if (pair || highCard) {
                return checkOrCall(view);
            }
            return checkOrFold(view);
        }

        cards.addAll(community);
        Category category = HandEvaluator.evaluate(cards).getCategory();
        if (category.compareTo(Category.TWO_PAIR) >= 0 && view.canRaise()) {
            return Action.RAISE;
        }
        if (category.compareTo(Category.ONE_PAIR) >= 0) {
            return checkOrCall(view);
        }
        return checkOrFold(view);
    }

    private Action checkOrCall(GameView view) {
        if (view.getAmountToCall() == 0) {
            return Action.CHECK;
        }
        return Action.CALL;
    }

    private Action checkOrFold(GameView view) {
        if (view.getAmountToCall() == 0) {
            return Action.CHECK;
        }
        return Action.FOLD;
    }
}
