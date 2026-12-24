package shahspoker;

/** The person playing. The window stores their choice here before their turn is taken. */
public class HumanPlayer extends Player {

    private Action pendingAction;

    public HumanPlayer(String name, int chips) {
        super(name, chips);
    }

    public void choose(Action action) {
        pendingAction = action;
    }

    @Override
    public String getTypeName() {
        return "human";
    }

    @Override
    public Action decideAction(GameView view) {
        Action action = pendingAction;
        pendingAction = null;
        return action;
    }
}
