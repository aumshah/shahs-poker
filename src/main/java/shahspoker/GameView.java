package shahspoker;

import java.util.List;

/** The read-only view of the table that a player sees when choosing an action. */
public interface GameView {

    List<Card> getCommunityCards();

    int getPot();

    int getAmountToCall();

    boolean canRaise();
}
