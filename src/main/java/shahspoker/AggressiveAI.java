package shahspoker;

import java.util.Random;

/** A bot that never folds and raises at random about a third of the time. */
public class AggressiveAI extends Player {

    private final Random random;

    public AggressiveAI(String name, int chips, Random random) {
        super(name, chips);
        this.random = random;
    }

    @Override
    public String getTypeName() {
        return "aggressive";
    }

    @Override
    public Action decideAction(GameView view) {
        int roll = random.nextInt(3);
        if (roll == 0 && view.canRaise()) {
            return Action.RAISE;
        }
        if (view.getAmountToCall() == 0) {
            return Action.CHECK;
        }
        return Action.CALL;
    }
}
